# Needs JDK 17+ and Maven. Builds dist\PoPWWLauncher\PoPWWLauncher.exe (bundles its own Java).
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

mvn -B clean package
if ($LASTEXITCODE -ne 0) { throw 'Build failed' }

Remove-Item -Recurse -Force dist, target\app -ErrorAction SilentlyContinue
New-Item -ItemType Directory target\app | Out-Null
Copy-Item target\popwwlauncher-0.1.0.jar target\app\

jpackage --type app-image --name PoPWWLauncher --input target\app `
    --main-jar popwwlauncher-0.1.0.jar --icon icon.ico --dest dist
if ($LASTEXITCODE -ne 0) { throw 'jpackage failed' }

# revenant-popww by Dennis Waldherr (MIT) with DSOAL and OpenAL Soft (LGPL), shipped unmodified with their licenses.
Copy-Item -Recurse ..\third_party\revenant-popww dist\PoPWWLauncher\revenant-popww
