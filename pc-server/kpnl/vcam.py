"""OBS Virtual Camera'a doğrudan yazan hafif sanal kamera.

`pyvirtualcam` paketi bazı Python sürümleri için wheel yayınlamadığı için
(bu makinede Python 3.15), OBS sanal kamerasının kullandığı **paylaşımlı bellek
protokolünü** doğrudan uygular. Dış bağımlılık yoktur — yalnızca ctypes + numpy.

Protokol (OBS `win-dshow/virtualcam-module` ile aynı):

  * ``OBSVirtualCamVideo`` adında bir dosya eşlemesi (file mapping) oluşturulur.
  * Başlangıçta :class:`_Header` yapısı yazılır (çözünürlük, kare aralığı, 3 yuva).
  * Her kare NV12 formatında, 3 döngüsel yuvadan birine 32 baytlık zaman
    damgası başlığıyla birlikte yazılır; ardından ``read_idx`` ve ``state``
    güncellenir.
  * OBS'un DirectShow filtresi (Zoom/Teams/OBS'te "OBS Virtual Camera")
    bu belleği okuyup kareleri kullanır — OBS Studio'nun açık olması gerekmez.

Referans: pyvirtualcam / ``native_windows_obs/queue/shared-memory-queue.c``
"""
from __future__ import annotations

import ctypes
import ctypes.wintypes as wt
import logging
import threading

log = logging.getLogger("kpnl.vcam")

try:
    import numpy as np
except Exception:                      # pragma: no cover
    np = None                          # type: ignore

try:
    import cv2
except Exception:                      # pragma: no cover
    cv2 = None                         # type: ignore

# ------------------------------------------------------------------ Win32
_k32 = ctypes.WinDLL("kernel32", use_last_error=True)

_MAP_NAME = "OBSVirtualCamVideo"
_PAGE_READWRITE = 0x00000004
_FILE_MAP_ALL_ACCESS = 0x001F001F
_FILE_MAP_READ = 0x0004
_ERROR_ALREADY_EXISTS = 183
_FRAME_HEADER = 32

_STATE_STARTING = 1
_STATE_READY = 2
_STATE_STOPPING = 3

# OBS Virtual Camera DirectShow filtresinin CLSID'i (kurulu değilse yoktur)
_CLSID = "CLSID\\{A3FCE0F5-3493-419F-958A-ABA1250EC20B}"


class _Header(ctypes.Structure):
    # C tarafında #pragma pack yok: doğal 8 bayt hizası geçerli
    # (interval -> offset 40, sizeof = 80). pack burada YASAK.
    _fields_ = [
        ("write_idx", ctypes.c_uint32),
        ("read_idx", ctypes.c_uint32),
        ("state", ctypes.c_uint32),
        ("offsets", ctypes.c_uint32 * 3),
        ("type", ctypes.c_uint32),
        ("cx", ctypes.c_uint32),
        ("cy", ctypes.c_uint32),
        ("interval", ctypes.c_uint64),
        ("reserved", ctypes.c_uint32 * 8),
    ]


_OFF_WRITE = _Header.write_idx.offset
_OFF_READ = _Header.read_idx.offset
_OFF_STATE = _Header.state.offset
_OFF_CX = _Header.cx.offset
_OFF_CY = _Header.cy.offset
_OFF_INTERVAL = _Header.interval.offset

# 64-bit işaretçilerin kaybolmaması için dönüş tiplerini açıkça ver
_k32.CreateFileMappingW.restype = ctypes.c_void_p
_k32.MapViewOfFile.restype = ctypes.c_void_p
_k32.OpenFileMappingW.restype = ctypes.c_void_p

_qpc_freq = ctypes.c_int64(1)
_k32.QueryPerformanceFrequency(ctypes.byref(_qpc_freq))
_QPC_FREQ = float(_qpc_freq.value or 1)


def _now_ns() -> int:
    c = ctypes.c_int64(0)
    _k32.QueryPerformanceCounter(ctypes.byref(c))
    return int(c.value * 1_000_000_000.0 / _QPC_FREQ)


def _align32(n: int) -> int:
    return (n + 31) & ~31


def installed() -> bool:
    """OBS Virtual Camera DirectShow filtresi kurulu mu?"""
    try:
        import winreg
        k = winreg.OpenKey(winreg.HKEY_CLASSES_ROOT, _CLSID)
        winreg.CloseKey(k)
        return True
    except Exception:
        return False


