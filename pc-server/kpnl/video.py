"""Telefon kamerası akışı (webcam).

Telefondan gelen JPEG kareler iki yere gider:

  1. **Önizleme penceresi** — tkinter ile açılır, ek bağımlılık gerektirmez.
  2. **OBS Virtual Camera** — kuruluysa sanal webcam'e de yazılır; böylece
     Zoom / Teams / OBS telefon kamerasını normal bir kamera olarak görür.

Kareler WebSocket üzerinden *binary* (JPEG) frame olarak gelir; JSON'a
dönüştürülmez, doğrudan kuyruğa bırakılır (GİDEN iş parçacığında bloklanmaz).
"""
from __future__ import annotations

import base64
import logging
import queue
import threading
import time

log = logging.getLogger("kpnl.video")

_NO_FRAME_STOP = 20.0     # kare bu kadar süre gelmezse pencere kapanır
_NEVER_START_STOP = 30.0  # hiç kare gelmezse bu kadar sürede kapanır

_lock = threading.Lock()
_stop_evt = threading.Event()
_q: "queue.Queue[bytes]" = queue.Queue(maxsize=1)   # her zaman EN SON kare

_active = False
_started = 0.0
_last_frame = 0.0
_frames = 0
_bytes = 0
_fps = 0.0
_fps_n = 0
_fps_t = 0.0
_size = (0, 0)
_virtual = "kapalı"      # "aktif" | "yok - ..." | "kapalı"
_err = ""


# ------------------------------------------------------------------ durum
def active() -> bool:
    with _lock:
        return _active


def status() -> dict:
    with _lock:
        return {
            "active": _active,
            "fps": round(_fps, 1),
            "frames": _frames,
            "size": "%dx%d" % _size if _size[0] else "",
            "virtual": _virtual,
            "error": _err,
        }


# ------------------------------------------------------------------ kare
def feed(jpeg: bytes) -> None:
    """Telefondan gelen JPEG kareyi kutuya bırak (asla bloklamaz)."""
    global _frames, _bytes, _last_frame, _fps, _fps_n, _fps_t
    if not jpeg:
        return
    with _lock:
        if not _active:
            return
        _frames += 1
        _bytes += len(jpeg)
        _last_frame = time.time()
        _fps_n += 1
        now = time.time()
        if now - _fps_t >= 1.0:
            _fps = _fps_n / (now - _fps_t)
            _fps_n = 0
            _fps_t = now

    try:
        _q.put_nowait(jpeg)
    except queue.Full:
        try:
            _q.get_nowait()               # eskisini at
        except queue.Empty:
            pass
        try:
            _q.put_nowait(jpeg)
        except queue.Full:
            pass


def _take() -> bytes | None:
    try:
        return _q.get_nowait()
    except queue.Empty:
        return None


# ------------------------------------------------------------ başlat/kapat
def start(fps: int = 15) -> dict:
    global _active, _started, _frames, _bytes, _fps, _fps_n, _fps_t
    global _last_frame, _size, _err, _virtual
    with _lock:
        if _active:
            return {"ok": True, "info": "kamera zaten açık"}
        _active = True
        _started = time.time()
        _last_frame = 0.0
        _frames = 0
        _bytes = 0
        _fps = 0.0
        _fps_n = 0
        _fps_t = time.time()
        _size = (0, 0)
        _err = ""
        _virtual = "deneniyor…"
    _stop_evt.clear()
    while True:                          # eski kutuyu temizle
        try:
            _q.get_nowait()
        except queue.Empty:
            break
    t = threading.Thread(target=_ui_loop, name="kpnl-webcam", daemon=True)
    t.start()
    log.info("webcam başlatıldı (hedef %s fps)", fps)
    return {"ok": True, "info": "kamera önizlemesi açıldı"}


def stop() -> dict:
    global _active, _virtual
    with _lock:
        if not _active:
            return {"ok": True, "info": "kamera zaten kapalı"}
        _active = False
    _stop_evt.set()
    log.info("webcam durduruldu")
    return {"ok": True, "info": "kamera kapatıldı"}


# ----------------------------------------------------------- arayüz döngüsü
def _on_close() -> None:
    _stop_evt.set()


class _VcamSink:
    """kpnl.vcam.ObsVCam için arayüz (BGR kabul eder)."""

    def __init__(self, cam):
        self._cam = cam
        self.width = cam.width
        self.height = cam.height

    def send(self, bgr) -> None:
        self._cam.send(bgr)

    def close(self) -> None:
        self._cam.close()


