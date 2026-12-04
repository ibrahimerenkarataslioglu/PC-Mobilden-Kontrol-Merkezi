<div align="center">

# 💻 PC Kontrol Paneli

### *Bilgisayarını cebinden yönet — kablo tak, gerisini bırak.*

![Platform](https://img.shields.io/badge/platform-Windows%20%7C%20Android-0F172A?style=flat-square&logo=windows11&logoColor=white)
![Android](https://img.shields.io/badge/Android-5.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB?style=flat-square&logo=python&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Protocol](https://img.shields.io/badge/protokol-WebSocket%20%2B%20UDP-ff69b4?style=flat-square)
![License](https://img.shields.io/badge/lisans-MIT-green?style=flat-square)
![Release](https://img.shields.io/badge/sürüm-v1.1.1-blue?style=flat-square)

<br>

<img src="docs/screenshots/01-panel.png" width="270" alt="Panel sekmesi">

<br>

*Telefonun **ana ekranı (launcher)** olarak kurulur: PC'yi aç, kapat, uyu, sesini ve parlaklığını ayarla,
FPS/CPU/sıcaklığı canlı izle, **telefon kamerasını PC webcam'i olarak kullan**, Notion tarzı notlarını tut — hepsi tek uygulamada.*

</div>

---

<a id="icindekiler"></a>

## 📑 İçindekiler

1. [✨ Özellikler](#ozellikler)
2. [🖼 Ekran Görüntüleri](#ekran-goruntuleri)
3. [🖥️ Sistem Gereksinimleri](#sistem-gerksinimleri)
4. [📦 Kurulum](#kurulum)
   - [4.1 — Hızlı Başlangıç (hazır dosyalar)](#hizli-baslangic)
   - [4.2 — PC tarafı (Windows)](#pc-tarafi)
   - [4.3 — USB kablosu ile otomatik eşleşme](#usb-eslesme)
   - [4.4 — Android uygulamasını kur](#apk-kur)
   - [4.5 — Launcher (ana ekran) yap](#launcher)
   - [4.6 — Yeniden derleme (APK & .exe)](#yeniden-derleme)
5. [🕹️ Kullanım](#kullanim)
6. [🔌 Komut Protokolü](#protokol)
7. [🛠️ Sorun Giderme](#sorun-giderme)
8. [🔒 Güvenlik & Gizlilik](#guvenlik)
9. [🗂️ Proje Yapısı](#proje-yapisi)
10. [🤝 Katkı & Lisans](#katki)

---

<a id="ozellikler"></a>

## ✨ Özellikler

| Kategori | Neler var |
|---|---|
| **⚡ Güç** | Kapat, Yeniden Başlat, Uyku, Hazırda Beklet, Kilitle, Oturumu Kapat, Ekranı Kapat, **Bilgisayarı Aç (Wake-on-LAN)**, İptal |
| **🔆 Parlaklık & Ses** | Parlaklık slider (WMI + DDC/CI), ses slider, sessize alma, medya tuşları (⏮ ⏯ ⏭), ses %± tuşları |
| **📈 Anlık Takip** | FPS, CPU %, CPU sıcaklığı, GPU %, GPU sıcaklığı, VRAM, RAM, Disk, indirme/yükleme hızı, işlem sayısı, sistem süresi, laptop bataryası |
| **📝 Çalışma Alanı** | Notion benzeri sayfalar: emoji ikon, başlık, metin, yapılacaklar, madde, alıntı, ayırıcı — taşı, çoğalt, sil, **otomatik kaydedilir** |
| **🚀 PC'de Aç** | URL / klasör / exe başlat, metni bilgisayarın panosuna gönder, PC'deki uygulamaları telefondan çalıştır |
| **📷 Webcam** | Telefon kamerasını PC'nin webcam'i olarak yayınla — PC'de önizleme + **OBS Virtual Camera** (360p/480p/720p, ön/arka kamera, fener) |
| **🎨 Tema** | Açık / Koyu / **Sistem** (telefonun ayarını izler) — Ayarlar'dan tek dokunuşla |
| **🔌 Otomatik Eşleşme** | Kablo takılınca `adb reverse` ile **~4 saniyede** bağlanır; kablosuzken UDP beacon ile PC'nin IP'sini bulur; koparsa kendiliğinden yeniden dener |
| **🏠 Launcher** | Ana ekran uygulaması olarak kurulur (`HOME` intent), 5 sekmeli, tek elle kullanım |
| **🪶 Hafif** | 1 sn'lik telemetri, PC'de tek arka plan iş parçacığı, telefonda Room/DB **yok** (yalnızca JSON dosya + tek WebSocket) — eski cihazlarda akıcı |

---

<a id="ekran-goruntuleri"></a>

## 🖼 Ekran Görüntüleri

<table>
<tr>
<td align="center"><b>📷 Kamera</b><br><img src="docs/screenshots/05-kamera.png" width="250" alt="Kamera sekmesi"><br><sub>Telefon → PC webcam · 360p/480p/720p · OBS sanal kamera</sub></td>
<td align="center"><b>🎛 Kontrol</b><br><img src="docs/screenshots/02-kontrol.png" width="250" alt="Kontrol sekmesi"><br><sub>Güç düğmeleri · parlaklık/ses · medya · PC'de aç</sub></td>
<td align="center"><b>📝 Çalışma</b><br><img src="docs/screenshots/03-calisma.png" width="250" alt="Çalışma sekmesi"><br><sub>Notion tarzı sayfalar, görevler, otomatik kayıt</sub></td>
</tr>
<tr>
<td align="center"><b>⚙️ Ayarlar</b><br><img src="docs/screenshots/04-ayarlar.png" width="250" alt="Ayarlar sekmesi"><br><sub>Tema seçici · bağlantı · Wake-on-LAN</sub></td>
<td align="center"><b>🎨 Açık tema</b><br><img src="docs/screenshots/06-tema-acik.png" width="250" alt="Açık tema"><br><sub>Sistem / Açık / Koyu — tek dokunuşla</sub></td>
<td></td>
</tr>
</table>

> Görseller birebir gerçek cihazdan (Android 6.0 tablet) alınmıştır.

---

<a id="sistem-gerksinimleri"></a>

## 🖥️ Sistem Gereksinimleri

| | Gereken |
|---|---|
| **Bilgisayar** | Windows 10 / 11 (64-bit) — **Python gerekmez** (tek dosya `.exe` ile) |
| **Telefon / Tablet** | **Android 5.0 (API 21) ve üzeri** |
| **Bağlantı** | USB kablo (**adb** ile) **veya** aynı Wi-Fi ağı |
| **Ek (opsiyonel)** | NVIDIA kart → GPU sıcaklığı otomatik · [LibreHardwareMonitor](https://www.librehardwaremonitor.com/) → CPU sıcaklığı |

---

<a id="kurulum"></a>

## 📦 Kurulum

<a id="hizli-baslangic"></a>

### 4.1 — Hızlı Başlangıç (hazır dosyalar)

Hazır dosyalar **[Releases → v1.1.1](https://github.com/ibrahimerenkarataslioglu/PC-Mobilden-Kontrol-Merkezi/releases/tag/v1.1.1)** sayfasında (tek tıkla indirilir):

| Dosya | Boyut | Nereye |
|---|---|---|
| [`PC-Kontrol-Paneli.exe`](https://github.com/ibrahimerenkarataslioglu/PC-Mobilden-Kontrol-Merkezi/releases/download/v1.1.1/PC-Kontrol-Paneli.exe) | ≈72 MB | **Bilgisayara** (tek dosya, Python gerekmez) |
| [`PC-Kontrol-Paneli-v1.1.1.apk`](https://github.com/ibrahimerenkarataslioglu/PC-Mobilden-Kontrol-Merkezi/releases/download/v1.1.1/PC-Kontrol-Paneli-v1.1.1.apk) | ≈2 MB | **Telefona** (imzalı, R8 ile küçültülmüş) |

**3 adım:**

1. `.exe`'yi bilgisayara koy → çift tıkla → *Yönetici* isteğine **Evet** de.
2. `.apk`'yi telefona at → **kur** (bilinmeyen kaynak izni isteyebilir).
3. Kabloyu tak (ya da aynı Wi-Fi'de ol) → uygulama kendiliğinden bağlanır.

> Devamı için aşağıdaki adımları oku: [PC tarafı](#pc-tarafi) → [USB eşleşme](#usb-eslesme) → [Launcher](#launcher).

---

<a id="pc-tarafi"></a>

### 4.2 — PC tarafı (Windows)

**Yol A — `.exe` ile (önerilen, Python gerekmez)**

1. [Releases sayfasından](https://github.com/ibrahimerenkarataslioglu/PC-Mobilden-Kontrol-Merkezi/releases/download/v1.1.1/PC-Kontrol-Paneli.exe) `PC-Kontrol-Paneli.exe` dosyasını indir, herhangi bir yere koy (örn. `C:\PC Kontrol`).
2. Çift tıkla → **Yönetici** isteğini *Evet* ile onayla (parlaklık/WMI için gerekir).
3. Konsol penceresinde `Mobil -> PC kontrol paneli sunucusu` yazıyorsa **hazır**.

```
ws://0.0.0.0:5070   ← komutlar + istatistik akışı
UDP 5071            ← kablosuz keşif (beacon)
```

> **Windows açılışında otomatik başlasın:** exe kısayolunu `Win + R` → `shell:startup` klasörüne yapıştır.

**Yol B — Python kaynak kodundan**

```bat
cd pc-server
pip install -r requirements.txt
start_admin.bat
```

**FPS ölçümü:** `dxcam + opencv` ile ekranın merkezindeki 640×360 bölgede ölçülür (CPU maliyeti ~%6).
Ekranda oyun/video çalışmıyorsa panelde **`—`** gösterilir — sahte sayı yok. Kapatmak istersen
`KPNL_NO_FPS=1` ortam değişkeniyle başlat.

**Sıcaklık:** NVIDIA kartta `nvidia-smi` ile otomatik; CPU sıcaklığı için [LibreHardwareMonitor](https://www.librehardwaremonitor.com/) açıkken okunur. Kapalıysa `—` görünür, sunucu yine çalışır.

---

<a id="usb-eslesme"></a>

### 4.3 — USB kablosu ile otomatik eşleşme (en hızlısı)

1. **PC'ye adb indir:** [platform-tools](https://developer.android.com/tools/releases/platform-tools)
   → zip'i çıkar → klasörü **`C:\platform-tools`** yap (program bu yolu otomatik bulur).
2. **Telefonda:** `Ayarlar → Telefon hakkında → Yapı numarası` ×7 → `Geliştirici seçenekleri → USB hata ayıklama → açık`.
3. **Kabloyu tak** → telefonda **"USB hata ayıklamaya izin ver"** → *Her zaman bu bilgisayardan izin ver* ✓
4. Sunucu 4 saniyede bir `adb reverse tcp:5070 tcp:5070` kurar → uygulama **`🔌 USB`** rozetiyle bağlanır.

**Hiçbir ayar gerekmez.** Kablo koparsa sunucu kendiliğinden yeniden dener.

<details>
<summary><b>adb gerçekten kurulu mu? Kontrol komutları</b></summary>

```bat
C:\platform-tools\adb.exe devices
C:\platform-tools\adb.exe reverse --list
```

Beklenen çıktı: cihaz satırı (`... device`) ve `tcp:5070 tcp:5070`.
</details>

---

<a id="apk-kur"></a>

### 4.4 — Android uygulamasını kur (APK)

**A — Hazır APK (en kolay):** [Releases sayfasından](https://github.com/ibrahimerenkarataslioglu/PC-Mobilden-Kontrol-Merkezi/releases/download/v1.1.1/PC-Kontrol-Paneli-v1.1.1.apk) `PC-Kontrol-Paneli-v1.1.1.apk` dosyasını indir, telefona at → kur.

**B — Kendin derle (3 yol):**

```powershell
# 1) Otomatik ortam (JDK+SDK+Gradle indirir, sonraki çalıştırmalarda indirmez)
powershell -ExecutionPolicy Bypass -File mobile\otomatik-build.ps1

# 2) Android Studio: mobile/ klasörünü aç → Build → Build APK(s)

# 3) Komut satırı (JDK + SDK kuruluysa)
cd mobile
gradlew assembleRelease
```

Çıktı: `mobile\app\build\outputs\apk\release\app-release.apk`

---

<a id="launcher"></a>

### 4.5 — Launcher (ana ekran) yap

> Telefonun ana ekranı → sağ üst **⋮** → **Varsayılan ana ekran** → **PC Kontrol**
>
> veya **Ayarlar → Uygulamalar → Varsayılan uygulamalar → Ana ekran uygulaması → PC Kontrol**

Böylece telefonun ana düğmesi doğrudan paneli açar.

---

<a id="yeniden-derleme"></a>

### 4.6 — Yeniden derleme (kodu değiştirenler için)

**APK:**

```powershell
powershell -ExecutionPolicy Bypass -File mobile\otomatik-build.ps1
# bittiğinde EXITCODE=0 yazarsa APK hazırdır → dist/ içine kopyalanır
```

**Windows `.exe`:**

```bat
cd pc-server
pip install pyinstaller
python -m PyInstaller --noconfirm PC-Kontrol-Paneli.spec
```

Çıktı: `pc-server\dist\PC-Kontrol-Paneli.exe`

> `build/` klasörü kilitliyse önce `pc-server\build`'i silip tekrar dene.

> Düzenleme için **VS Code** yeterli: `Python` + `Kotlin` eklentileri.
> `dist/`, `build/`, `.gradle/` klasörleri çıktıdır — dokunma.

---

<a id="kullanim"></a>

## 🕹️ Kullanım

| Sekme | Ne yaparsın |
|---|---|
| **🎛 Panel** | FPS, CPU/GPU sıcaklığı, CPU·RAM·DISK·Ağ kutuları, sistem süresi, bağlantı rozeti |
| **📷 Kamera** | Telefon kamerasını PC webcam'i olarak yayınla — çözünürlük (360p/480p/720p), ön/arka kamera, fener; PC'de önizleme + OBS sanal kamera |
| **⚡ Kontrol** | 8 güç düğmesi (onay sorar), parlaklık/ses slider, medya, PC'de aç, uygulama başlat |
| **📝 Çalışma** | Sayfalar, görevler ve notlar — telefonda saklanır, **otomatik kaydedilir** |
| **⚙️ Ayarlar** | Bağlantı durumu, `adb` cihaz listesi, elle IP, **tema (Sistem/Açık/Koyu)**, launcher ayarı, titreşim/ekran tercihleri, Wake-on-LAN |

### Eşleşme sırası (otomatik)

```
1) USB  →  ws://127.0.0.1:5070     (adb reverse — anında)
2) LAN  →  ws://<bulunan-IP>:5070   (UDP beacon ile otomatik keşif)
3) Elle →  ws://<senin-girdiğin-IP>:5070   (Ayarlar → Sunucu adresi)
```

Biri bulunur bulunmaz bağlanır; bağlantı koparsa **1,5–10 sn** içinde kendiliğinden yeniden denenir.

### Güç düğmeleri

| Düğme | Ne yapar |
|---|---|
| Kapat / Yeniden Başlat | Windows kapanır / yeniden başlar (geri sayım iptal edilebilir) |
| Uyku / Hazırda Beklet | Düşük güç modu / tamamen kapanır ama RAM korunur |
| Kilitle / Oturumu Kapat | Ekran kilitlenir / kullanıcı oturumu kapanır |
| Ekranı Kapat | Monitör kapanır, PC çalışmaya devam eder |
| **Bilgisayarı Aç** | Wake-on-LAN sihirli paketi (sunucu **kapalıyken** bile çalışır) |
| İptal | Bekleyen `shutdown / restart` geri alınır |

---

<a id="protokol"></a>

## 🔌 Komut Protokolü

Tek WebSocket (`5070`) + JSON. Sunucu → telefon her saniye `stats` yollar.

**Sunucu → telefon:** `{"type":"stats",…}` · `{"type":"info",…}` · `{"type":"apps",…}` · `{"type":"result",…}`

**Telefon → sunucu:**

```json
{"action":"shutdown"}              // restart, sleep, hibernate, lock, logoff, monitoroff, cancel, emptytrash
{"action":"brightness","value":60}
{"action":"volume","value":35}     // mute · media:{key:"play"|"next"|"prev"}
{"action":"launch","target":"C:\\...\\app.exe"}
{"action":"open","target":"https://example.com"}
{"action":"clipboard","text":"metin"}
{"action":"video_start","fps":15}  // webcam yayınını başlat · video_stop · video_status
{"action":"apps"}  {"action":"info"}  {"action":"volume_get"}  {"action":"brightness_get"}
```

**Webcam akışı:** telefon kareleri aynı WebSocket üzerinden **binary frame** (JPEG) olarak yollar;
sunucu önizleme penceresini açar ve kuruluysa **OBS Virtual Camera**'ya yansıtır.
Durum `{"type":"video_status","active":…,"fps":…,"virtual":…}` olarak telefona bildirilir.

**Wake-on-LAN** doğrudan telefondan UDP sihirli paketle gönderilir (sunucu kapalıyken de çalışır);
MAC adresi `info` mesajında otomatik gelir, gerekirse Ayarlar'dan elle girilir.

---

<a id="sorun-giderme"></a>

## 🛠️ Sorun Giderme

| Belirti | Çözüm |
|---|---|
| **"PC bulunamadı"** | PC'de sunucu açık mı? `PC-Kontrol-Paneli.exe` penceresi duruyor mu? Aynı Wi-Fi'de misin? |
| **"Paket ayrıştırma hatası"** | APK'nın boyutu ≈2 MB olmalı. Bozuksa tekrar indir. Tablet Android 5.0+ olmalı. |
| **USB ile bağlanmıyor** | `adb devices` → cihaz `device` görünmeli. Telefonda *İzin ver* penceresine bas. Ekran uyukuyorsa uyandır. Farklı/veri taşıyan kablo dene. |
| **Kablosuz bulamıyor** | Aynı ağda olun; Ayarlar → **Sunucu adresi**'ne PC'nin IP'sini elle yaz. Güvenlik duvarı 5070/tcp + 5071/udp için izin ver. |
| **Parlaklık çalışmıyor** | Sunucuyu **yönetici** olarak başlat (`start_admin.bat` / UAC'ye Evet). Harici monitörde DDC/CI gerekir. |
| **Ses çalışmıyor** | `pip install -r requirements.txt` (pycaw + comtypes); etkin ses aygıtının hoparlör olduğundan emin ol. |
| **FPS `—`** | Ekranda oyun/video yoksa normaldir. Yine de yoksa `pip install -r requirements.txt` (dxcam + opencv) ve ekran sürücünü güncelle. |
| **Sıcaklık `—`** | NVIDIA kartta `nvidia-smi` kurulu mu? CPU için LibreHardwareMonitor açık olsun. |
| **Uygulama "kasıyor"** | Release APK kullan (R8 + kaynak sıkıştırma açık). Sunucuyu `KPNL_NO_FPS=1` ile başlat. |
| **Bağlantı sürekli kopuyor** | Kablo/USB portunu kontrol et, ekranı açık tut, sunucuyu yeniden başlat. |

---

<a id="guvenlik"></a>

## 🔒 Güvenlik & Gizlilik

- Trafik **yalnızca kabloda / yerel ağda** kalır — **hiçbir veri dışarı gönderilmez**, internet gerekmez.
- Sunucu `0.0.0.0` dinler; yalnızca kendi ağında erişilebilir. **Bilmediğin ağlarda kullanma.**
- Çalışma alanı notları **telefonun içinde** (`filesDir/workspace.json`) saklanır, hiçbir sunucuya gitmez.
- Yıkıcı komutlar (kapat/yeniden başlat) telefonda **onay penceresi** ile korunur.

---

<a id="proje-yapisi"></a>

## 🗂️ Proje Yapısı

```
├── docs/screenshots/            README ekran görüntüleri
├── pc-server/                   Windows tarafı (Python)
│   ├── kpnl/
│   │   ├── __main__.py         giriş (python -m kpnl)
│   │   ├── server.py           WebSocket sunucu + protokol (binary kareler dahil)
│   │   ├── video.py            webcam: önizleme + OBS sanal kamera besleme
│   │   ├── vcam.py             OBS Virtual Camera çıkışı (pyvirtualcam gerekmez)
│   │   ├── stats.py            telemetri (CPU/GPU/SICAKLIK/FPS/RAM)
│   │   ├── controls.py         güç / parlaklık / ses / medya
│   │   ├── bridge.py           adb reverse + UDP beacon (otomatik eşleşme)
│   │   └── apps.py             Başlat menüsü uygulama listesi
│   ├── build_entry.py          PyInstaller girişi
│   ├── start.bat · start_admin.bat · kurulum.bat
│   └── requirements.txt
├── mobile/                      Android uygulaması (Jetpack Compose)
│   ├── otomatik-build.ps1       JDK+SDK+Gradle indirip APK üreten betik
│   └── app/src/main/java/com/kontrol/panel/
│       ├── MainActivity.kt      sekmeler + launcher
│       ├── core/Connection.kt   otomatik eşleşme + WebSocket + kare gönderimi
│       ├── core/WakeOnLan.kt    bilgisayarı açma (sihirli paket)
│       ├── core/Workspace.kt    Notion benzeri notlar (JSON)
│       ├── ui/Camera.kt         webcam yayın ekranı (CameraX)
│       ├── ui/theme/Theme.kt    açık/koyu palet + tema seçimi
│       └── ui/                  Panel · Kamera · Kontrol · Çalışma · Ayarlar
├── README.md · LICENSE · .gitignore
```

---

<a id="katki"></a>

## 🤝 Katkı & Lisans

Kod düzenlemek için **VS Code** + `Python` ve `Kotlin` eklentileri yeterlidir.
Değişiklik sonrası APK'yi `mobile\otomatik-build.ps1` ile yeniden derleyebilirsin.

**Yol haritası fikirleri:** görev hatırlatıcısı, çoklu PC desteği,
ekran görüntüsü/işlem seçici, Türkçe/İngilizce dil seçimi.

<br>

<div align="center">

**[MIT License](LICENSE)** © 2026 PC Kontrol Paneli

*Yıldız ⭐ vermek projeyi görünür kılar — teşekkürler!*

</div>
