"""Tek dosya .exe (PyInstaller) girişi.

    pyinstaller --onefile --windowed --icon icon.ico build_entry.py
"""
from kpnl.__main__ import main

if __name__ == "__main__":
    main()