def _open_virtual(w: int, h: int):
    """OBS Virtual Camera varsa açar, yoksa (None, açıklama) döner.

    pyvirtualcam bazı Python sürümleri için wheel yayınlamadığından sanal
    kamera doğrudan OBS paylaşımlı bellek protokolüyle yazılır (kpnl/vcam.py).
    """
    try:
        from kpnl import vcam
    except Exception as e:
        return None, "yok - sanal kamera modülü yok (%s)" % e
    try:
        if not vcam.installed():
            return None, "yok - OBS Virtual Camera kurulu değil"
        cam = vcam.ObsVCam(w - (w % 2), h - (h % 2), fps=15.0)
        log.info("sanal webcam açıldı: %sx%s", cam.width, cam.height)
        return _VcamSink(cam), "aktif"
    except Exception as e:
        log.info("sanal webcam kullanılamıyor: %s", e)
        return None, "yok - %s" % e


def _ui_loop() -> None:
    global _active, _virtual, _size, _err, _fps

    root = None
    label = None
    status_lbl = None
    photo = None                       # GC'ye yem olmasın diye referans

    try:
        import tkinter as tk
        root = tk.Tk()
        root.title("Telefon Kamerası — PC Kontrol Paneli")
        root.configure(bg="#0b1018")
        root.minsize(320, 240)
        label = tk.Label(root, bg="#070a10")
        label.pack(fill="both", expand=True)
        status_lbl = tk.Label(
            root, text="kare bekleniyor…", bg="#0f151e", fg="#8b99ac",
            font=("Segoe UI", 9), pady=5,
        )
        status_lbl.pack(fill="x")
        root.protocol("WM_DELETE_WINDOW", _on_close)
    except Exception as e:
        log.warning("önizleme penceresi açılamadı: %s", e)
        _err = str(e)
        root = label = status_lbl = None

    try:
        import cv2
        import numpy as np
    except Exception as e:
        log.error("opencv yok: %s", e)
        _err = "opencv: %s" % e
        with _lock:
            _active = False
        return

    cam = None
    cam_size = None
    status_t = 0.0

    try:
        while not _stop_evt.is_set():
            jpeg = _take()

            if jpeg is not None:
                img = cv2.imdecode(np.frombuffer(jpeg, np.uint8), cv2.IMREAD_COLOR)
                if img is not None:
                    h, w = img.shape[:2]
                    with _lock:
                        _size = (w, h)

                    # --- önizleme (çok büyükse küçült)
                    if label is not None:
                        disp = img
                        if w > 720:
                            disp = cv2.resize(
                                img, (720, max(1, int(h * 720 / w))),
                                interpolation=cv2.INTER_AREA,
                            )
                        # PNG: bazı Tk sürümleri PPM base64'ü reddediyor
                        # ("invalid color name" / "not a PNG signature").
                        ok, png_buf = cv2.imencode(".png", disp)
                        if ok:
                            try:
                                photo = tk.PhotoImage(
                                    data=base64.b64encode(png_buf.tobytes())
                                    .decode("ascii"))
                                label.configure(image=photo)
                            except Exception as e:
                                _err = "görüntü: %s" % e

                    # --- sanal webcam (sabit boyut)
                    if cam is None:
                        cam, _virtual = _open_virtual(w, h)
                        cam_size = (cam.width, cam.height) if cam else None
                    if cam is not None:
                        try:
                            send = img
                            if cam_size and (w, h) != cam_size:
                                send = cv2.resize(img, cam_size,
                                                  interpolation=cv2.INTER_AREA)
                            cam.send(send)          # sink BGR bekler
                        except Exception as e:
                            log.warning("sanal webcam hatası: %s", e)
                            _virtual = "hata - %s" % e
                            try:
                                cam.close()
                            except Exception:
                                pass
                            cam = None
                            cam_size = None

                    # --- durum satırı (saniyede bir)
                    now = time.time()
                    if now - status_t >= 1.0 and status_lbl is not None:
                        status_t = now
                        with _lock:
                            f, sz = _fps, _size
                        kb = _bytes // 1024
                        status_lbl.configure(
                            text="%dx%d  ·  %.0f fps  ·  %d KB  ·  sanal webcam: %s"
                                 % (sz[0], sz[1], f, kb, _virtual)
                        )

            # --- pencereyi canlı tut
            if root is not None:
                try:
                    root.update()
                except Exception:
                    break

            # --- otomatik kapanma
            now = time.time()
            with _lock:
                frames, last, started = _frames, _last_frame, _started
            if frames == 0 and now - started > _NEVER_START_STOP:
                log.info("kare gelmedi - kamera kapatıldı")
                break
            if last and now - last > _NO_FRAME_STOP:
                log.info("kare akışı kesildi - kamera kapatıldı")
                break

            time.sleep(0.004 if jpeg is not None else 0.02)
    except Exception:
        log.exception("webcam döngüsü hatası")
        with _lock:
            _err = "döngü hatası (log'a bakın)"
    finally:
        try:
            if cam is not None:
                cam.close()
        except Exception:
            pass
        try:
            if root is not None:
                root.destroy()
        except Exception:
            pass
        while True:                      # kutuyu boşalt
            try:
                _q.get_nowait()
            except queue.Empty:
                break
        with _lock:
            _active = False
            _virtual = "kapalı"
            _fps = 0.0
