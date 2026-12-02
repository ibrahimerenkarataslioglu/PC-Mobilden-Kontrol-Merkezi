"""Anlık sistem telemetrisi: CPU, GPU, sıcaklık, FPS, RAM, disk, ağ.

Tüm ölçüler arka planda tek bir hafif iş parçacığında toplanır.
Ağır çağrılar (WMI / PowerShell / nvidia-smi) saniyede 1 yerine
beş saniyede bir çalıştırılır -> düşük CPU ve RAM tüketimi.
"""
from __future__ import annotations

import os
import shutil
import subprocess
import threading
import time

import psutil

CREATE_NO_WINDOW = 0x08000000
_HIDDEN = dict(creationflags=CREATE_NO_WINDOW, text=True, timeout=6)


def _find_smi() -> str | None:
    """nvidia-smi genelde System32'dedir ama PATH'e eklenmemiş olabilir."""
    p = shutil.which("nvidia-smi")
    if p:
        return p
    for c in (r"C:\Windows\System32\nvidia-smi.exe",
              r"C:\Program Files\NVIDIA Corporation\NVSMI\nvidia-smi.exe"):
        if os.path.isfile(c):
            return c
    return None


_SMI = _find_smi()
_HAS_NVIDIA = _SMI is not None


def _ps(script: str) -> str:
    """Gizli pencerede PowerShell çalıştırır, çıktı yoksa boş döner."""
    try:
        out = subprocess.run(
            ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", script],
            capture_output=True,
            creationflags=CREATE_NO_WINDOW,
            timeout=_HIDDEN["timeout"],
        )
        return (out.stdout or b"").decode("utf-8", "ignore").strip()
    except Exception:
        return ""


