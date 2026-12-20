param(
    [string]$Jdk = $env:JAVA_HOME,
    [string]$Sdk = $env:ANDROID_SDK_ROOT,
    [switch]$NoInstall
)
# بیلد کامل APK بدون Gradle: aapt (منابع) + javac + d8 + zipalign + apksigner + adb install
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot

if (-not $Jdk -or -not (Test-Path (Join-Path $Jdk 'bin\javac.exe'))) { $Jdk = 'C:\dev\jdk\jdk-17.0.21.1+2' }
if (-not $Sdk -or -not (Test-Path $Sdk)) { $Sdk = 'C:\dev\android-sdk' }
$env:JAVA_HOME = $Jdk
$env:ANDROID_SDK_ROOT = $Sdk
$env:PATH = (Join-Path $Jdk 'bin') + ';' + $env:PATH

$btDir = Get-ChildItem (Join-Path $Sdk 'build-tools') -Directory -ErrorAction SilentlyContinue | Sort-Object { [version]($_.Name -replace '[^0-9\.].*$', '') } -Descending | Select-Object -First 1
if (-not $btDir) { throw "build-tools not found under $Sdk\build-tools" }
$bt = $btDir.FullName
$platDir = Get-ChildItem (Join-Path $Sdk 'platforms') -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
if (-not $platDir) { throw "platforms not found under $Sdk\platforms" }
$androidJar = Join-Path $platDir.FullName 'android.jar'
$javac = Join-Path $Jdk 'bin\javac.exe'
$keytool = Join-Path $Jdk 'bin\keytool.exe'

$versionName = '0.1'
$versionCode = '12'
$minSdk = '24'
$targetSdk = '36'

$build = Join-Path $root 'build'
if (Test-Path $build) { Remove-Item $build -Recurse -Force }
New-Item -ItemType Directory -Force (Join-Path $build 'gen'), (Join-Path $build 'classes'), (Join-Path $build 'dex') | Out-Null

$main = Join-Path $root 'app\src\main'
$res = Join-Path $main 'res'
$assets = Join-Path $main 'assets'
# aapt نسخه ۱ وجود package در manifest را لازم دارد؛ کپی موقت manifest با افزودن package ساخته می‌شود
$manifestSrc = Join-Path $main 'AndroidManifest.xml'
$manifest = Join-Path $build 'AndroidManifest.xml'
$manText = [IO.File]::ReadAllText($manifestSrc, [Text.Encoding]::UTF8)
if ($manText -notmatch '<manifest[^>]*\bpackage=') {
    $manText = [regex]::Replace($manText, '<manifest\b', '<manifest package="com.debtmanager.app"', 1)
}
[IO.File]::WriteAllText($manifest, $manText, (New-Object System.Text.UTF8Encoding($false)))
$aapt = Join-Path $bt 'aapt.exe'

Write-Output "[1/8] aapt: generating R.java"
& $aapt package -f -m -J (Join-Path $build 'gen') -M $manifest -S $res -A $assets -I $androidJar --min-sdk-version $minSdk --target-sdk-version $targetSdk --version-code $versionCode --version-name $versionName
if ($LASTEXITCODE -ne 0) { throw "aapt R.java generation failed" }

Write-Output "[2/8] javac: compiling Java sources"
$srcList = Join-Path $build 'sources.txt'
$sources = @()
# Ads.java به کتابخانه Google Mobile Ads نیاز دارد؛ در بیلد جایگزین بدون Gradle با استاب خالی جایگزین می‌شود
$sources += Get-ChildItem (Join-Path $main 'java') -Recurse -Filter *.java | Where-Object { $_.Name -ne 'Ads.java' } | ForEach-Object { $_.FullName }
$sources += Get-ChildItem (Join-Path $build 'gen') -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$stubDir = Join-Path $build 'stub\com\debtmanager\app'
New-Item -ItemType Directory -Force $stubDir | Out-Null
$stubAds = @'
package com.debtmanager.app;
import android.app.Activity;
import android.view.ViewGroup;
public final class Ads {
    private Ads() {}
    public static void init(Activity a) {}
    public static void attachBanner(Activity a, ViewGroup container) {}
    public static void onDebtSaved(Activity a) {}
    public static void showPrivacyOptions(Activity a) {}
}
'@
$stubPath = Join-Path $stubDir 'Ads.java'
[IO.File]::WriteAllText($stubPath, $stubAds, (New-Object System.Text.UTF8Encoding($false)))
$sources += $stubPath
# هر مسیر باید در argfile داخل گیومه باشد چون مسیر پروژه ممکن است فاصله داشته باشد
$quoted = $sources | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }
Set-Content -Path $srcList -Value ($quoted -join "`n") -Encoding ASCII
$prevEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
& $javac -encoding UTF-8 -source 8 -target 8 -nowarn -Xlint:none -bootclasspath $androidJar -d (Join-Path $build 'classes') "@$srcList" 2>$null
$javacCode = $LASTEXITCODE
$ErrorActionPreference = $prevEap
if ($javacCode -ne 0) { throw "javac failed" }

