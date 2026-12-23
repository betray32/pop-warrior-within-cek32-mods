package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Whose buttons to show. */
enum PadBrand {
    XBOX, PLAYSTATION;

    /** DualShock 4 and DualSense, over USB or Bluetooth. */
    private static final Pattern SONY = Pattern.compile("vid(_|&0002)054c.pid(_|&)(05c4|09cc|0ce6|0df2)");
    /** Xbox pads have the "IG" mark, unlike Microsoft's keyboards. 028E is also how Steam shows other pads. */
    private static final Pattern MICROSOFT = Pattern.compile("vid_045e&pid_(?!028e)[0-9a-f]{4}&ig_");

    /** PlayStation when only such a pad is connected; Xbox in any other case. */
    static PadBrand connected(CommandRunner runner) {
        try {
            CommandRunner.Result devices =
                    runner.run(List.of("pnputil", "/enum-devices", "/connected", "/class", "HIDClass"));
            return of(devices.output());
        } catch (IOException e) {
            return XBOX;
        }
    }

    static PadBrand of(String devices) {
        String ids = devices.toLowerCase(Locale.ROOT);
        return SONY.matcher(ids).find() && !MICROSOFT.matcher(ids).find() ? PLAYSTATION : XBOX;
    }
}
