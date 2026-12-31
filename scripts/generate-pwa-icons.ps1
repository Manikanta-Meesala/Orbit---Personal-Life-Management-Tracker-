$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$iconsDir = Join-Path (Split-Path -Parent $PSScriptRoot) 'frontend\public\icons'
New-Item -ItemType Directory -Force -Path $iconsDir | Out-Null

function Save-OrbitPng([int]$size, [string]$filename, [bool]$maskable) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear([System.Drawing.Color]::Transparent)

    $bgBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 14, 165, 233))
    if ($maskable) {
        $g.FillRectangle($bgBrush, 0, 0, $size, $size)
    } else {
        $r = [int]($size * 0.22)
        $path = New-Object System.Drawing.Drawing2D.GraphicsPath
        $path.AddArc(0, 0, $r * 2, $r * 2, 180, 90)
        $path.AddArc($size - $r * 2, 0, $r * 2, $r * 2, 270, 90)
        $path.AddArc($size - $r * 2, $size - $r * 2, $r * 2, $r * 2, 0, 90)
        $path.AddArc(0, $size - $r * 2, $r * 2, $r * 2, 90, 90)
        $path.CloseFigure()
        $g.FillPath($bgBrush, $path)
    }

    $scale = if ($maskable) { 0.72 } else { 1.0 }
    $cx = $size / 2.0
    $cy = $size / 2.0

    # Center white planet
    $planetR = $size * 0.11 * $scale
    $whiteBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
    $g.FillEllipse($whiteBrush, [float]($cx - $planetR), [float]($cy - $planetR), [float]($planetR * 2), [float]($planetR * 2))

    # Tilted white orbit ring
    $state = $g.Save()
    $g.TranslateTransform([float]$cx, [float]$cy)
    $g.RotateTransform(-28)
    $penWidth = [float]([Math]::Max(2, $size * 0.055 * $scale))
    $ringPen = New-Object System.Drawing.Pen([System.Drawing.Color]::White, $penWidth)
    $rx = [float]($size * 0.34 * $scale)
    $ry = [float]($size * 0.155 * $scale)
    $g.DrawEllipse($ringPen, -$rx, -$ry, $rx * 2, $ry * 2)
    $g.Restore($state)

    # Green orbiting dot
    $dotR = [float]($size * 0.055 * $scale)
    $dotX = [float]($cx + $size * 0.26 * $scale - $dotR)
    $dotY = [float]($cy - $size * 0.14 * $scale - $dotR)
    $greenBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 34, 197, 94))
    $g.FillEllipse($greenBrush, $dotX, $dotY, $dotR * 2, $dotR * 2)

    $outPath = Join-Path $iconsDir $filename
    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $bmp.Dispose()
    Write-Host "Created $outPath"
}

Save-OrbitPng 192 'icon-192.png' $false
Save-OrbitPng 512 'icon-512.png' $false
Save-OrbitPng 512 'icon-512-maskable.png' $true
Save-OrbitPng 180 'apple-touch-icon.png' $false
