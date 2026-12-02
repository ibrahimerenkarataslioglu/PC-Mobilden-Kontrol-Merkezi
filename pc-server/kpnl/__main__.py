"""python -m kpnl  ->  PC Kontrol Paneli sunucusunu başlatır."""
from __future__ import annotations

import asyncio
import logging
import os
import sys

from . import APP_NAME, __version__


def _setup_console() -> None:
    os.system("")  # ANSI
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")  # type: ignore[attr-defined]
    except Exception:
        pass


def main() -> None:
    _setup_console()
    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
    )
    from . import controls

    if controls.self_elevate():  # parlaklık (WMI) için yönetici izni
        return
    if not controls.is_admin() and os.environ.get("KPNL_NO_ADMIN") != "1":
        print("[!] Yönetici izni yok: parlaklık ayarı çalışmayabilir.\n"
              "    Tam yetki için 'start_admin.bat' dosyasını çalıştırın.\n")

    print(r"""
   ____ _  __ ____  _   __   ____
  / __/| |/ // __/ | | / /  / _  |
 / /_  |   // /_   | |/ /  / /_/ |
/___/ |_/\//___/   |__/  /_____/   v%s
  Mobil -> PC kontrol paneli sunucusu
""" % __version__)
    try:
        from .server import main_async
        asyncio.run(main_async())
    except KeyboardInterrupt:
        print("\ndurduruldu.")
    except OSError as e:
        if getattr(e, "winerror", None) == 10048:
            print("\nPort 5070 zaten kullanılıyor - sunucu zaten çalışıyor olabilir.")
        else:
            raise


if __name__ == "__main__":
    main()
