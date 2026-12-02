# 💻 PC Kontrol Paneli (Mobil)

**Telefonun ana ekranı (launcher) olarak çalışan**, bilgisayarını kablolu/kablosuz olarak
otomatik eşleyen modern kontrol paneli.

```
┌────────────────────────────┐        USB kablo (adb reverse)  ┌──────────────────────────┐
│  📱 Android Launcher       │ ───────────────────────────────▶ │  💻 Windows PC Sunucusu  │
│  Panel · Kontrol · Notion │ ◀─────── veya aynı Wi-Fi ──────▶ │  Python (hafif servis)   │
└────────────────────────────┘        UDP keşif (otomatik)     └──────────────────────────┘
```

---

## ✨ Özellikler

| Kategori | Neler var |
|---|---|
| **Güç** | Kapat, Yeniden Başlat, Uyku, Hazırda Beklet, Kilitle, Oturumu Kapat, Ekranı Kapat, **Bilgisayarı Aç (Wake-on-LAN)**, IPTAL |
| **Parlaklık & Ses** | Parlaklık slider (WMI + DDC/CI), ses slider, sessize alma, medya tuşları (⏮ ⏯ ⏭) |
| **Anlık takip** | CPU %, CPU sıcaklığı, GPU %, GPU sıcaklığı, VRAM, RAM, Disk, indirme/yükleme hızı, FPS, işlem sayısı, sistem süresi, laptop bataryası |
| **Çalışma alanı** | Notion benzeri sayfalar: emoji ikon, başlık, metin, yapılacaklar, madde, alıntı, ayırıcı; sürükle-yer değiştir, çoğalt, sil; **otomatik kaydedilir** |
| **PC'de aç** | URL / klasör / exe aç, metni bilgisayarın panosuna gönder, PC'deki uygulamaları telefondan başlat |
| **Otomatik eşleşme** | Kablo takılınca `adb reverse` ile **anında** eşleşir; kablosuz ise UDP beacon ile PC'nin IP'sini bulur |
| **Launcher** | Ana ekran uygulaması olarak kurulur (`HOME` intent), 4 sekmeli, tek elle kullanım |
| **Hafif** | 1 sn'lik telemetri, servis tarafında tek arka plan iş parçacığı, telefonda Room **yok**, sadece dosya + tek WebSocket; cihazın ısınması engellenir |

---

## 🖥️ Sistem gereksinimleri

