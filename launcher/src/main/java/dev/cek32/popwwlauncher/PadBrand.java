package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Whose buttons to show. */
enum PadBrand {
    XBOX, PLAYSTATION;

    /** DualShock 4 and DualSense, over USB or Bluetooth. */
    private static final Pattern SONY = Pattern.compile("vid(_|&0002)054c.pid(_|&)(05c4|09cc|0ce6|0df2)");
    /** Xbox pads have the "IG" mark, unlike Microsoft's keyboards. 028E is also how Steam shows other pads. */
    private static final Pattern MICROSOFT = Pattern.compile(
            "vid(?:_|&0002)045e.pid(?:_|&)(?!028e)[0-9a-f]{4}[^\\r\\n]*?&ig_");

    /** The vendor and product DirectInput gives the game, which a profile's pad buttons are tied to. */
    record Id(int vendor, int product) {

        /** Steam Input's virtual pad, whatever pad is behind it. */
        static final Id STEAM = new Id(0x28de, 0x11ff);

        @Override
        public String toString() {
            return String.format("%04x:%04x", vendor, product);
        }
    }

    private static final Pattern XBOX_PRODUCT =
            Pattern.compile("vid(?:_|&0002)045e.pid(?:_|&)([0-9a-f]{4})[^\\r\\n]*?&ig_");

    /** The devices Windows has connected, as text; empty when they cannot be listed. */
    static String devices(CommandRunner runner) {
        try {
            return runner.run(List.of("pnputil", "/enum-devices", "/connected", "/class", "HIDClass")).output();
        } catch (IOException e) {
            return "";
        }
    }

    /** Whether Steam, which started us, hands its own virtual pad to the game. */
    static boolean steamInput(Map<String, String> environment) {
        String info = environment.getOrDefault("SteamVirtualGamepadInfo", "");
        String support = environment.getOrDefault("EnableConfiguratorSupport", "0").trim();
        return !info.isBlank() || !support.isEmpty() && !support.equals("0");
    }

    /**
     * The pad the game will see. Empty without a pad, and for a PlayStation pad without Steam Input, which
     * the game cannot use with the buttons of an Xbox pad.
     */
    static Optional<Id> seenByGame(String devices, boolean steamInput) {
        String ids = devices.toLowerCase(Locale.ROOT);
        Matcher xbox = XBOX_PRODUCT.matcher(ids);
        Id found = null;
        while (xbox.find()) {
            Id id = new Id(0x045e, Integer.parseInt(xbox.group(1), 16));
            // 028E beside another Xbox pad is how Steam shows that one.
            if (found == null || found.product() == 0x028e) {
                found = id;
            }
        }
        if (steamInput && (found != null || SONY.matcher(ids).find())) {
            return Optional.of(Id.STEAM);
        }
        return Optional.ofNullable(found);
    }

    /** Whether a pad of this kind is there. Beside a PlayStation pad, 028E is Steam's copy of it. */
    boolean connected(String devices) {
        String ids = devices.toLowerCase(Locale.ROOT);
        boolean sony = SONY.matcher(ids).find();
        return this == PLAYSTATION ? sony
                : MICROSOFT.matcher(ids).find() || !sony && XBOX_PRODUCT.matcher(ids).find();
    }

    /** PlayStation when only such a pad is connected; Xbox in any other case. */
    static PadBrand of(String devices) {
        String ids = devices.toLowerCase(Locale.ROOT);
        return SONY.matcher(ids).find() && !MICROSOFT.matcher(ids).find() ? PLAYSTATION : XBOX;
    }
}
