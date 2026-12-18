Add-Type -AssemblyName System.Drawing

$root = Join-Path $PSScriptRoot '..\app\src\main\res'
$sizes = @{ 'mdpi' = 48; 'hdpi' = 72; 'xhdpi' = 96; 'xxhdpi' = 144; 'xxxhdpi' = 192 }

function New-RoundRectPath([float]$x, [float]$y, [float]$w, [float]$h, [float]$r) {
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2
    $p.AddArc($x, $y, $d, $d, 180, 90)
    $p.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $p.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $p.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $p.CloseFigure()
    return $p
}

foreach ($k in $sizes.Keys) {
    $s = $sizes[$k]
    $dir = Join-Path $root ("mipmap-" + $k)
    New-Item -ItemType Directory -Force $dir | Out-Null
    $bmp = New-Object System.Drawing.Bitmap($s, $s, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear([System.Drawing.Color]::Transparent)

    # پس‌زمینه گرادیانی
    $bgPath = New-RoundRectPath 0 0 $s $s ($s * 0.22)
    $rect = New-Object System.Drawing.RectangleF(0, 0, $s, $s)
    $c1 = [System.Drawing.Color]::FromArgb(255, 76, 111, 255)
    $c2 = [System.Drawing.Color]::FromArgb(255, 122, 92, 255)
    $brush = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect, $c1, $c2, 45.0)
    $g.FillPath($brush, $bgPath)

    # کارت پشت کیف
    $white = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
    $cardPath = New-RoundRectPath ($s * 0.30) ($s * 0.21) ($s * 0.36) ($s * 0.20) ($s * 0.045)
    $soft = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(150, 255, 255, 255))
    $g.FillPath($soft, $cardPath)

    # بدنه کیف پول
    $walletPath = New-RoundRectPath ($s * 0.18) ($s * 0.31) ($s * 0.64) ($s * 0.42) ($s * 0.09)
    $g.FillPath($white, $walletPath)

    # جیب کیف
    $pocketPath = New-RoundRectPath ($s * 0.56) ($s * 0.44) ($s * 0.26) ($s * 0.16) ($s * 0.065)
    $primary = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 76, 111, 255))
    $g.FillPath($primary, $pocketPath)

    # سکه
    $gold = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 255, 209, 102))
    $g.FillEllipse($gold, $s * 0.655, $s * 0.49, $s * 0.07, $s * 0.07)

    $g.Dispose()
    $out = Join-Path $dir 'ic_launcher.png'
    $bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}
Write-Output "launcher icons created"