| | Gereken |
|---|---|
| **Bilgisayar** | Windows 10/11 (64-bit), Python **gerekmez** (`.exe` ile) |
| **Telefon / tablet** | **Android 5.0 (API 21) ve üzeri** |
| **Ağ** | Aynı Wi-Fi **veya** USB kablo (kablo için `adb`, [aşağıda](#2-usb-kablosu-ile-otomatik-eşleşme-en-hızlısı)) |
| **Ek** | NVIDIA kart varsa GPU sıcaklığı otomatik, yoksa `—` |

---

## 📦 Kurulum

### 0) Hızlı başlangıç (APK hazır!)

Derlenmiş, imzalı APK proje kökünde hazır:

```
dist/PC-Kontrol-Paneli-v1.0.apk        (≈1.3 MB, R8 ile küçültülmüş)  ← bunu kur
dist/PC-Kontrol-Paneli-v1.0-debug.apk  (geliştirme sürümü)
```

Telefona at → kur → **Ayarlar → Uygulamalar → Varsayılanlar → Ana ekran uygulaması → PC Kontrol**.

> Kendi cihazın için yeniden derlemek istersen `mobile/` klasörünü Android Studio ile açıp
> `Build → Build APK(s)` demen yeterli. Release imzası `mobile/keystore.jks`
> (şifre: `pckontrol123`, `mobile/keystore.properties` içinde).

### 1) PC tarafı (Windows) — 30 saniye

**A — `.exe` ile (önerilen, Python gerekmez):**

```
dist/PC-Kontrol-Paneli.exe   ← çift tıkla, çalışsın (≈69 MB, tek dosya)
```

1. `PC-Kontrol-Paneli.exe` dosyasını indir, herhangi bir yere koy (ör. `C:\PC Kontrol`).
2. Çift tıkla → **Yönetici** isteğini *Evet* ile onayla (parlaklık için).
3. Konsol penceresinde `Mobil -> PC kontrol paneli sunucusu` yazıyorsa hazırdır.
4. Aynı Wi-Fi'daysan telefon kendiliğinden bulur; USB kablosu için aşağıdaki 2. adıma bak.

> Açıılışta otomatik başlamasını istersen exe kısayolunu `shell:startup` klasörüne at
> (sağ tık → kısayol oluştur → kısayolu buraya yapıştır).
> BIOS/Ağ ayarı gereken **Wake-on-LAN** hariç, hiçbir ek kurulum gerekmez.

**B — Kaynakla (Python ile, geliştirmek isteyenler için):**

1. **Python 3.10+** kurulu olsun ([python.org](https://python.org)).
2. Klasörü aç ve şunu çalıştır:

```bat
cd pc-server
pip install -r requirements.txt
```

3. Sunucuyu başlat (yönetici — parlaklık için gerekli):

```bat
start_admin.bat
```

> Arka planda çalışır: `ws://0.0.0.0:5070` (veri) + `UDP 5071` (keşif).
> Windows açılışında otomatik başlamasını istersen `start_admin.bat` kısayolunu
> `shell:startup` klasörüne at.

#### FPS ölçümü

`requirements.txt` ile gelen **dxcam + opencv** sayesinde ekran FPS'i (oyun/video FPS'i)
otomatik ölçülür. Ölçüm, ekranın merkezindeki 640×360 bölgede yapılır (CPU maliyeti ~%6)
ve ekranda hiçbir şey değişmiyorsa panelde `—` gösterilir — sahte sayı yok.

* CPU'su düşük bir makinede kapatmak istersen sunucuyu `KPNL_NO_FPS=1` ortam değişkeniyle başlat.
* Panelde FPS `—` görmen normal: ekranda oyun/video çalışmıyorsa değer zaten anlamsızdır.

#### Sıcaklık okuma (opsiyonel ama önerilir)

- **NVIDIA** kart varsa sıcaklık/kullanım `nvidia-smi` ile otomatik gelir.
- CPU sıcaklığı için [LibreHardwareMonitor](https://www.librehardwaremonitor.com/)
  açıkken okunur. Kapalıysa panelde `—` görünür (güvenli: yine de çalışmaya devam eder).

### 2) USB kablosu ile otomatik eşleşme (en hızlısı)

1. Telefonda **Geliştirici seçenekleri → USB hata ayıklama** aç.
2. PC'ye [platform-tools](https://developer.android.com/tools/releases/platform-tools)
   indir ve `adb.exe`'nin yolunu PATH'e ekle (ya da klasörü `C:\platform-tools` yap).
3. Kablo tak → sunucu her 4 saniyede `adb reverse tcp:5070 tcp:5070` kurar.
4. Telefondaki uygulama **USB** etiketiyle bağlanır. **Hiçbir ayar gerekmez.**

### 3) Android uygulamasını kur (APK)

**A — Android Studio ile (önerilir, 5 dk):**

1. [Android Studio](https://developer.android.com/studio) kur.
2. `mobile/` klasörünü **Open** ile aç (Gradle senkronize olur).
3. `Build → Build App Bundle(s) / APK(s) → Build APK(s)`.
4. APK: `mobile/app/build/outputs/apk/debug/app-debug.apk`
5. USB ile `adb install app-debug.apk` ya da dosyayı telefona atıp kur.

**B — Komut satırı:**

```bat
cd mobile
gradlew assembleDebug     # geliştirme APK'si
gradlew assembleRelease    # imzalı + küçültülmüş APK
```

Release çıktısı: `mobile\app\build\outputs\apk\release\app-release.apk`
(bunu `dist\` klasörüne kopyalayıp `PC-Kontrol-Paneli-v1.0.apk` adını da verdim).

> Bu proje `gradlew.bat` wrapper dosyalarıyla birlikte gelir; yine de Android Studio
> kurulu değilse JDK 17 + Android SDK (command-line tools, `platforms;android-35`)
> indirmen gerekir. Android Studio hepsini otomatik kurar.

**C — Hazır derleme ortamıyla (bu bilgisayarda bir kez kuruldu):**

```powershell
powershell -ExecutionPolicy Bypass -File mobile\otomatik-build.ps1
```

JDK 17 + Android SDK + Gradle yoksa `%TEMP%\andbuild` içine otomatik indirir,
derler ve `EXITCODE=0` verirse APK hazırdır (sonraki çalıştırmalarda indirmez,
çevrimdışı tekrar çalıştırılabilir).

### 4) Launcher yap

*Telefonun ana ekranı → sağ üst üç nokta → Varsayılan ana ekran → **PC Kontrol***
veya **Ayarlar → Uygulamalar → Varsayılan uygulamalar → Ana ekran uygulaması**.

### 5) `.exe`'yi yeniden üretme (Windows sunucusu)

```bat
cd pc-server
pip install pyinstaller
python -m PyInstaller --noconfirm --clean --onefile --console --name "PC-Kontrol-Paneli" ^
  --icon icon.ico --collect-all comtypes --collect-all pycaw --collect-all monitorcontrol ^
  --collect-all dxcam --collect-submodules websockets --collect-submodules kpnl build_entry.py
```

Çıktı: `pc-server\dist\PC-Kontrol-Paneli.exe` (Python gerektirmez, tek dosya).
Kod değişince aynı komutu tekrar çalıştırman yeterli.

---

## 🕹 Kullanım

| Sekme | Ne yaparsın |
|---|---|
| **Panel** | FPS, sıcaklık, CPU/RAM/DISK/DISK, ağ hızı, sistem süresi, bağlantı durumu |
| **Kontrol** | Güç düğmeleri (onay sorar), parlaklık/ses slider, medya, PC'de aç, uygulama başlat |
| **Çalışma** | Notion tarzı sayfaların ve görevlerin (telefonda saklanır, senkron değil) |
| **Ayarlar** | Bağlantı durumu, `adb` cihaz listesi, elle IP, launcher ayarı, tercihler |

**Eşleşme sırası:** `USB (127.0.0.1)` → `beacon ile bulunan LAN IP` → `Ayarlar'da elle girilen IP`.
Biri bulunur bulunmaz bağlanır; bağlantı koparsa 1.5–10 sn içinde otomatik yeniden denenir.

---

## 🔌 Komut protokolü (WebSocket, JSON / saniyede 1 kez istatistik)

Sunucu → telefon: `{"type":"stats", ...}`, `{"type":"info",...}`, `{"type":"apps",...}`, `{"type":"result",...}`

Telefon → sunucu:

```json
{"action":"shutdown"}            // restart, sleep, hibernate, lock, logoff, monitoroff, cancel, emptytrash
{"action":"brightness","value":60}
{"action":"volume","value":35}   // mute, media:{key:"play|next|prev"}
{"action":"launch","target":"C:\\...\\app.exe"}
{"action":"open","target":"https://example.com"}
{"action":"clipboard","text":"metin"}
{"action":"apps"}  {"action":"info"}  {"action":"volume_get"}  {"action":"brightness_get"}
```

**Bilgisayarı açma (Wake-on-LAN)** doğrudan telefondan UDP sihirli paketle yapılır
(sunucu kapalıyken çalışmak zorunda). MAC adresi `info` mesajında otomatik gelir;
Ayarlar → Wake-on-LAN bölümünden elle de girebilirsin.

---

## 🛠 Sorun giderme

| Belirti | Çözüm |
|---|---|
| "PC bulunamadı" | PC'de `start_admin.bat` çalışıyor mu? Windows Güvenlik Duvarı'na **Python** için *Özel ağ → izin ver* ekle. |
| USB ile bağlanmıyor | `adb devices` → telefon **"USB hata ayıklama"** yetkisini *Kabul et*. Yol: `C:\platform-tools`. |
| Kablosuz bulamıyor | Aynı Wi-Fi'de olun; bazı router'larda *AP isolation* kapalı olmalı. Ayarlar → elle IP yaz. |
| Parlaklık çalışmıyor | `start_admin.bat` (yönetici) kullan; harici monitörde DDC/CI gerekir. |
| Ses çalışmıyor | `pip install pycaw comtypes` tekrar; hoparlörün etkin ses aygıtı olduğundan emin ol. |
| FPS `—` | Ekranda oyun/video yoksa normaldir. Denediğinde de yoksa `pip install -r requirements.txt` (dxcam + opencv) ve ekran sürücünü güncelle. |
| Sıcaklık `—` | LibreHardwareMonitor açık olsun (veya NVIDIA kartın olsun). |
| Uygulama "kasmıyor ama RAM" | Yayın (release) APK kullan; otomatik optimizasyon R8 + kaynak sıkıştırma açık. |

---

## 🔒 Güvenlik & gizlilik

* Trafik yerel ağda / kabloda kalır, **hiçbir veri dışarı gönderilmez**.
* Sunucu `0.0.0.0` dinler — sadece kendi ağında erişilebilir. Farklı ağlarda
  kullanılacaksa VPN/ports yönlendirme önerilir.
* Çalışma alanı notları **telefonun içinde** (`filesDir/workspace.json`) kalır.

## 🗂 Proje yapısı

```
├── dist/                  Hazır çıktılar (GitHub Releases'a bunları koy)
│   ├── PC-Kontrol-Paneli.exe            Windows sunucusu (tek dosya, Python'sız)
│   ├── PC-Kontrol-Paneli-v1.0.apk       Android uygulaması (imzalı, ≈1.3 MB)
│   └── PC-Kontrol-Paneli-v1.0-debug.apk
├── pc-server/             Windows tarafı (Python)
│   ├── kpnl/
│   │   ├── __main__.py   giriş (python -m kpnl)
│   │   ├── server.py     WebSocket sunucu + protokol
│   │   ├── stats.py      telemetri (CPU/GPU/SICAKLIK/FPS/RAM)
│   │   ├── controls.py   güç / parlaklık / ses / medya
│   │   ├── bridge.py     adb reverse + UDP beacon (otomatik eşleşme)
│   │   └── apps.py       Başlat menüsü uygulama listesi
│   ├── build_entry.py    PyInstaller girişi (.exe derlemesi)
│   ├── start.bat  start_admin.bat  kurulum.bat
│   └── requirements.txt
├── mobile/                Android uygulaması (Jetpack Compose, launcher)
│   ├── otomatik-build.ps1  JDK+SDK+Gradle indirip APK üreten betik
│   └── app/src/main/java/com/kontrol/panel/
│       ├── MainActivity.kt        sekmeler + launcher
│       ├── core/Connection.kt     otomatik eşleşme + WebSocket
│       ├── core/WakeOnLan.kt      bilgisayarı açma (sihirli paket)
│       ├── core/Workspace.kt      Notion benzeri notlar (JSON)
│       └── ui/                    Panel, Kontrol, Çalışma, Ayarlar
├── README.md  LICENSE  .gitignore
```
