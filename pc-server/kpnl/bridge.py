"""Eşleşme (pairing) köprüsü.

* USB kablo takılıysa  : adb reverse  -> telefon localhost:5070 => PC localhost:5070
* Kablosuz / fark edilirse: UDP beacon -> PC'nin LAN IP'sini telefona duyurur

İkisi de otomatik çalışır; telefondaki uygulama önce tunnel'i dener,
yakalayamazsa beacon üzerinden IP ile bağlanır.
"""
from __future__ import annotations

import glob
import json
import os
import shutil
import socket
import subprocess
import threading
import time

from . import PORT, BEACON_PORT

CREATE_NO_WINDOW = 0x08000000


def find_adb() -> str | None:
    """adb çalıştırılabilir dosyasını bulur."""
    w = shutil.which("adb")
    if w:
        return w
    candidates = [
        os.path.expandvars(r"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"),
        os.path.expandvars(r"%ANDROID_HOME%\platform-tools\adb.exe"),
        os.path.expandvars(r"%ANDROID_SDK_ROOT%\platform-tools\adb.exe"),
        r"C:\platform-tools\adb.exe",
        r"C:\Android\platform-tools\adb.exe",
    ]
    for c in candidates:
        if os.path.isfile(c):
            return c
    for pat in (r"C:\Program Files*\platform-tools\adb.exe",):
        for c in glob.glob(pat):
            return c
    return None


def _adb(adb: str, *args: str) -> str:
    try:
        r = subprocess.run([adb, *args], capture_output=True, creationflags=CREATE_NO_WINDOW, timeout=8)
        return (r.stdout or b"").decode("utf-8", "ignore")
    except Exception:
        return ""


def list_devices(adb: str) -> list[str]:
    out = _adb(adb, "devices")
    devs = []
    for line in out.splitlines()[1:]:
        line = line.strip()
        if line.endswith("device"):
            devs.append(line.split("\t")[0])
    return devs


def lan_ip() -> str:
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return "127.0.0.1"


def _adb_loop(stop: threading.Event, status: dict) -> None:
    adb = find_adb()
    status["adbPath"] = adb
    if not adb:
        status["adb"] = "yok"
        # adb yoksa da beacon çalışmaya devam eder
    while not stop.is_set():
        if adb:
            devs = list_devices(adb)
            status["devices"] = devs
            if devs:
                status["adb"] = "bağlı"
                for d in devs:
                    _adb(adb, "-s", d, "reverse", f"tcp:{PORT}", f"tcp:{PORT}")
            else:
                status["adb"] = "cihaz yok"
        else:
            # yine de yolları kontrol et (sonradan kurulmuş olabilir)
            adb = find_adb()
            status["adbPath"] = adb
            status["adb"] = "yok" if not adb else "bekliyor"
        stop.wait(4.0)


def _beacon_loop(stop: threading.Event, status: dict) -> None:
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
    payload = json.dumps({
        "proto": "pc-kontrol-paneli",
        "v": 1,
        "port": PORT,
        "name": socket.gethostname(),
        "ip": lan_ip(),
    }).encode("utf-8")
    while not stop.is_set():
        try:
            sock.sendto(payload, ("<broadcast>", BEACON_PORT))
            sock.sendto(payload, ("127.0.0.1", BEACON_PORT))  # aynı makine testleri
        except Exception:
            pass
        status["ip"] = lan_ip()
        stop.wait(2.0)


def start_bridge(status: dict) -> tuple[threading.Event, list[threading.Thread]]:
    stop = threading.Event()
    threads = [
        threading.Thread(target=_adb_loop, args=(stop, status), daemon=True, name="kpnl-adb"),
        threading.Thread(target=_beacon_loop, args=(stop, status), daemon=True, name="kpnl-beacon"),
    ]
    for t in threads:
        t.start()
    return stop, threads
