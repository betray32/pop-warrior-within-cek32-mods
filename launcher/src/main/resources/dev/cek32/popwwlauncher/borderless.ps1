# Turns the game's window into a borderless one that covers the main screen, until the game closes.
# The game resizes its window when it changes level, so this keeps watching.
param([string]$Game, [int]$ProcessId = 0)
$ErrorActionPreference = 'Stop'

Add-Type -Namespace Cek32 -Name Window -MemberDefinition @'
[System.Runtime.InteropServices.StructLayout(System.Runtime.InteropServices.LayoutKind.Sequential)]
public struct Rect { public int Left, Top, Right, Bottom; }
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern int GetSystemMetrics(int index);
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern bool IsIconic(System.IntPtr window);
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern bool GetWindowRect(System.IntPtr window, out Rect rect);
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern int GetWindowLong(System.IntPtr window, int index);
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern int SetWindowLong(System.IntPtr window, int index, int value);
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern bool SetWindowPos(System.IntPtr window, System.IntPtr after, int x, int y, int width, int height, uint flags);
'@
[void][Cek32.Window]::SetProcessDPIAware()

$process = $null
$limit = (Get-Date).AddSeconds(60)
while (-not $process -and (Get-Date) -lt $limit) {
    $process = if ($ProcessId) { Get-Process -Id $ProcessId -ErrorAction SilentlyContinue }
               else { Get-Process -Name pop2 -ErrorAction SilentlyContinue | Where-Object Path -eq $Game | Select-Object -First 1 }
    if (-not $process) { Start-Sleep -Milliseconds 200 }
}

# Caption, sizing frame, system menu and buttons; then the 3D edges.
$frame = 0x00CF0000
$edges = 0x00000301
while ($process -and -not $process.HasExited) {
    $process.Refresh()
    $window = $process.MainWindowHandle
    if ($window -ne [IntPtr]::Zero -and -not [Cek32.Window]::IsIconic($window)) {
        $width = [Cek32.Window]::GetSystemMetrics(0)
        $height = [Cek32.Window]::GetSystemMetrics(1)
        $style = [Cek32.Window]::GetWindowLong($window, -16)
        $extended = [Cek32.Window]::GetWindowLong($window, -20)
        $rect = New-Object Cek32.Window+Rect
        [void][Cek32.Window]::GetWindowRect($window, [ref]$rect)
        $placed = $rect.Left -eq 0 -and $rect.Top -eq 0 -and $rect.Right -eq $width -and $rect.Bottom -eq $height
        if (($style -band $frame) -or ($extended -band $edges) -or -not $placed) {
            [void][Cek32.Window]::SetWindowLong($window, -16, $style -band (-bnot $frame))
            [void][Cek32.Window]::SetWindowLong($window, -20, $extended -band (-bnot $edges))
            # Keep the order and focus; apply the new frame.
            [void][Cek32.Window]::SetWindowPos($window, [IntPtr]::Zero, 0, 0, $width, $height, 0x0034)
        }
    }
    Start-Sleep -Milliseconds 400
}
