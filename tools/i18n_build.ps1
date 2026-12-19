param(
    [switch]$List
)
# ساخت فایل‌های ترجمه assets/i18n/{fa,ar,en}.txt از فایل‌های شماره‌دار tools\i18n
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$i18n = Join-Path $root 'tools\i18n'
$assetsDir = Join-Path $root 'app\src\main\assets\i18n'
$utf8 = New-Object System.Text.UTF8Encoding($false)

function Read-Lines([string]$path) {
    return [IO.File]::ReadAllLines($path, [Text.Encoding]::UTF8)
}

function Decode([string]$b64) {
    return $utf8.GetString([Convert]::FromBase64String($b64))
}

function Escape([string]$s) {
    return $s.Replace('\', '\\').Replace("`r", '\r').Replace("`n", '\n').Replace("`t", '\t')
}

# کلیدهای پایه (۵۲۳ کلید اول) و کلیدهای جدید
$baseKeys = Read-Lines (Join-Path $root 'tools\i18n_base.b64.txt')
$allKeys = Read-Lines (Join-Path $root 'tools\i18n_keys_all.b64.txt')
$baseSet = New-Object 'System.Collections.Generic.HashSet[string]'
foreach ($k in $baseKeys) { [void]$baseSet.Add($k) }
$extraKeys = New-Object System.Collections.Generic.List[string]
$extraSet = New-Object 'System.Collections.Generic.HashSet[string]'
foreach ($k in $allKeys) {
    if (-not $baseSet.Contains($k) -and $extraSet.Add($k)) { $extraKeys.Add($k) }
}

if ($List) {
    $disp = New-Object System.Collections.Generic.List[string]
    $idx = 0
    foreach ($k in $extraKeys) {
        $idx++
        $disp.Add(("{0,3}`t{1}" -f $idx, (Escape (Decode $k))))
    }
    [IO.File]::WriteAllLines((Join-Path $i18n 'extra_keys_display.txt'), $disp, $utf8)
    [IO.File]::WriteAllLines((Join-Path $i18n 'extra_keys.b64.txt'), $extraKeys, $utf8)
    Write-Output ("base: " + $baseKeys.Count + " | all: " + $allKeys.Count + " | extras: " + $extraKeys.Count)
    return
}

function Read-Values([string]$prefix, [int]$expected) {
    $map = @{}
    foreach ($f in (Get-ChildItem $i18n -Filter ($prefix + '_*.txt') | Sort-Object Name)) {
        foreach ($line in (Read-Lines $f.FullName)) {
            if ($line -notmatch '^\s*(\d+)\t(.*)$') { continue }
            $i = [int]$Matches[1]
            if ($map.ContainsKey($i)) { throw ("تکرار شماره " + $i + " در " + $f.Name) }
            $map[$i] = $Matches[2]
        }
    }
    $missing = New-Object System.Collections.Generic.List[int]
    for ($i = 1; $i -le $expected; $i++) { if (-not $map.ContainsKey($i)) { $missing.Add($i) } }
    if ($missing.Count -gt 0) { throw ("$prefix : شماره‌های جاافتاده: " + ($missing -join ', ')) }
    return $map
}

$en = Read-Values 'en' $baseKeys.Count
$ar = Read-Values 'ar' $baseKeys.Count
$enExtra = Read-Values 'enx' $extraKeys.Count
$arExtra = Read-Values 'arx' $extraKeys.Count

foreach ($lang in @('en', 'ar')) {
    $lines = New-Object System.Collections.Generic.List[string]
    for ($i = 0; $i -lt $baseKeys.Count; $i++) {
        $key = Escape (Decode $baseKeys[$i])
        $val = if ($lang -eq 'en') { $en[$i + 1] } else { $ar[$i + 1] }
        $lines.Add($key + '=' + $val)
    }
    for ($i = 0; $i -lt $extraKeys.Count; $i++) {
        $key = Escape (Decode $extraKeys[$i])
        $val = if ($lang -eq 'en') { $enExtra[$i + 1] } else { $arExtra[$i + 1] }
        $lines.Add($key + '=' + $val)
    }
    # کلیدهای دستی (آرایه‌های ترجمه‌شده در زمان فراخوانی): کلید \t en \t ar \t fa
    $manualPath = Join-Path $i18n 'extra_manual.txt'
    if (Test-Path $manualPath) {
        foreach ($line in (Read-Lines $manualPath)) {
            if ($line.Trim().Length -eq 0) { continue }
            $parts = $line.Split("`t")
            if ($parts.Length -lt 3) { continue }
            if ($lang -eq 'en') { $lines.Add($parts[0] + '=' + $parts[1]) }
            else { $lines.Add($parts[0] + '=' + $parts[2]) }
        }
    }
    if (-not (Test-Path $assetsDir)) { New-Item -ItemType Directory -Path $assetsDir -Force | Out-Null }
    [IO.File]::WriteAllLines((Join-Path $assetsDir ($lang + '.txt')), $lines, $utf8)
    Write-Output ($lang + '.txt: ' + $lines.Count + ' entries')
}

# فایل فارسی: فقط بازنویسی نام برند
$faOverrides = Join-Path $i18n 'fa_overrides.txt'
if (Test-Path $faOverrides) {
    $lines = New-Object System.Collections.Generic.List[string]
    foreach ($line in (Read-Lines $faOverrides)) {
        if ($line.Trim().Length -eq 0) { continue }
        $eq = $line.IndexOf('=')
        if ($eq -le 0) { continue }
        $lines.Add($line.Substring(0, $eq) + '=' + $line.Substring($eq + 1))
    }
    if (-not (Test-Path $assetsDir)) { New-Item -ItemType Directory -Path $assetsDir -Force | Out-Null }
    [IO.File]::WriteAllLines((Join-Path $assetsDir 'fa.txt'), $lines, $utf8)
    Write-Output ('fa.txt: ' + $lines.Count + ' entries')
}

# بازنویسی‌های فارسی کلیدهای دستی (ستون چهارم)
$manualPath = Join-Path $i18n 'extra_manual.txt'
if (Test-Path $manualPath) {
    $extraFa = New-Object System.Collections.Generic.List[string]
    foreach ($line in (Read-Lines $manualPath)) {
        if ($line.Trim().Length -eq 0) { continue }
        $parts = $line.Split("`t")
        if ($parts.Length -ge 4 -and $parts[3].Trim().Length -gt 0) {
            $extraFa.Add($parts[0] + '=' + $parts[3])
        }
    }
    if ($extraFa.Count -gt 0) {
        $all = New-Object System.Collections.Generic.List[string]
        foreach ($l in (Read-Lines (Join-Path $assetsDir 'fa.txt'))) { $all.Add($l) }
        foreach ($l in $extraFa) { $all.Add($l) }
        [IO.File]::WriteAllLines((Join-Path $assetsDir 'fa.txt'), $all, $utf8)
        Write-Output ('fa.txt (+manual): ' + $all.Count + ' entries')
    }
}