class ObsVCam:
    """OBS sanal kamerasına NV12 kare yazan nesne (bağımlılıksız)."""

    def __init__(self, width: int, height: int, fps: float = 15.0):
        if np is None or cv2 is None:
            raise RuntimeError("numpy/opencv yok")
        if not installed():
            raise RuntimeError(
                "OBS Virtual Camera kurulu değil (OBS Studio kurulumu yeterli)")

        self.width = width - (width % 2)
        self.height = height - (height % 2)
        w, h = self.width, self.height
        if w < 2 or h < 2:
            raise RuntimeError("geçersiz çözünürlük")

        frame_size = w * h * 3 // 2

        # Başka bir yazar var mı? (aynı C mantığı)
        existing = _k32.OpenFileMappingW(_FILE_MAP_READ, False, _MAP_NAME)
        if existing:
            _k32.CloseHandle(existing)
            raise RuntimeError("OBS sanal kamerası zaten kullanılıyor")

        size = _align32(ctypes.sizeof(_Header))
        offsets = []
        for _ in range(3):
            offsets.append(size)
            size = _align32(size + frame_size + _FRAME_HEADER)

        handle = _k32.CreateFileMappingW(
            ctypes.c_void_p(-1), None, _PAGE_READWRITE, 0, size, _MAP_NAME)
        if not handle:
            raise OSError("dosya eşlemesi oluşturulamadı (%d)"
                          % (ctypes.get_last_error() or 0))
        if ctypes.get_last_error() == _ERROR_ALREADY_EXISTS:
            _k32.CloseHandle(handle)
            raise RuntimeError("OBS sanal kamerası zaten kullanılıyor")

        addr = _k32.MapViewOfFile(handle, _FILE_MAP_ALL_ACCESS, 0, 0, 0)
        if not addr:
            _k32.CloseHandle(handle)
            raise OSError("eşleme görüntülenemedi")

        self._handle = handle
        self._addr = addr
        self._size = size
        self._frame_size = frame_size
        self._offsets = offsets
        self._closed = False
        self._lock = threading.Lock()

        hdr = _Header()
        hdr.write_idx = 0
        hdr.read_idx = 0
        hdr.state = _STATE_STARTING
        for i, off in enumerate(offsets):
            hdr.offsets[i] = off
        hdr.type = 0                       # SHARED_QUEUE_TYPE_VIDEO
        hdr.cx = w
        hdr.cy = h
        hdr.interval = int(10_000_000.0 / max(1.0, fps))
        ctypes.memmove(addr, ctypes.byref(hdr), ctypes.sizeof(hdr))

        # NV12 tamponu (yeniden kullanılacak)
        self._nv12 = np.empty(frame_size, dtype=np.uint8)
        self._i420 = np.empty((h * 3 // 2, w), dtype=np.uint8)

        log.info("sanal webcam açıldı: %dx%d @ %.0f fps (OBS, paylaşımlı bellek)",
                 w, h, fps)

    # ------------------------------------------------------------------ yaz
    def send(self, bgr) -> None:
        """BGR (OpenCV) karesini sanal kameraya yazar."""
        if self._closed:
            return
        with self._lock:
            w, h = self.width, self.height
            if bgr.shape[0] != h or bgr.shape[1] != w:
                bgr = cv2.resize(bgr, (w, h), interpolation=cv2.INTER_AREA)

            # BGR -> I420 (Y, U, V düzlemli)
            i420 = cv2.cvtColor(bgr, cv2.COLOR_BGR2YUV_I420).reshape(-1)
            y_size = w * h
            cw, ch = w // 2, h // 2
            u = i420[y_size:y_size + cw * ch]
            v = i420[y_size + cw * ch:y_size + 2 * cw * ch]

            nv = self._nv12
            nv[:y_size] = i420[:y_size]
            nv[y_size + 0:2 * cw * ch + y_size:2] = u     # U, V, U, V ...
            nv[y_size + 1:2 * cw * ch + y_size:2] = v

            # 3 döngüsel yuvadan birine yaz
            inc = ctypes.c_uint32.from_address(self._addr + _OFF_WRITE).value + 1
            idx = inc % 3
            off = self._offsets[idx]
            ts = _now_ns()
            ctypes.c_uint64.from_address(self._addr + off).value = ts
            ctypes.memmove(self._addr + off + _FRAME_HEADER,
                            nv.ctypes.data, self._frame_size)
            ctypes.c_uint32.from_address(self._addr + _OFF_READ).value = inc
            ctypes.c_uint32.from_address(self._addr + _OFF_STATE).value = _STATE_READY

    # --------------------------------------------------------------- kapat
    def close(self) -> None:
        if self._closed:
            return
        self._closed = True
        try:
            ctypes.c_uint32.from_address(self._addr + _OFF_STATE).value = \
                _STATE_STOPPING
        except Exception:
            pass
        try:
            _k32.UnmapViewOfFile(ctypes.c_void_p(self._addr))
        except Exception:
            pass
        try:
            _k32.CloseHandle(self._handle)
        except Exception:
            pass
        log.info("sanal webcam kapatıldı")

    def __enter__(self):
        return self

    def __exit__(self, *a):
        self.close()
