# Turns the game's window into a borderless one that covers the main screen, until the game closes.
# The game resizes its window when it changes level, so this keeps watching.
# It also gets rid of the mouse pointer: the game hides it only when the mouse moves, which it never does for
# somebody who plays with a pad.
param([string]$Game, [int]$ProcessId = 0)
$ErrorActionPreference = 'Stop'

Add-Type -Namespace Cek32 -Name Window -MemberDefinition @'
[System.Runtime.InteropServices.StructLayout(System.Runtime.InteropServices.LayoutKind.Sequential)]
public struct Rect { public int Left, Top, Right, Bottom; }
[System.Runtime.InteropServices.StructLayout(System.Runtime.InteropServices.LayoutKind.Sequential)]
public struct Pointer { public int Size, Flags; public System.IntPtr Shape; public int X, Y; }
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern bool GetCursorInfo(ref Pointer pointer);
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern bool SetCursorPos(int x, int y);
[System.Runtime.InteropServices.DllImport("user32.dll")] public static extern System.IntPtr GetForegroundWindow();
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
$pointer = New-Object Cek32.Window+Pointer
$pointer.Size = [System.Runtime.InteropServices.Marshal]::SizeOf($pointer)
$nudges = 0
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
        if ([Cek32.Window]::GetForegroundWindow() -eq $window -and [Cek32.Window]::GetCursorInfo([ref]$pointer)) {
            if (-not ($pointer.Flags -band 1)) {
                $nudges = 0
            } elseif ($nudges -lt 5) {
                # Not for ever: an overlay on top of the game may want its pointer.
                $nudges++
                [void][Cek32.Window]::SetCursorPos($pointer.X + 1, $pointer.Y)
                [void][Cek32.Window]::SetCursorPos($pointer.X, $pointer.Y)
            }
        }
    }
    Start-Sleep -Milliseconds 400
}
