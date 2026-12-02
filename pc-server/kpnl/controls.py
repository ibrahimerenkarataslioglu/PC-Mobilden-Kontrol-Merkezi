"""Bilgisayar üzerindeki kontrol eylemleri: güç, parlaklık, ses, uygulamalar."""
from __future__ import annotations

import ctypes
import os
import subprocess
import sys
import threading
import time

CREATE_NO_WINDOW = 0x08000000

_user32 = ctypes.windll.user32


def _run(cmd: list[str]) -> tuple[bool, str]:
    try:
        r = subprocess.run(cmd, capture_output=True, creationflags=CREATE_NO_WINDOW, timeout=15)
        err = (r.stderr or b"").decode("utf-8", "ignore").strip()
        return r.returncode == 0, err
    except Exception as e:  # noqa: BLE001
        return False, str(e)


def _ps(script: str) -> tuple[bool, str]:
    return _run(["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", script])


# ------------------------------------------------------------------ GÜÇ
def power(action: str) -> tuple[bool, str]:
    a = action.lower()
    if a == "shutdown":
        return _run(["shutdown", "/s", "/t", "3"])
    if a == "restart":
        return _run(["shutdown", "/r", "/t", "3"])
    if a == "sleep":
        return _run(["rundll32.exe", "powrprof.dll,SetSuspendState", "0,1,0"])
    if a == "hibernate":
        return _run(["shutdown", "/h"])
    if a == "lock":
        _user32.LockWorkStation()
        return True, "kilitlendi"
    if a == "logoff":
        return _run(["shutdown", "/l"])
    if a == "cancel":
        return _run(["shutdown", "/a"])
    if a == "monitoroff":
        ok, _ = _ps(
            "Add-Type -MemberDefinition "
            "'[DllImport(\"user32.dll\")]public static extern int SendMessage(int h,uint m,IntPtr w,IntPtr l);'"
            " -Name U -Namespace Win;"
            "[Win.U]::SendMessage(-1,0x0112,[IntPtr]0xF170,[IntPtr]2)"
        )
        return ok, "ekran kapatıldı"
    if a == "emptytrash":
        return _run(["powershell", "-NoProfile", "-Command",
                     "Clear-RecycleBin -Force -ErrorAction SilentlyContinue"])
    return False, "bilinmeyen eylem"


# ------------------------------------------------------------ PARLAKLIK
_bri_cache: dict = {"t": 0.0, "v": None}


def _from_ddc() -> int | None:
    """Harici monitörlerde DDC/CI ile parlaklık (monitorcontrol paketi)."""
    try:
        from monitorcontrol import get_monitors  # type: ignore
        for m in get_monitors():
            with m:
                v = m.get_brightness()
                if v:
                    return int(v[0])
    except Exception:
        pass
    return None


def get_brightness() -> int | None:
    if _bri_cache["v"] is not None and time.time() - float(_bri_cache["t"]) < 5:
        return int(_bri_cache["v"])          # PowerShell pahalıdır -> 5 sn önbellek
    ok, out = _ps(
        "(Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightness "
        "-ErrorAction SilentlyContinue).CurrentBrightness"
    )
    val = None
    if ok:
        for t in out.split():
            if t.strip().isdigit():
                val = int(t)
                break
    if val is None:
        val = _from_ddc()
    _bri_cache["v"] = val
    _bri_cache["t"] = time.time()
    return val


def set_brightness(value: int) -> tuple[bool, str]:
    v = max(0, min(100, int(value)))
    # 1) Dahili panel (dizüstü) -> WMI
    ok, out = _ps(
        "$v=%d;"
        "$d=Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightnessMethods "
        "-ErrorAction SilentlyContinue;"
        "if($d){$d.WmiSetBrightness(0,$v)|Out-Null;'ok'}else{'no'}" % v
    )
    if "ok" in (out or ""):
        _bri_cache["v"] = v
        _bri_cache["t"] = time.time()
        return True, "parlaklık %d" % v
    # 2) Harici monitör -> DDC/CI
    try:
        from monitorcontrol import get_monitors  # type: ignore
        for m in get_monitors():
            with m:
                m.set_brightness(v)
        _bri_cache["v"] = v
        _bri_cache["t"] = time.time()
        return True, "parlaklık %d (DDC)" % v
    except Exception as e:
        return False, "parlaklık ayarlanamadı: %s" % e


