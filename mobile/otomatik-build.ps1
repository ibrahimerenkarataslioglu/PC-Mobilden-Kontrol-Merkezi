param(
    [switch]$Release    # -Release → assembleRelease (imzalı) + dist/ kopyalama
)

$ErrorActionPreference = 'Continue'
$T = "$env:TEMP\andbuild"
New-Item -ItemType Directory -Force -Path $T | Out-Null
$ProgressPreference = 'SilentlyContinue'

function Fail($m) { Write-Output "HATA: $m"; exit 1 }

Write-Output "== JDK 17 =="
if (-not (Test-Path "$T\jdk\bin\javac.exe")) {
    Invoke-WebRequest -ErrorAction Stop -Uri "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse" -OutFile "$T\jdk.zip"
    if (-not (Test-Path "$T\jdk.zip")) { Fail "JDK indirilemedi" }
    Expand-Archive "$T\jdk.zip" "$T\jdkx" -Force
    $d = Get-ChildItem "$T\jdkx" -Directory | Select-Object -First 1
    Move-Item $d.FullName "$T\jdk"
}
$env:JAVA_HOME = "$T\jdk"
$env:Path = "$T\jdk\bin;" + $env:Path
if (-not (Test-Path "$T\jdk\bin\javac.exe")) { Fail "JDK kurulamadi" }
Write-Output "JDK hazir: $env:JAVA_HOME"

Write-Output "== Android cmdline-tools =="
if (-not (Test-Path "$T\cmdline-tools\bin\sdkmanager.bat")) {
    Invoke-WebRequest -ErrorAction Stop -Uri "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip" -OutFile "$T\cli.zip"
    if (-not (Test-Path "$T\cli.zip")) { Fail "cmdline-tools indirilemedi" }
    Expand-Archive "$T\cli.zip" "$T\clic" -Force
    if (Test-Path "$T\cmdline-tools") { Remove-Item "$T\cmdline-tools" -Recurse -Force }
    Move-Item "$T\clic\cmdline-tools" "$T\cmdline-tools"
}
if (-not (Test-Path "$T\cmdline-tools\bin\sdkmanager.bat")) { Fail "cmdline-tools kurulamadi" }
$env:ANDROID_HOME = "$T\sdk"
New-Item -ItemType Directory -Force -Path "$T\sdk" | Out-Null

# Lisansları kabul et (CLI etkileşimsiz çalıştığı için dosya olarak yazılır)
New-Item -ItemType Directory -Force -Path "$T\sdk\licenses" | Out-Null
Set-Content -Path "$T\sdk\licenses\android-sdk-license" -Encoding ASCII -Value @"
24333f8a63b6825ea9c5514f83c2829b004d1fee
84831b9409646a918e30573bab4c9c91346d8abd
504667f4c0de7af1a06de9f4b1727b84351f2910
"@
Set-Content -Path "$T\sdk\licenses\android-sdk-preview-license" -Encoding ASCII -Value "84831b9409646a918e30573bab4c9c91346d8abd"
Set-Content -Path "$T\sdk\licenses\android-sdk-arm-dbt-license" -Encoding ASCII -Value "859f317696f67ef3d7f30a50a5560e7834b43903"

Write-Output "== SDK paketleri (platform-35, build-tools) =="
$mgr = "$T\cmdline-tools\bin\sdkmanager.bat"
& $mgr --sdk_root="$T\sdk" "platform-tools" "platforms;android-35" "build-tools;35.0.0" 2>&1 | Out-String | Write-Output
if (-not (Test-Path "$T\sdk\platforms\android-35")) { Fail "platform android-35 kurulamadi" }
Write-Output "== lisanslar (yazildi) =="
Write-Output "== Gradle =="
if (-not (Test-Path "$T\gradle\gradle-8.9\bin\gradle.bat")) {
    Invoke-WebRequest -ErrorAction Stop -Uri "https://services.gradle.org/distributions/gradle-8.9-bin.zip" -OutFile "$T\gradle.zip"
    if (-not (Test-Path "$T\gradle.zip")) { Fail "gradle indirilemedi" }
    Expand-Archive "$T\gradle.zip" "$T\gradlex" -Force
    New-Item -ItemType Directory -Force -Path "$T\gradle" | Out-Null
    Move-Item "$T\gradlex\gradle-8.9" "$T\gradle\gradle-8.9"
}
if (-not (Test-Path "$T\gradle\gradle-8.9\bin\gradle.bat")) { Fail "gradle kurulamadi" }

Write-Output "== proje kopyala (ASCII yol) =="
$src = (Resolve-Path ".\mobile").Path
$dst = "$T\mobile"
if (Test-Path $dst) { Remove-Item $dst -Recurse -Force }
Copy-Item $src $dst -Recurse
$sdkPath = ($T -replace '\\','/') + "/sdk"
Set-Content -Path "$dst\local.properties" -Value "sdk.dir=$sdkPath" -Encoding ASCII
Set-Content -Path "$dst\gradle.properties" -Value @"
org.gradle.jvmargs=-Xmx3072m -Dfile.encoding=UTF-8
org.gradle.parallel=true
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
"@ -Encoding ASCII

# Sürüm adını build.gradle.kts'ten oku (dist dosya adı için)
$ver = "1.1"
$gradleKts = Get-Content "$src\app\build.gradle.kts" -Raw
if ($gradleKts -match 'versionName\s*=\s*"([^"]+)"') { $ver = $Matches[1] }

$task = if ($Release) { "assembleRelease" } else { "assembleDebug" }
Write-Output "== $task =="
Push-Location $dst
$env:ANDROID_HOME = "$T\sdk"
& "$T\gradle\gradle-8.9\bin\gradle.bat" --no-daemon --console=plain ":app:$task" 2>&1 | ForEach-Object { "$_" }
$code = $LASTEXITCODE
Pop-Location
Write-Output "EXITCODE=$code"
Get-ChildItem "$dst\app\build\outputs\apk" -Recurse -ErrorAction SilentlyContinue | Select-Object FullName, Length | Format-List

# Release APK'yi dist/ altına kopyala
if ($Release -and $code -eq 0) {
    $built = Get-ChildItem "$dst\app\build\outputs\apk\release" -Filter *.apk -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($built) {
        $dist = Join-Path (Split-Path $PSScriptRoot -Parent) "dist"
        New-Item -ItemType Directory -Force -Path $dist | Out-Null
        $out = Join-Path $dist "PC-Kontrol-Paneli-v$ver.apk"
        Copy-Item $built.FullName $out -Force
        Write-Output "APK kopyalandi: $out"
    } else {
        Write-Output "HATA: release APK bulunamadi"
        $code = 1
    }
}
Write-Output "== bitti =="
exit $code
