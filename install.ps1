# Installs or updates the launcher on this PC. Needs no Java or Maven: it downloads the latest release.
#   -Target     where to install; by default where it already is, or C:\Games\PoPWWLauncher
#   -Package    a PoPWWLauncher.zip to use instead of downloading it; one beside this script is used by itself
#   -Extras     a PoPWWExtras.zip with the improved textures (tools\pack-extras.ps1); same
#   -FilesOnly  no questions, no shortcut, no Steam settings, and the launcher is not opened
param([string]$Target, [string]$Package, [string]$Extras, [switch]$FilesOnly)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$repo = 'betray32/pop-warrior-within-cek32-mods'
# Private: only its owner can read it, because the textures are made from the game's own artwork.
$extrasRepo = 'https://github.com/betray32/pop-warrior-within-cek32-extras.git'
$tar = Join-Path $env:SystemRoot 'System32\tar.exe'
$shortcut = Join-Path ([Environment]::GetFolderPath('Desktop')) 'Warrior Within Launcher.lnk'

. "$PSScriptRoot\tools\steam-options.ps1"

function Find-Installed {
    if (Test-Path $shortcut) {
        $exe = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcut).TargetPath
        if ($exe -and (Test-Path $exe)) { return Split-Path $exe }
    }
    $steam = Get-SteamPath
    $config = if ($steam) { Get-SteamConfig $steam }
    if ($config -and (Get-SteamOptions $config) -match '^"(.+)\\PoPWWLauncher\.exe"') {
        $folder = $Matches[1]
        if (Test-Path "$folder\PoPWWLauncher.exe") { return $folder }
    }
}

function Expand-Zip($zip, $to) {
    New-Item -ItemType Directory -Force $to | Out-Null
    & $tar -xf $zip -C $to
    if ($LASTEXITCODE -ne 0) { throw "Could not unpack $zip" }
}

function Copy-Folder($from, $to, [switch]$Exact) {
    $mode = if ($Exact) { '/MIR' } else { '/E' }
    robocopy $from $to $mode /R:2 /W:1 /NFL /NDL /NJH /NJS /NP | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "Could not copy to $to" }
}

# The latest commit of the private repository, or nothing without access. Quiet: no sign-in window.
function Get-ExtrasVersion([switch]$SignIn) {
    $before = $env:GIT_TERMINAL_PROMPT, $env:GCM_INTERACTIVE
    # Windows PowerShell must not stop at what git says on its error stream.
    $ErrorActionPreference = 'Continue'
    try {
        if (-not $SignIn) { $env:GIT_TERMINAL_PROMPT = '0'; $env:GCM_INTERACTIVE = 'never' }
        $line = git ls-remote $extrasRepo HEAD 2>$null | Select-Object -First 1
        if ($LASTEXITCODE -eq 0 -and $line -match '^([0-9a-f]{40})') { $Matches[1] }
    } finally {
        $env:GIT_TERMINAL_PROMPT, $env:GCM_INTERACTIVE = $before
    }
}

if (-not $Target) { $Target = Find-Installed }
if (-not $Target) { $Target = 'C:\Games\PoPWWLauncher' }
$Target = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Target)
if (Get-Process PoPWWLauncher, pop2 -ErrorAction SilentlyContinue) { throw 'Close the launcher and the game first.' }
if (-not $Package -and (Test-Path "$PSScriptRoot\PoPWWLauncher.zip")) { $Package = "$PSScriptRoot\PoPWWLauncher.zip" }
if (-not $Extras -and (Test-Path "$PSScriptRoot\PoPWWExtras.zip")) { $Extras = "$PSScriptRoot\PoPWWExtras.zip" }