Write-Output "[3/8] d8: converting bytecode to dex"
# بسته‌بندی کلاس‌ها در یک JAR تا خط فرمان d8 کوتاه بماند (مسیر پروژه فاصله دارد)
$classesJar = Join-Path $build 'classes.jar'
& (Join-Path $Jdk 'bin\jar.exe') cf $classesJar -C (Join-Path $build 'classes') .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }
& (Join-Path $bt 'd8.bat') --lib $androidJar --min-api $minSdk --output (Join-Path $build 'dex') $classesJar
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Output "[4/8] aapt: packaging resources and manifest"
$unsigned = Join-Path $build 'app.unsigned.apk'
& $aapt package -f -M $manifest -S $res -A $assets -I $androidJar -F $unsigned --min-sdk-version $minSdk --target-sdk-version $targetSdk --version-code $versionCode --version-name $versionName
if ($LASTEXITCODE -ne 0) { throw "aapt packaging failed" }

Write-Output "[5/8] adding classes.dex"
Push-Location (Join-Path $build 'dex')
& $aapt add -f $unsigned 'classes.dex' | Out-Null
if ($LASTEXITCODE -ne 0) { Pop-Location; throw "aapt add dex failed" }
Pop-Location

Write-Output "[6/8] zipalign"
$aligned = Join-Path $build 'app.aligned.apk'
& (Join-Path $bt 'zipalign.exe') -f 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Output "[7/8] apksigner: signing"
$signDir = Join-Path $root 'signing'
New-Item -ItemType Directory -Force $signDir | Out-Null
$ks = Join-Path $signDir 'release.keystore'
if (-not (Test-Path $ks)) {
    # keytool روی stderr پیام می‌دهد؛ موقتاً خطای NativeCommand را غیرکشنده می‌کنیم
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & $keytool -genkeypair -keystore $ks -alias debtmanager -keyalg RSA -keysize 2048 -validity 10000 -storepass debtmanager123 -keypass debtmanager123 -dname "CN=DebtManager, OU=Mobile, O=DebtManager, L=Tehran, C=IR" *> $null
    $genCode = $LASTEXITCODE
    $ErrorActionPreference = $prevEap
    if ($genCode -ne 0 -or -not (Test-Path $ks)) { throw "keytool failed" }
}
$apk = Join-Path $build ("DebtManager-" + $versionName + ".apk")
& (Join-Path $bt 'apksigner.bat') sign --ks $ks --ks-key-alias debtmanager --ks-pass pass:debtmanager123 --key-pass pass:debtmanager123 --out $apk $aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }
& (Join-Path $bt 'apksigner.bat') verify $apk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }
Write-Output ("      APK: " + $apk + "  (" + [math]::Round((Get-Item $apk).Length / 1MB, 2) + " MB)")

if (-not $NoInstall) {
    Write-Output "[8/8] adb: installing on connected device"
    $adb = Join-Path $Sdk 'platform-tools\adb.exe'
    if (-not (Test-Path $adb)) { throw "adb not found at $adb" }
    & $adb install -r $apk
    if ($LASTEXITCODE -ne 0) { throw "adb install failed" }
    Write-Output "Installed successfully."
} else {
    Write-Output "[8/8] install skipped (-NoInstall)"
}
