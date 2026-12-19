param(
    [switch]$NoWrite,
    [string]$KeysOut = 'tools\i18n_keys_all.b64.txt'
)
# ابزار یک‌باره: قرار دادن رشته‌های فارسی در T.t("...") و استخراج کلیدهای ترجمه
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dir = Join-Path $root 'app\src\main\java\com\debtmanager\app'
$rx = [regex]'"(?:[^"\\\r\n]|\\.)*"'

function Decode-Java([string]$tok) {
    $s = $tok.Substring(1, $tok.Length - 2)
    $out = New-Object System.Text.StringBuilder
    for ($i = 0; $i -lt $s.Length; $i++) {
        $ch = $s[$i]
        if ($ch -eq '\' -and $i + 1 -lt $s.Length) {
            $n = $s[++$i]
            switch ($n) {
                'n' { [void]$out.Append("`n") }
                'r' { [void]$out.Append("`r") }
                't' { [void]$out.Append("`t") }
                'b' { [void]$out.Append("`b") }
                'f' { [void]$out.Append("`f") }
                '"' { [void]$out.Append('"') }
                "'" { [void]$out.Append("'") }
                '\' { [void]$out.Append('\') }
                'u' {
                    $hex = $s.Substring($i + 1, 4)
                    [void]$out.Append([char][Convert]::ToInt32($hex, 16))
                    $i += 4
                }
                default { [void]$out.Append($n) }
            }
        } else {
            [void]$out.Append($ch)
        }
    }
    return $out.ToString()
}

function Evaluate-StringExpr([string]$expr) {
    $b = New-Object System.Text.StringBuilder
    foreach ($m in $rx.Matches($expr)) { [void]$b.Append((Decode-Java $m.Value)) }
    return $b.ToString()
}

$order = New-Object System.Collections.Generic.List[string]
$seen = New-Object 'System.Collections.Generic.HashSet[string]'
function Add-Key([string]$k) {
    if (-not [string]::IsNullOrEmpty($k) -and $seen.Add($k)) { $order.Add($k) }
}

# ---------- استخراج متن کامل ثابت‌های Help.java ----------
$helpPath = Join-Path $dir 'Help.java'
$helpSrc = [IO.File]::ReadAllText($helpPath, [Text.Encoding]::UTF8)
$helpKeys = New-Object System.Collections.Generic.List[string]