# ------------------------------------------------------------------- SES
class _Audio:
    def __init__(self):
        self._lock = threading.Lock()
        self._vol = None
        try:
            from pycaw.pycaw import AudioUtilities, IAudioEndpointVolume
            sp = AudioUtilities.GetSpeakers()
            try:  # yeni pycaw API
                self._vol = sp.EndpointVolume
            except Exception:  # eski pycaw API
                from comtypes import CLSCTX_ALL
                iface = sp.Activate(IAudioEndpointVolume._iid_, CLSCTX_ALL, None)
                self._vol = iface.QueryInterface(IAudioEndpointVolume)
        except Exception:
            self._vol = None

    def get(self) -> tuple[int | None, bool]:
        if not self._vol:
            return None, False
        try:
            return round(self._vol.GetMasterVolumeLevelScalar() * 100), bool(self._vol.GetMute())
        except Exception:
            return None, False

    def set(self, value: int) -> tuple[bool, str]:
        if not self._vol:
            return False, "ses aygıtı yok"
        try:
            self._vol.SetMasterVolumeLevelScalar(max(0, min(100, int(value))) / 100.0, None)
            return True, "ses %d" % int(value)
        except Exception as e:
            return False, str(e)

    def mute(self, state: bool | None = None) -> tuple[bool, str]:
        if not self._vol:
            return False, "ses aygıtı yok"
        try:
            cur = bool(self._vol.GetMute())
            target = cur if state is None else bool(state)
            self._vol.SetMute(1 if target else 0, None)
            return True, ("sessize alındı" if target else "ses açıldı")
        except Exception as e:
            return False, str(e)


audio = _Audio()


def set_volume(v: int) -> tuple[bool, str]:
    return audio.set(v)


def get_volume() -> tuple[int | None, bool]:
    return audio.get()


def toggle_mute(state: bool | None = None) -> tuple[bool, str]:
    return audio.mute(state)


# ---------------------------------------------------------- MEDYA / KLAVYE
_VK = {"play": 0xB3, "pause": 0xB3, "next": 0xB0, "prev": 0xB1,
       "volup": 0xAE, "voldown": 0xAF, "stop": 0xB2}


def media(key: str) -> tuple[bool, str]:
    vk = _VK.get(key.lower())
    if not vk:
        return False, "bilinmeyen tuş"
    _user32.keybd_event(vk, 0, 0, 0)
    _user32.keybd_event(vk, 0, 2, 0)          # KEYEVENTF_KEYUP
    return True, key


def clipboard_set(text: str) -> tuple[bool, str]:
    ok, out = _ps("Set-Clipboard -Value @'" + text.replace("'", "''") + "'")
    return (True, "panoya kopyalandı") if ok and "Set-Clipboard" not in (out or "") else (ok, out or "panoya kopyalandı")


def open_target(target: str) -> tuple[bool, str]:
    """URL, dosya veya klasörü PC'de açar."""
    t = (target or "").strip()
    if not t:
        return False, "hedef boş"
    try:
        if t.startswith(("http://", "https://")):
            os.startfile(t)
            return True, "açıldı"
        expanded = os.path.expandvars(os.path.expanduser(t))
        if os.path.exists(expanded):
            os.startfile(expanded)
            return True, "açıldı"
        # "notepad" gibi kısa komut adları
        if " " not in t and not t.endswith((".exe", ".lnk")):
            _run(["powershell", "-NoProfile", "-Command", "Start-Process '%s'" % t])
            return True, "başlatıldı"
    except Exception as e:  # noqa: BLE001
        return False, str(e)
    return False, "bulunamadı: %s" % t


def launch(path: str) -> tuple[bool, str]:
    try:
        os.startfile(path)
        return True, "başlatıldı"
    except Exception as e:  # noqa: BLE001
        return False, str(e)


def is_admin() -> bool:
    try:
        return bool(ctypes.windll.shell32.IsUserAnAdmin())
    except Exception:
        return False


def self_elevate() -> bool:
    """Gerekirse yönetici olarak yeniden başlatır (parlaklık/WMI için).

    True  -> yükseltme yapıldı, mevcut süreç kapanmalı
    False -> devam edilebilir (iznin reddedilmesi durumunda da çalışmaya devam eder)
    """
    if is_admin() or os.environ.get("KPNL_NO_ADMIN") == "1":
        return False
    try:
        h = ctypes.windll.shell32.ShellExecuteW(
            None, "runas", sys.executable, " ".join(sys.argv), None, 1
        )
        if isinstance(h, int) and h > 32:
            return True
    except Exception:
        pass
    return False
