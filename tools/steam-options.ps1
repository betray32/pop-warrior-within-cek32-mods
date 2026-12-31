# Reads and writes the launch options Steam keeps for Warrior Within. Used by install.ps1.
$SteamAppId = '13500'

function Get-SteamPath {
    $path = (Get-ItemProperty 'HKCU:\Software\Valve\Steam' -ErrorAction SilentlyContinue).SteamPath
    if ($path -and (Test-Path $path)) { $path.Replace('/', '\') }
}

# The settings of the account used last that has the game, or of the one used last when Steam has noted nothing
# about the game yet, as on a PC where it was never played.
function Get-SteamConfig($steam) {
    $files = @(Get-ChildItem "$steam\userdata\*\config\localconfig.vdf" -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending)
    foreach ($place in 'Open', 'Apps') {
        foreach ($file in $files) {
            if ((Find-SteamGame ([IO.File]::ReadAllText($file.FullName).Split("`n")))[$place] -ge 0) { return $file.FullName }
        }
    }
}

# Line numbers of the opening braces of the list of games and of this game, and of its launch options, or -1.
function Find-SteamGame([string[]]$lines) {
    $path = New-Object Collections.Generic.List[string]
    $name = ''
    $found = @{ Apps = -1; Open = -1; Options = -1; Value = '' }
    for ($i = 0; $i -lt $lines.Length; $i++) {
        $line = $lines[$i].Trim()
        if ($line -eq '{') {
            $path.Add($name)
            if ($name -eq 'apps' -and ($path -join '/') -match '/Software/Valve/Steam/apps$') { $found.Apps = $i }
            if ($name -eq $SteamAppId -and ($path -join '/') -match "/Software/Valve/Steam/apps/$SteamAppId$") { $found.Open = $i }
        } elseif ($line -eq '}') {
            if ($path.Count) { $path.RemoveAt($path.Count - 1) }
        } elseif ($line -match '^"((?:[^"\\]|\\.)*)"(?:\s+"((?:[^"\\]|\\.)*)")?$') {
            $name = $Matches[1]
            $value = "$($Matches[2])"
            if ($name -eq 'LaunchOptions' -and ($path -join '/') -match "/Software/Valve/Steam/apps/$SteamAppId$") {
                $found.Options = $i
                $found.Value = $value.Replace('\"', '"').Replace('\\', '\')
            }
        }
    }
    $found
}

function Get-SteamOptions($config) {
    (Find-SteamGame ([IO.File]::ReadAllText($config).Split("`n"))).Value
}

# Steam must be closed: it writes this file again when it exits. A copy is kept beside it.
function Set-SteamOptions($config, $options) {
    $lines = [Collections.Generic.List[string]]([IO.File]::ReadAllText($config).Split("`n"))
    $game = Find-SteamGame $lines
    if ($game.Apps -lt 0) { throw 'Steam has no list of games yet; open the game once from Steam.' }
    $end = if ($lines[$game.Apps].EndsWith("`r")) { "`r" } else { '' }
    if ($game.Open -lt 0) {
        $indent = $lines[$game.Apps] -replace '\{\s*$', "`t"
        $lines.InsertRange($game.Apps + 1, [string[]]@("$indent`"$SteamAppId`"$end", "$indent{$end", "$indent}$end"))
        $game = Find-SteamGame $lines
    }
    $indent = $lines[$game.Open] -replace '\{\s*$', "`t"
    $line = $indent + "`"LaunchOptions`"`t`t`"" + $options.Replace('\', '\\').Replace('"', '\"') + '"' + $end
    if ($game.Options -ge 0) { $lines[$game.Options] = $line } else { $lines.Insert($game.Open + 1, $line) }
    Copy-Item $config "$config.popww-backup" -Force
    [IO.File]::WriteAllText("$config.popww-new", ($lines -join "`n"), (New-Object Text.UTF8Encoding $false))
    Move-Item "$config.popww-new" $config -Force
}
