# Packs the improved textures, and your cover.jpg if there is one, to install them on your other PCs.
# They are made from the game's artwork, which belongs to its owners: keep them private.
#   (nothing)  writes PoPWWExtras.zip, to put beside install.cmd on the other PC
#   -Upload    stores them in the private repository that install.ps1 downloads from; needs git and gh
param([switch]$Upload)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$extrasRepo = 'betray32/pop-warrior-within-cek32-extras'
$stage = Join-Path $env:TEMP ('popwwextras-' + [Guid]::NewGuid().ToString('N'))
if (-not (Test-Path "$root\textures\local\files.txt")) { throw 'textures\local is missing: copy the textures folder of an installed launcher there.' }

function Invoke-Checked([string]$what, [scriptblock]$command) {
    # git and gh write to the error stream even when all is well.
    $ErrorActionPreference = 'Continue'
    & $command
    if ($LASTEXITCODE -ne 0) { throw "Could not $what" }
}

try {
    robocopy "$root\textures\local" "$stage\textures" /E /NFL /NDL /NJH /NJS /NP | Out-Null
    if ($LASTEXITCODE -ge 8) { throw 'Could not copy the textures' }
    if (Test-Path "$root\launcher\cover.jpg") { Copy-Item "$root\launcher\cover.jpg" $stage }

    if (-not $Upload) {
        $zip = Join-Path $root 'PoPWWExtras.zip'
        Remove-Item $zip -ErrorAction SilentlyContinue
        & "$env:SystemRoot\System32\tar.exe" -a -cf $zip -C $stage (Get-ChildItem $stage -Name)
        if ($LASTEXITCODE -ne 0) { throw 'Could not pack the files' }
        '{0}: {1:N0} MB' -f $zip, ((Get-Item $zip).Length / 1MB)
        return
    }

    $visibility = & { $ErrorActionPreference = 'Continue'; gh repo view $extrasRepo --json visibility --jq .visibility 2>$null }
    if (-not $visibility) {
        Invoke-Checked 'create the private repository' { gh repo create $extrasRepo --private --description 'Personal files for pop-warrior-within-cek32-mods' }
        $visibility = gh repo view $extrasRepo --json visibility --jq .visibility
    }
    if ($visibility -ne 'PRIVATE') { throw "$extrasRepo is not private; nothing was uploaded." }
    # The files go exactly as they are, and always as a single commit, so that a download stays small.
    Set-Content "$stage\.gitattributes" '* -text' -Encoding Ascii
    Set-Content "$stage\README.md" 'Personal files for pop-warrior-within-cek32-mods, made from my own copy of the game. Keep this repository private.' -Encoding Ascii
    Invoke-Checked 'prepare the files' { git -C $stage init --quiet --initial-branch main }
    Invoke-Checked 'prepare the files' { git -C $stage add --all }
    Invoke-Checked 'prepare the files' { git -C $stage commit --quiet -m 'Improved textures' }
    Invoke-Checked 'upload the files' { git -C $stage push --quiet --force "https://github.com/$extrasRepo.git" main }
    "Uploaded to $extrasRepo"
} finally {
    Remove-Item -Recurse -Force $stage -ErrorAction SilentlyContinue
}