function Split-TopLevel([string]$text) {
    $parts = New-Object System.Collections.Generic.List[string]
    $sb = New-Object System.Text.StringBuilder
    $inStr = $false; $depth = 0
    for ($i = 0; $i -lt $text.Length; $i++) {
        $ch = $text[$i]
        if ($inStr) {
            [void]$sb.Append($ch)
            if ($ch -eq '\' -and $i + 1 -lt $text.Length) { [void]$sb.Append($text[++$i]) }
            elseif ($ch -eq '"') { $inStr = $false }
        } else {
            if ($ch -eq '"') { $inStr = $true; [void]$sb.Append($ch) }
            elseif ($ch -eq '(' -or $ch -eq '{' -or $ch -eq '[') { $depth++; [void]$sb.Append($ch) }
            elseif ($ch -eq ')' -or $ch -eq '}' -or $ch -eq ']') { $depth--; [void]$sb.Append($ch) }
            elseif ($ch -eq ',' -and $depth -eq 0) { $parts.Add($sb.ToString()); $sb.Clear() }
            else { [void]$sb.Append($ch) }
        }
    }
    if ($sb.Length -gt 0) { $parts.Add($sb.ToString()) }
    return $parts
}

$rxTab = [regex]'(?s)public\s+static\s+final\s+String\[\]\s+TAB_HELP\s*=\s*\{(.*?)\};'
$mTab = $rxTab.Match($helpSrc)
if ($mTab.Success) {
    foreach ($part in (Split-TopLevel $mTab.Groups[1].Value)) {
        $v = Evaluate-StringExpr $part
        if ($v.Length -gt 0) { $helpKeys.Add($v); Add-Key $v }
    }
}
$rxConst = [regex]'(?s)public\s+static\s+final\s+String\s+(\w+)\s*=\s*(.*?);'
foreach ($m in $rxConst.Matches($helpSrc)) {
    $v = Evaluate-StringExpr $m.Groups[2].Value
    if ($v.Length -gt 0) { $helpKeys.Add($v); Add-Key $v }
}

# ---------- پیمایش فایل‌های جاوا و قرار دادن T.t ----------
$skipFiles = @('T.java', 'Jalali.java', 'Fmt.java', 'Help.java')
$files = Get-ChildItem $dir -Filter *.java | Sort-Object Name
$changedFiles = New-Object System.Collections.Generic.List[string]
$literalCount = 0

foreach ($f in $files) {
    if ($skipFiles -contains $f.Name) { continue }
    $src = [IO.File]::ReadAllText($f.FullName, [Text.Encoding]::UTF8)
    $lines = $src -split "`n"
    $skipLine = New-Object 'System.Collections.Generic.HashSet[int]'
    $inModelTypes = $false
    for ($ln = 0; $ln -lt $lines.Length; $ln++) {
        $line = $lines[$ln]
        if ($f.Name -eq 'Models.java') {
            if ($line -match 'TYPE_NAMES\s*=') { $inModelTypes = $true }
            if ($inModelTypes) { [void]$skipLine.Add($ln) }
            if ($inModelTypes -and $line -match '^\s*\};\s*$') { $inModelTypes = $false }
            if ($line -match '\.contains\(') { [void]$skipLine.Add($ln) }
        }
        if ($f.Name -eq 'MainActivity.java' -and ($line -match 'NAV_TITLES\s*=' -or $line -match 'HEAD_TITLES\s*=' -or $line -match 'HEAD_SUBS\s*=')) {
            # آرایه‌های چندخطی سرصفحه: تا خط پایانی که با }; تمام می‌شود
            for ($k = $ln; $k -lt $lines.Length; $k++) {
                [void]$skipLine.Add($k)
                if ($lines[$k] -match '\}\s*;\s*$') { break }
            }
        }
        if ($f.Name -eq 'DebtFormActivity.java' -and $line -match 'INTERVAL_NAMES\s*=') { [void]$skipLine.Add($ln) }
        if ($f.Name -eq 'Export.java' -and $line -match 'FOOTER\s*=') { [void]$skipLine.Add($ln) }
        if ($f.Name -eq 'Db.java' -and $line -match 'db\.execSQL\(' -and $line -match 'UPDATE categories') { [void]$skipLine.Add($ln) }
        # Db: دستورهای SQL چندخطی که Persian LIKE دارند
        if ($f.Name -eq 'Db.java' -and $line -match 'LIKE ''%' -and $line -match 'db\.execSQL') { [void]$skipLine.Add($ln) }
    }

    # جایگزینی در سطح متن با حفظ شماره خطوط (خطوط با \n جدا شده‌اند)
    $sb = New-Object System.Text.StringBuilder
    for ($ln = 0; $ln -lt $lines.Length; $ln++) {
        $line = $lines[$ln]
        $nl = if ($ln -lt $lines.Length - 1) { "`n" } else { '' }
        if ($skipLine.Contains($ln) -or -not $line.Contains('"')) {
            [void]$sb.Append($line).Append($nl)
            continue
        }
        $newLine = $rx.Replace($line, [System.Text.RegularExpressions.MatchEvaluator]{
            param($m)
            $tok = $m.Value
            $decoded = Decode-Java $tok
            if ($decoded -notmatch '[\u0600-\u06FF]') { return $tok }
            # اگر از قبل داخل T.t باشد دست نمی‌زنیم
            $idx = $m.Index
            $before = ''
            if ($idx -ge 3) { $before = $line.Substring($idx - 3, 3) }
            if ($before -eq 'T.t') { Add-Key $decoded; return $tok }
            $script:literalCount++
            Add-Key $decoded
            return 'T.t(' + $tok + ')'
        })
        [void]$sb.Append($newLine).Append($nl)
    }
    $out = $sb.ToString()
    if ($out -ne $src) {
        $changedFiles.Add($f.Name)
        if (-not $NoWrite) { [IO.File]::WriteAllText($f.FullName, $out, (New-Object System.Text.UTF8Encoding($false))) }
    }
}

# ---------- کلیدهای دستی (T.t های موجود در فایل‌های دستی) ----------
$manualKeys = @('امروز', 'فردا', 'دیروز', ' روز دیگر', ' روز گذشته', ' تومان', ' میلیارد', ' میلیون', ' هزار',
    'قسط یک‌جا', 'قسط ماهانه', 'قسط بانکی ماهانه', 'قسط اقساط متفاوت')
foreach ($k in $manualKeys) { Add-Key $k }

# ---------- جهت و جاذبه ----------
if (-not $NoWrite) {
    foreach ($f in (Get-ChildItem $dir -Filter *.java)) {
        $src = [IO.File]::ReadAllText($f.FullName, [Text.Encoding]::UTF8)
        $out = $src.Replace('View.LAYOUT_DIRECTION_RTL', 'T.dir()').Replace('View.TEXT_DIRECTION_RTL', 'T.textDir()').Replace('Gravity.RIGHT', 'Gravity.START')
        if ($out -ne $src) { [IO.File]::WriteAllText($f.FullName, $out, (New-Object System.Text.UTF8Encoding($false))) }
    }
}

$keysFile = Join-Path $root $KeysOut
$dispFile = [IO.Path]::ChangeExtension($keysFile, '.display.txt')
if (-not $NoWrite) {
    $b64 = New-Object System.Collections.Generic.List[string]
    $disp = New-Object System.Collections.Generic.List[string]
    $utf8 = New-Object System.Text.UTF8Encoding($false)
    $idx = 0
    foreach ($k in $order) {
        $idx++
        $b64.Add([Convert]::ToBase64String($utf8.GetBytes($k)))
        $esc = $k.Replace('\', '\\').Replace("`r", '\r').Replace("`n", '\n').Replace("`t", '\t')
        $disp.Add(("{0,3}`t{1}" -f $idx, $esc))
    }
    [IO.File]::WriteAllLines($keysFile, $b64, $utf8)
    [IO.File]::WriteAllLines($dispFile, $disp, $utf8)
}
Write-Output ("files changed: " + $changedFiles.Count + " | literals wrapped: " + $literalCount + " | unique keys: " + $order.Count + " | help keys: " + $helpKeys.Count)
