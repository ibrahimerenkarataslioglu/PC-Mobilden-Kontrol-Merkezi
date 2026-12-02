"""PC'de yüklü uygulamaların listesi (Başlat menüsü kısayolları)."""
from __future__ import annotations

import os
import threading

_CREATE_NO_WINDOW = 0x08000000

_DIRS = [
    os.path.expandvars(r"%APPDATA%\Microsoft\Windows\Start Menu\Programs"),
    os.path.expandvars(r"%ProgramData%\Microsoft\Windows\Start Menu\Programs"),
    os.path.expandvars(r"%USERPROFILE%\Desktop"),
]

_cache: list[dict] = []
_cache_ts: float = 0.0
_lock = threading.Lock()


def _scan() -> list[dict]:
    items: dict[str, dict] = {}
    for base in _DIRS:
        if not os.path.isdir(base):
            continue
        for root, _dirs, files in os.walk(base):
            for f in files:
                if not f.lower().endswith((".lnk", ".exe", ".url")):
                    continue
                name = os.path.splitext(f)[0].strip()
                if not name or name.lower() in ("uninstall", "help"):
                    continue
                path = os.path.join(root, f)
                key = name.lower()
                if key not in items:
                    items[key] = {"name": name, "path": path}
                if len(items) >= 400:
                    return sorted(items.values(), key=lambda x: x["name"].lower())
    return sorted(items.values(), key=lambda x: x["name"].lower())


def list_apps(refresh: bool = False) -> list[dict]:
    global _cache, _cache_ts
    import time
    with _lock:
        if refresh or not _cache or time.time() - _cache_ts > 300:
            try:
                found = _scan()
                if found:
                    _cache = found
                _cache_ts = time.time()
            except Exception:
                pass
        return _cache
