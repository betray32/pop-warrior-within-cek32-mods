# Needs JDK 17+ and Maven. Builds dist\PoPWWLauncher\PoPWWLauncher.exe (bundles its own Java).
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

mvn -B clean package
if ($LASTEXITCODE -ne 0) { throw 'Build failed' }

Remove-Item -Recurse -Force dist, target\app -ErrorAction SilentlyContinue
New-Item -ItemType Directory target\app | Out-Null
Copy-Item target\popwwlauncher-0.1.0.jar target\app\

# Without Direct3D in our window, Steam gives its overlay to the game and not to the launcher.
jpackage --type app-image --name PoPWWLauncher --input target\app `
    --main-jar popwwlauncher-0.1.0.jar --icon icon.ico --dest dist `
    --java-options "-Dsun.java2d.d3d=false"
if ($LASTEXITCODE -ne 0) { throw 'jpackage failed' }

# revenant-popww by Dennis Waldherr (MIT) with DSOAL and OpenAL Soft (LGPL), shipped unmodified with their licenses.
Copy-Item -Recurse ..\third_party\revenant-popww dist\PoPWWLauncher\revenant-popww

# Your own artwork for the window. It is not in the repository, because we may not redistribute it.
if (Test-Path cover.jpg) { Copy-Item cover.jpg dist\PoPWWLauncher\ }

# Improved textures, made from the game's own; not in the repository either.
if (Test-Path ..\textures\local) { Copy-Item -Recurse ..\textures\local dist\PoPWWLauncher\textures }