$work = Join-Path $env:TEMP ('popwwinstall-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory $work | Out-Null
try {
    # The launcher.
    if (-not $Package) {
        $Package = "$work\PoPWWLauncher.zip"
        Write-Host 'Downloading the launcher...'
        try {
            Invoke-WebRequest "https://github.com/$repo/releases/latest/download/PoPWWLauncher.zip" -OutFile $Package -UseBasicParsing
        } catch {
            throw "Could not download the launcher: $($_.Exception.Message)`nYou can build it instead: launcher\build.ps1"
        }
    }
    Expand-Zip $Package "$work\launcher"
    $new = "$work\launcher\PoPWWLauncher"
    if (-not (Test-Path "$new\PoPWWLauncher.exe")) { throw "$Package does not contain the launcher." }

    # The textures: a file, those kept in this folder, or the private repository.
    $from = $null
    $textures = $null
    $version = $null
    if ($Extras) {
        Expand-Zip $Extras "$work\extras"
        $from = "$work\extras"
        $textures = "$from\textures"
    } elseif (Test-Path "$PSScriptRoot\textures\local\files.txt") {
        $textures = "$PSScriptRoot\textures\local"
    } elseif (Get-Command git -ErrorAction SilentlyContinue) {
        $have = Test-Path "$Target\textures\files.txt"
        $version = Get-ExtrasVersion
        if (-not $version -and -not $have -and -not $FilesOnly) {
            Write-Host ''
            Write-Host 'The improved textures are in a private GitHub repository that only its owner can open.'
            if ((Read-Host 'Is it yours, and do you want to sign in to download them? (Y/N)') -match '^\s*[ys]') {
                $version = Get-ExtrasVersion -SignIn
                if (-not $version) { Write-Host 'That account cannot open it.' -ForegroundColor Yellow }
            }
        }
        $installed = if (Test-Path "$Target\extras.txt") { (Get-Content "$Target\extras.txt" -TotalCount 1) }
        if ($version -and -not ($have -and $installed -eq $version)) {
            Write-Host 'Downloading your textures...'
            $ErrorActionPreference = 'Continue'
            git clone --quiet --depth 1 $extrasRepo "$work\extras" 2>$null
            $cloned = $LASTEXITCODE -eq 0
            $ErrorActionPreference = 'Stop'
            if ($cloned) { $from = "$work\extras"; $textures = "$from\textures" }
            else { Write-Host 'The textures could not be downloaded; run this again to retry.' -ForegroundColor Yellow }
        }
    }

    Write-Host "Installing in $Target"
    # Exact copies of the program itself; anything of yours in the folder, such as cover.jpg, stays.
    foreach ($part in 'app', 'runtime') { Copy-Folder "$new\$part" "$Target\$part" -Exact }
    Copy-Folder $new $Target
    if ($textures -and (Test-Path "$textures\files.txt")) {
        Copy-Folder $textures "$Target\textures" -Exact
        if ($version) { Set-Content "$Target\extras.txt" $version } else { Remove-Item "$Target\extras.txt" -ErrorAction SilentlyContinue }
    }
    if ($from -and (Test-Path "$from\cover.jpg") -and -not (Test-Path "$Target\cover.*")) { Copy-Item "$from\cover.jpg" $Target }
} finally {
    Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue
}

Write-Host 'The launcher is installed.' -ForegroundColor Green
if (-not (Test-Path "$Target\textures\files.txt")) {
    Write-Host 'The improved textures are not included; everything else works without them.' -ForegroundColor Yellow
    Write-Host 'If you have a PoPWWExtras.zip, put it beside install.cmd and run it again.'
}
if ($FilesOnly) { return }

$link = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcut)
$link.TargetPath = "$Target\PoPWWLauncher.exe"
$link.WorkingDirectory = $Target
$link.Save()
Write-Host 'There is a shortcut on your desktop: Warrior Within Launcher.'

# Steam: done here if the player agrees, otherwise explained.
$options = "`"$Target\PoPWWLauncher.exe`" %command%"
$steam = Get-SteamPath
$config = if ($steam) { Get-SteamConfig $steam }
$current = if ($config) { Get-SteamOptions $config } else { '' }
if ($steam -and $current -ne $options) {
    $done = $false
    # Options of the player's own are not replaced.
    if ($config -and (-not $current -or $current -match 'PoPWWLauncher\.exe')) {
        Write-Host ''
        Write-Host 'Steam can open the launcher when you press Play. To set that up, Steam has to close for a moment.'
        if ((Read-Host 'Set it up now? (Y/N)') -match '^\s*[ys]') {
            $open = [bool](Get-Process steam -ErrorAction SilentlyContinue)
            try {
                if ($open) {
                    & "$steam\steam.exe" -shutdown
                    for ($i = 0; $i -lt 30 -and (Get-Process steam -ErrorAction SilentlyContinue); $i++) { Start-Sleep 1 }
                    if (Get-Process steam -ErrorAction SilentlyContinue) { throw 'Steam did not close.' }
                }
                Set-SteamOptions $config $options
                $done = $true
                Write-Host 'Steam is set up.' -ForegroundColor Green
            } catch {
                Write-Host "Steam could not be set up: $($_.Exception.Message)" -ForegroundColor Yellow
            }
            if ($open) { Start-Process "$steam\steam.exe" }
        }
    }
    if (-not $done) {
        Set-Clipboard $options
        Write-Host ''
        Write-Host 'To open it from Steam: right-click the game > Properties > General > Launch options,'
        Write-Host 'and paste this (already copied):'
        Write-Host "  $options"
    }
}

Write-Host ''
Write-Host 'Opening the launcher: confirm where your game is, choose your options and press PLAY.'
Start-Process "$Target\PoPWWLauncher.exe" -WorkingDirectory $Target
