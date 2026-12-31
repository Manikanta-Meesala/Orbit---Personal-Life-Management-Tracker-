$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$iconPath = Join-Path $root 'orbit.ico'
$launcherPath = Join-Path $root 'start-orbit.bat'
$desktopPath = [Environment]::GetFolderPath('Desktop')
$shortcutPath = Join-Path $desktopPath 'ORBIT.lnk'

# 1. Generate a crisp 64x64 Indigo ORBIT icon (.ico wrapping a PNG frame, supported on all modern Windows)
Add-Type -AssemblyName System.Drawing
$size = 128
$bmp = New-Object System.Drawing.Bitmap($size, $size)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.Clear([System.Drawing.Color]::Transparent)

# Rounded square background (Light Blue #0EA5E9)
$bgBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 14, 165, 233))
$path = New-Object System.Drawing.Drawing2D.GraphicsPath
$r = 28
$path.AddArc(0, 0, $r * 2, $r * 2, 180, 90)
$path.AddArc($size - $r * 2, 0, $r * 2, $r * 2, 270, 90)
$path.AddArc($size - $r * 2, $size - $r * 2, $r * 2, $r * 2, 0, 90)
$path.AddArc(0, $size - $r * 2, $r * 2, $r * 2, 90, 90)
$path.CloseFigure()
$g.FillPath($bgBrush, $path)

# Center planet dot
$whiteBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
$g.FillEllipse($whiteBrush, 50, 50, 28, 28)

# Tilted white orbit ring
$state = $g.Save()
$g.TranslateTransform(64, 64)
$g.RotateTransform(-28)
$ringPen = New-Object System.Drawing.Pen([System.Drawing.Color]::White, 7)
$g.DrawEllipse($ringPen, -44, -20, 88, 40)
$g.Restore($state)

# Orbiting green dot
$dotBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 34, 197, 94))
$g.FillEllipse($dotBrush, 91, 39, 14, 14)

$pngStream = New-Object System.IO.MemoryStream
$bmp.Save($pngStream, [System.Drawing.Imaging.ImageFormat]::Png)
$pngBytes = $pngStream.ToArray()

# Write standard ICO header + PNG payload
$fs = [System.IO.File]::Create($iconPath)
$bw = New-Object System.IO.BinaryWriter($fs)
$bw.Write([UInt16]0)            # reserved
$bw.Write([UInt16]1)            # type = icon
$bw.Write([UInt16]1)            # count = 1 image
$bw.Write([Byte]128)            # width
$bw.Write([Byte]128)            # height
$bw.Write([Byte]0)              # color palette
$bw.Write([Byte]0)              # reserved
$bw.Write([UInt16]1)            # color planes
$bw.Write([UInt16]32)           # bpp
$bw.Write([UInt32]$pngBytes.Length)
$bw.Write([UInt32]22)           # image offset
$bw.Write($pngBytes)
$bw.Close()
$fs.Close()

$g.Dispose()
$bmp.Dispose()
$pngStream.Dispose()

# 2. Create Desktop shortcut ORBIT.lnk
$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut($shortcutPath)
$shortcut.TargetPath = $launcherPath
$shortcut.WorkingDirectory = $root
$shortcut.IconLocation = "$iconPath,0"
$shortcut.Description = 'Start ORBIT Personal Life Management System'
$shortcut.WindowStyle = 1
$shortcut.Save()

Write-Host "Icon created:     $iconPath"
Write-Host "Shortcut created: $shortcutPath"

