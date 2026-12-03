"""WebSocket sunucusu: mobil istekleri karşılar, anlık istatistikleri yollar."""
from __future__ import annotations

import asyncio
import json
import logging
import socket
import time

import websockets

from . import PORT, __version__
from . import apps as apps_mod
from . import bridge, controls, video
from .stats import sampler

log = logging.getLogger("kpnl")

_clients: set = set()
_STATUS: dict = {"adb": "başlatılıyor", "devices": [], "ip": "", "adbPath": None}
_mac_cache: str = ""


def _refresh_mac() -> str:
    global _mac_cache
    if not _mac_cache:
        from .stats import lan_mac
        _mac_cache = lan_mac()
    return _mac_cache


def _send(ws, obj: dict) -> None:
    try:
        asyncio.get_event_loop().create_task(ws.send(json.dumps(obj, ensure_ascii=False)))
    except Exception:
        try:
            asyncio.ensure_future(ws.send(json.dumps(obj, ensure_ascii=False)))
        except Exception:
            pass


async def _send_async(ws, obj: dict) -> None:
    try:
        await ws.send(json.dumps(obj, ensure_ascii=False))
    except Exception:
        pass


async def handle_action(msg: dict) -> dict:
    # Ağır çağrılar (PowerShell, dosya tarama) event loop'u kilitlemesin
    return await asyncio.to_thread(_handle_action, msg)


def _handle_action(msg: dict) -> dict:
    a = str(msg.get("action", "")).lower()
    ok, info = False, ""

    if a in ("shutdown", "restart", "sleep", "hibernate", "lock", "logoff", "cancel",
             "monitoroff", "emptytrash"):
        ok, info = controls.power(a)
    elif a == "brightness":
        ok, info = controls.set_brightness(msg.get("value", 50))
    elif a == "brightness_get":
        v = controls.get_brightness()
        return {"type": "result", "action": a, "ok": v is not None, "value": v}
    elif a == "volume":
        ok, info = controls.set_volume(msg.get("value", 50))
    elif a == "volume_get":
        v, m = controls.get_volume()
        return {"type": "result", "action": a, "ok": v is not None, "value": v, "muted": m}
    elif a == "mute":
        ok, info = controls.toggle_mute(msg.get("state"))
    elif a == "media":
        ok, info = controls.media(msg.get("key", "play"))
    elif a == "launch":
        ok, info = controls.launch(str(msg.get("target", "")))
    elif a == "open":
        ok, info = controls.open_target(str(msg.get("target", "")))
    elif a == "clipboard":
        ok, info = controls.clipboard_set(str(msg.get("text", "")))
    elif a == "apps":
        refresh = bool(msg.get("refresh"))
        return {"type": "apps", "list": apps_mod.list_apps(refresh)}
    elif a == "info":
        _refresh_mac()
        snap = sampler.snapshot()
        return {
            "type": "info", "version": __version__,
            "host": socket.gethostname(),
            "admin": controls.is_admin(),
            "fpsSource": snap.get("fpsSource"),
            "bridge": _STATUS,
            "mac": _mac_cache,
            "brightness": controls.get_brightness(),
            "volume": controls.get_volume()[0],
            "muted": controls.get_volume()[1],
        }
    elif a == "ping":
        return {"type": "result", "action": "ping", "ok": True, "t": time.time()}
    elif a == "video_start":
        fps = int(msg.get("fps", 15) or 15)
        res = video.start(fps)
        return {"type": "result", "action": a, **res}
    elif a == "video_stop":
        res = video.stop()
        return {"type": "result", "action": a, **res}
    elif a == "video_status":
        return {"type": "video_status", **video.status()}
    else:
        return {"type": "result", "action": a, "ok": False, "info": "bilinmeyen eylem"}

    return {"type": "result", "action": a, "ok": ok, "info": info}


async def handler(ws):
    _clients.add(ws)
    try:
        info = await handle_action({"action": "info"})
        await _send_async(ws, info)
        await _send_async(ws, {"type": "stats", **sampler.snapshot()})

        async for raw in ws:
            if isinstance(raw, bytes):
                # Telefon kamerasından gelen JPEG karesi (binary frame)
                video.feed(raw)
                continue
            try:
                msg = json.loads(raw)
            except Exception:
                continue
            try:
                res = await handle_action(msg)
            except Exception as e:  # tek bir hata bağlantıyı öldürmesin
                log.exception("aksiyon hatası")
                res = {"type": "result", "action": msg.get("action"),
                       "ok": False, "info": str(e)}
            await _send_async(ws, res)
            if res.get("action") in ("brightness", "volume", "mute"):
                await _send_async(ws, await handle_action({"action": "brightness_get"}))
                await _send_async(ws, await handle_action({"action": "volume_get"}))
    except websockets.ConnectionClosed:
        pass
    except Exception:
        log.exception("bağlantı hatası")
    finally:
        _clients.discard(ws)


async def _broadcaster():
    vprev: bool | None = None
    while True:
        await asyncio.sleep(1.0)
        vactive = video.active()
        vchanged = vprev is not None and vactive != vprev
        vprev = vactive
        if not _clients:
            continue
        msg = {"type": "stats", **sampler.snapshot()}
        payload = json.dumps(msg, ensure_ascii=False)
        vpayload = None
        # Kamera açıkken her saniye; açılıp/kapanınca da tek seferlik bildir
        if vactive or vchanged:
            vpayload = json.dumps({"type": "video_status", **video.status()},
                                  ensure_ascii=False)
        for ws in list(_clients):
            try:
                await ws.send(payload)
                if vpayload:
                    await ws.send(vpayload)
            except Exception:
                _clients.discard(ws)


async def _status_refresher(stop):
    while not stop.is_set():
        try:
            info = await handle_action({"action": "info"})
            _STATUS.update(info.get("bridge") or {})
        except Exception:
            pass
        await asyncio.sleep(10.0)


async def main_async():
    sampler.start()
    stop, _threads = bridge.start_bridge(_STATUS)

    async with websockets.serve(
        handler, "0.0.0.0", PORT,
        ping_interval=20, ping_timeout=20,
        max_size=4 * 1024 * 1024,
    ):
        log.info("sunucu hazır: ws://0.0.0.0:%s (port %s beacon)", PORT, 5071)
        await asyncio.gather(_broadcaster(), _status_refresher(stop))