class SystemSampler:
    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._stop = threading.Event()
        self._thread: threading.Thread | None = None
        self._nvidia_ok = _HAS_NVIDIA

        # FPS (opsiyonel: dxcam kuruluysa ekran kareleri sayılır)
        self._cam = None
        self._cam_tried = False
        self._fps_count = 0          # son ölçüm penceresinde görülen yeni kare sayısı
        self._fps_ready = False      # ilk ölçüm penceresi dolana kadar sayım yok sayılır
        self._fps_last_t: float | None = None

        self._net_prev = psutil.net_io_counters()
        self._net_t = time.time()
        psutil.cpu_percent(interval=None)  # ilk değeri geçersiz kılmak için

        self._d: dict = {
            "cpu": 0.0, "cpuClock": 0.0, "cpuTemp": None,
            "gpu": None, "gpuTemp": None, "gpuMem": None, "gpuName": "",
            "ram": 0.0, "ramUsed": 0.0, "ramTotal": round(psutil.virtual_memory().total / 2**30, 1),
            "disk": 0.0, "diskTotal": 0.0, "diskFree": 0.0,
            "netDown": 0.0, "netUp": 0.0,
            "fps": None, "fpsSource": None,
            "uptime": 0, "procs": 0, "boot": psutil.boot_time(),
            "battery": None, "charging": None,
            "ts": time.time(),
        }

    # ---------------------------------------------------------------- FPS
    def _screen_region(self) -> tuple[int, int, int, int] | None:
        """Ekranın merkezinde küçük bölge: kare dönüşüm maliyeti ~6 kat düşük."""
        try:
            import ctypes
            w = int(ctypes.windll.user32.GetSystemMetrics(0))
            h = int(ctypes.windll.user32.GetSystemMetrics(1))
            if w < 700 or h < 400:
                return None
            cx, cy = w // 2, h // 2
            return (cx - 320, cy - 180, cx + 320, cy + 180)
        except Exception:
            return None

    def _start_fps(self) -> None:
        """Opsiyonel: dxcam ile ekran kare hızını ölçer (opencv gerekir)."""
        if self._cam_tried:
            return
        self._cam_tried = True
        if os.environ.get("KPNL_NO_FPS") == "1":
            self._cam = False
            return
        try:
            import dxcam  # type: ignore
            region = self._screen_region()
            try:
                cam = dxcam.create(max_buffer_len=4, region=region)
            except Exception:
                cam = dxcam.create(max_buffer_len=4)
            cam.start(target_fps=60, video_mode=False)
            if not hasattr(cam, "latest_frame_ticks"):
                # Eski API: güvenilir kare sayımı yok -> FPS kapalı kalsın
                try:
                    cam.stop()
                except Exception:
                    pass
                self._cam = False
                self._d["fpsSource"] = None
                return
            self._cam = cam
            self._d["fpsSource"] = "dxcam"
            threading.Thread(target=self._fps_loop, daemon=True, name="kpnl-fps").start()
        except Exception:
            self._cam = False
            self._d["fpsSource"] = None

    def _fps_loop(self) -> None:
        """10 ms'de bir yeni kareleri sayar ve gerçekten değişen kareleri ayırır.

        DXGI masaüstünde içerik değişmese bile kare üretir (saat, imleç, kompozitör);
        bu yüzden kareyi 64x36 küçük resme indirip öncekiyle karşılaştırılır.
        Yalnızca anlamlı değişiklik sayılır -> boş ekranda sahte FPS görünmez.
        """
        cam = self._cam
        last = None
        prev = None
        try:
            import cv2  # type: ignore
        except Exception:
            cv2 = None  # type: ignore
        while not self._stop.is_set() and cam:
            try:
                t = cam.latest_frame_ticks
            except Exception:
                break
            if t is None or t == last:
                self._stop.wait(0.01)
                continue
            last = t
            if cv2 is None:
                self._fps_count += 1
            else:
                try:
                    frame = cam.get_latest_frame()
                    if frame is None:
                        self._fps_count += 1
                    else:
                        small = cv2.resize(frame, (64, 36), interpolation=cv2.INTER_AREA)
                        if prev is None:
                            prev = small
                            self._fps_count += 1
                        elif float(cv2.absdiff(small, prev).mean()) > 2.0:
                            prev = small          # biriken fark eşiği geçince say
                            self._fps_count += 1
                except Exception:
                    self._fps_count += 1
            self._stop.wait(0.01)

    def _fps_tick(self) -> None:
        """Belirli aralıklarla: sayılan kareleri FPS değerine çevirir."""
        now = time.time()
        if not self._cam:
            self._d["fps"] = None
            return
        n = self._fps_count
        self._fps_count = 0
        prev_t = self._fps_last_t
        self._fps_last_t = now
        if not self._fps_ready or prev_t is None:
            self._fps_ready = True   # ilk örnek sayılmaz (sayım başlangıcı belirsiz)
            return
        elapsed = max(0.05, now - prev_t)   # döngü PowerShell ile gecikebilir
        rate = n / elapsed
        # 10 FPS altı ekranda oyun/video yok demektir -> boş yere sayı gösterilmez
        self._d["fps"] = round(min(rate, 1000.0), 1) if rate >= 10.0 else None

    # ------------------------------------------------------------ NVIDIA
    def _nvidia(self) -> None:
        if not self._nvidia_ok or not _SMI:
            return
        try:
            out = subprocess.run(
                [_SMI,
                 "--query-gpu=utilization.gpu,temperature.gpu,memory.used,memory.total,name",
                 "--format=csv,noheader,nounits"],
                capture_output=True,
                creationflags=CREATE_NO_WINDOW,
                timeout=_HIDDEN["timeout"],
            ).stdout.decode("utf-8", "ignore").strip()
            if not out:
                return
            p = [x.strip() for x in out.splitlines()[0].split(",")]
            self._d["gpu"] = float(p[0])
            self._d["gpuTemp"] = float(p[1])
            self._d["gpuMem"] = round(float(p[2]) / max(1.0, float(p[3])) * 100, 1)
            self._d["gpuName"] = p[4] if len(p) > 4 else ""
        except Exception:
            self._nvidia_ok = False

    # ------------------------------------------------------------ sıcaklık
    def _temps(self) -> None:
        # 1) LibreHardwareMonitor / HWiNFO WMI köprüsü varsa
        out = _ps(
            "$c=@();"
            "try{Get-CimInstance -Namespace root/LibreHardwareMonitor -ClassName Sensor -ErrorAction Stop | "
            "Where-Object {$_.SensorType -eq 'Temperature'} | ForEach-Object {$c+=$_.Value}}catch{};"
            "if($c.Count -eq 0){try{"
            "(Get-CimInstance -Namespace root/wmi -ClassName MSAcpi_ThermalZoneTemperature -ErrorAction Stop).CurrentTemperature | "
            "ForEach-Object {[math]::Round($_/10-273.15,1)} }catch{}}"
            "else{[math]::Round(($c | Measure-Object -Average).Average,1)}"
        )
        val = None
        for token in out.replace("\r", " ").split():
            try:
                val = float(token)
            except ValueError:
                continue
        if val is not None and -40 < val < 130:
            self._d["cpuTemp"] = val

        # Gerçek CPU sıcaklığı okunamıyorsa psutil çekirdeklerinden dene
        if self._d["cpuTemp"] is None:
            try:
                st = psutil.sensors_temperatures()
                for key in ("coretemp", "k10temp", "cpu_thermal"):
                    if key in st and st[key]:
                        self._d["cpuTemp"] = round(
                            sum(x.current for x in st[key]) / len(st[key]), 1
                        )
                        break
            except Exception:
                pass

    # ------------------------------------------------------------- döngü
    def _loop(self) -> None:
        tick = 0
        while not self._stop.is_set():
            tick += 1
            d = self._d
            with self._lock:
                d["cpu"] = psutil.cpu_percent(interval=None)
                try:
                    f = psutil.cpu_freq()
                    if f and f.current:
                        d["cpuClock"] = round(f.current, 0)
                except Exception:
                    pass
                vm = psutil.virtual_memory()
                d["ram"] = vm.percent
                d["ramUsed"] = round(vm.used / 2**30, 2)
                try:
                    ps = psutil.disk_usage(os.environ.get("SystemDrive", "C:"))
                    d["disk"] = ps.percent
                    d["diskTotal"] = round(ps.total / 2**30, 0)
                    d["diskFree"] = round(ps.free / 2**30, 1)
                except Exception:
                    pass
                now = time.time()
                ni = psutil.net_io_counters()
                dt = max(0.001, now - self._net_t)
                d["netDown"] = round((ni.bytes_recv - self._net_prev.bytes_recv) / dt / 1024, 1)
                d["netUp"] = round((ni.bytes_sent - self._net_prev.bytes_sent) / dt / 1024, 1)
                self._net_prev, self._net_t = ni, now
                d["uptime"] = int(now - d["boot"])
                d["procs"] = len(psutil.pids())
                d["ts"] = now
                try:
                    b = psutil.sensors_battery()
                    if b:
                        d["battery"] = b.percent
                        d["charging"] = b.power_plugged
                except Exception:
                    pass

            if self._cam is None:
                self._start_fps()
            if self._cam:
                self._fps_tick()

            if tick % 2 == 0:
                self._nvidia()
            if tick % 5 == 0:
                self._temps()
            self._stop.wait(1.0)

    def start(self) -> None:
        if self._thread:
            return
        self._thread = threading.Thread(target=self._loop, daemon=True, name="kpnl-stats")
        self._thread.start()

    def stop(self) -> None:
        # Kamera bilinçli olarak durdurulmaz: DXGI kopyalama kapanışı bazen
        # erişim ihlali ile sonuçlanır; süreç zaten kapanıyor.
        self._stop.set()

    def snapshot(self) -> dict:
        with self._lock:
            return dict(self._d)


def lan_mac() -> str:
    """İlk gerçek (fiziksel) ağ arayüzünün MAC adresi - Wake-on-LAN için."""
    try:
        for _name, addrs in psutil.net_if_addrs().items():
            for a in addrs:
                try:
                    if a.family != getattr(psutil, "AF_LINK", None):
                        continue
                    addr = (a.address or "").replace("-", ":").upper()
                    if addr.count(":") != 5:
                        continue
                    first = int(addr[0:2], 16)
                    if first == 0:                      # 00-00-00-... geçersiz
                        continue
                    if first & 0x02:                    # sanal/yerel üretilmiş arayüz
                        continue
                    return addr
                except Exception:
                    continue
    except Exception:
        pass
    return ""


sampler = SystemSampler()
