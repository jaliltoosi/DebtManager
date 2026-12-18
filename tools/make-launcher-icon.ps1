Add-Type -AssemblyName System.Drawing

# آیکون برنامه: ابتدا در ابعاد 1024x1024 رسم و سپس با فیلتر باکیفیت به اندازه‌های لازم کوچک می‌شود.
$root = Join-Path $PSScriptRoot '..\app\src\main\res'
$designDir = Join-Path $PSScriptRoot '..\design'
New-Item -ItemType Directory -Force $designDir | Out-Null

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

function C([int]$a, [int]$r, [int]$g, [int]$b) { return [System.Drawing.Color]::FromArgb($a, $r, $g, $b) }

$S = 1024
$bmp = New-Object System.Drawing.Bitmap($S, $S, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
$g.Clear([System.Drawing.Color]::Transparent)

# ---------- پس‌زمینه گرادیانی ----------
$bgPath = New-RoundRectPath 0 0 $S $S 224
$full = New-Object System.Drawing.RectangleF(0, 0, $S, $S)
$bgBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush($full, (C 255 76 111 255), (C 255 132 94 255), 52.0)
$g.FillPath($bgBrush, $bgPath)

# هاله روشن گوشه بالا-چپ
$glowPath = New-Object System.Drawing.Drawing2D.GraphicsPath
$glowPath.AddEllipse(-360, -420, 1050, 1050)
$glowBrush = New-Object System.Drawing.Drawing2D.PathGradientBrush($glowPath)
$glowBrush.CenterColor = C 70 255 255 255
$glowBrush.SurroundColors = @((C 0 255 255 255))
$g.FillPath($glowBrush, $glowPath)

# دایره‌های تزئینی
$g.SetClip($bgPath)
$deco = New-Object System.Drawing.SolidBrush((C 22 255 255 255))
$g.FillEllipse($deco, 700, -130, 420, 420)
$g.FillEllipse($deco, -150, 760, 360, 360)
$deco2 = New-Object System.Drawing.SolidBrush((C 16 255 255 255))
$g.FillEllipse($deco2, 820, 90, 140, 140)
$g.ResetClip()

# ---------- کارت پشت کیف (چرخیده) ----------
$g.TranslateTransform(390, 270)
$g.RotateTransform(-14)
$cardPath = New-RoundRectPath (-150) (-60) 470 190 48
$g.FillPath((New-Object System.Drawing.SolidBrush((C 120 255 255 255))), $cardPath)
$g.FillPath((New-Object System.Drawing.SolidBrush((C 80 255 255 255))), (New-RoundRectPath (-150) (-60) 470 70 40))
$g.ResetTransform()

# ---------- سایه کیف ----------
for ($i = 0; $i -lt 14; $i++) {
    $a = [int](5 + $i * 1.2)
    $pad = 6 + (14 - $i) * 5
    $sp = New-RoundRectPath (150 - $pad) (560 - $pad * 0.25) (724 + $pad * 2) (250 + $pad) (130)
    $g.FillPath((New-Object System.Drawing.SolidBrush((C $a 20 20 80))), $sp)
}

# ---------- سکه طلایی که از کیف بیرون زده ----------
$coinX = 660; $coinY = 318; $coinR = 88
$coinBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush((New-Object System.Drawing.RectangleF(($coinX - $coinR), ($coinY - $coinR), ($coinR * 2), ($coinR * 2))), (C 255 255 228 130), (C 255 255 170 30), 60.0)
$g.FillEllipse($coinBrush, $coinX - $coinR, $coinY - $coinR, $coinR * 2, $coinR * 2)
$g.FillEllipse((New-Object System.Drawing.SolidBrush((C 255 240 180 70))), $coinX - $coinR + 16, $coinY - $coinR + 16, ($coinR - 16) * 2, ($coinR - 16) * 2)
$g.FillEllipse($coinBrush, $coinX - $coinR + 26, $coinY - $coinR + 26, ($coinR - 26) * 2, ($coinR - 26) * 2)
# علامت روی سکه
$symPen = New-Object System.Drawing.Pen((C 255 190 110 10), 16)
$symPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
$symPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
$g.DrawLine($symPen, $coinX, $coinY - 42, $coinX, $coinY + 44)
$g.DrawLine($symPen, $coinX - 34, $coinY - 14, $coinX + 34, $coinY - 14)
$g.DrawLine($symPen, $coinX - 26, $coinY + 12, $coinX + 26, $coinY + 12)

# ---------- بدنه کیف پول ----------
$wx = 150; $wy = 366; $ww = 724; $wh = 430
$shadowPath = New-RoundRectPath ($wx + 6) ($wy + 16) $ww $wh 104
$g.FillPath((New-Object System.Drawing.SolidBrush((C 40 30 30 110))), $shadowPath)
$walletPath = New-RoundRectPath $wx $wy $ww $wh 104
$walletBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush((New-Object System.Drawing.RectangleF($wx, $wy, $ww, $wh)), (C 255 255 255 255), (C 255 232 236 255), 90.0)
$g.FillPath($walletBrush, $walletPath)

# خط تزئینی بالای کیف
$linePen = New-Object System.Drawing.Pen((C 255 219 224 250), 14)
$linePen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
$linePen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
$g.DrawLine($linePen, 230, 470, 560, 470)

# ---------- جیب کیف ----------
$px = 548; $py = 520; $pw = 326; $ph = 168
$pocketShadow = New-RoundRectPath ($px + 4) ($py + 10) $pw $ph 76
$g.FillPath((New-Object System.Drawing.SolidBrush((C 46 50 50 120))), $pocketShadow)
$pocketPath = New-RoundRectPath $px $py $pw $ph 76
$pocketBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush((New-Object System.Drawing.RectangleF($px, $py, $pw, $ph)), (C 255 86 120 255), (C 255 122 92 255), 30.0)
$g.FillPath($pocketBrush, $pocketPath)
# دکمه کیف
$btnR = 34
$g.FillEllipse((New-Object System.Drawing.SolidBrush((C 255 76 111 255))), ($px + $pw * 0.42 - $btnR), ($py + $ph / 2 - $btnR), $btnR * 2, $btnR * 2)
$g.FillEllipse((New-Object System.Drawing.SolidBrush((C 255 255 222 120))), ($px + $pw * 0.42 - 20), ($py + $ph / 2 - 20), 40, 40)

# ---------- درخشش‌ها ----------
function Draw-Sparkle([float]$cx, [float]$cy, [float]$r, [System.Drawing.Brush]$b) {
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $p.AddPolygon(@(
        (New-Object System.Drawing.PointF($cx, ($cy - $r))),
        (New-Object System.Drawing.PointF(($cx + $r * 0.26), ($cy - $r * 0.26))),
        (New-Object System.Drawing.PointF(($cx + $r), $cy)),
        (New-Object System.Drawing.PointF(($cx + $r * 0.26), ($cy + $r * 0.26))),
        (New-Object System.Drawing.PointF($cx, ($cy + $r))),
        (New-Object System.Drawing.PointF(($cx - $r * 0.26), ($cy + $r * 0.26))),
        (New-Object System.Drawing.PointF(($cx - $r), $cy)),
        (New-Object System.Drawing.PointF(($cx - $r * 0.26), ($cy - $r * 0.26)))
    ))
    $g.FillPath($b, $p)
}
$sparkWhite = New-Object System.Drawing.SolidBrush((C 235 255 255 255))
Draw-Sparkle 248 236 46 $sparkWhite
Draw-Sparkle 840 236 26 (New-Object System.Drawing.SolidBrush((C 190 255 255 255)))
Draw-Sparkle 196 700 20 (New-Object System.Drawing.SolidBrush((C 150 255 255 255)))

$g.Dispose()

# ذخیره نسخه اصلی
$bmp.Save((Join-Path $designDir 'ic_launcher_1024.png'), [System.Drawing.Imaging.ImageFormat]::Png)

# ---------- تولید اندازه‌های mipmap ----------
$sizes = @{ 'mdpi' = 48; 'hdpi' = 72; 'xhdpi' = 96; 'xxhdpi' = 144; 'xxxhdpi' = 192 }
foreach ($k in $sizes.Keys) {
    $s = $sizes[$k]
    $dir = Join-Path $root ("mipmap-" + $k)
    New-Item -ItemType Directory -Force $dir | Out-Null
    $outBmp = New-Object System.Drawing.Bitmap($s, $s, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $og = [System.Drawing.Graphics]::FromImage($outBmp)
    $og.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $og.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $og.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $ia = New-Object System.Drawing.Imaging.ImageAttributes
    $ia.SetWrapMode([System.Drawing.Drawing2D.WrapMode]::TileFlipXY)
    $og.DrawImage($bmp, (New-Object System.Drawing.Rectangle(0, 0, $s, $s)), 0, 0, $bmp.Width, $bmp.Height, [System.Drawing.GraphicsUnit]::Pixel, $ia)
    $og.Dispose()
    $outBmp.Save((Join-Path $dir 'ic_launcher.png'), [System.Drawing.Imaging.ImageFormat]::Png)
    $outBmp.Dispose()
}
$bmp.Dispose()
Write-Output "launcher icons created (1024 master + 5 densities)"
