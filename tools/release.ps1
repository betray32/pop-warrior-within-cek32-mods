# Builds the launcher on this PC and publishes the package that install.cmd downloads. Needs JDK 17+, Maven and gh.
#   tools\release.ps1 v0.1.0
param([Parameter(Mandatory)][ValidatePattern('^v\d+\.\d+\.\d+$')][string]$Version)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$repo = 'betray32/pop-warrior-within-cek32-mods'
$zip = Join-Path $root 'PoPWWLauncher.zip'
$stage = Join-Path $env:TEMP ('popwwrelease-' + [Guid]::NewGuid().ToString('N'))

# The tag goes on what GitHub has, so it must be what is built here.
if (git -C $root status --porcelain) { throw 'Commit your changes first.' }
$commit = git -C $root rev-parse HEAD
if ((git -C $root ls-remote origin refs/heads/main) -notmatch "^$commit") { throw 'Push main first.' }

& "$root\launcher\build.ps1"
try {
    # The game's artwork stays here: textures and cover are never published.
    robocopy "$root\launcher\dist\PoPWWLauncher" "$stage\PoPWWLauncher" /E /XD textures /XF cover.jpg cover.png *.tex /NFL /NDL /NJH /NJS /NP | Out-Null
    if ($LASTEXITCODE -ge 8) { throw 'Could not copy the launcher' }
    if (Get-ChildItem $stage -Recurse -Include *.tex, cover.*, files.txt) { throw 'The package has game artwork; nothing was published.' }
    Remove-Item $zip -ErrorAction SilentlyContinue
    & "$env:SystemRoot\System32\tar.exe" -a -cf $zip -C $stage PoPWWLauncher
    if ($LASTEXITCODE -ne 0) { throw 'Could not pack the launcher' }
    $ErrorActionPreference = 'Continue'
    gh release create $Version $zip --repo $repo --target $commit --title "Warrior Within Launcher $Version" --notes 'Download the repository and double-click `install.cmd`; it installs this package. The improved textures are not included: see the README.'
    if ($LASTEXITCODE -ne 0) { throw 'Could not publish the release' }
} finally {
    # Beside install.cmd it would be used instead of a newer release.
    Remove-Item $zip -ErrorAction SilentlyContinue
    Remove-Item -Recurse -Force $stage -ErrorAction SilentlyContinue
}
