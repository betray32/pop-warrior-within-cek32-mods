package dev.cek32.popwwlauncher;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Set;

/**
 * Shows the pad's buttons in the game's messages. Three parts work together:
 *
 * <ul>
 * <li>The font in prince.bf is one color picture with 8 empty squares. The buttons are drawn there, by our
 *     own code, and eight signs that no text uses now point to them. The signs that had these squares mark
 *     "button for attack" and so on in the texts, so they cannot be used.
 * <li>popww.dll writes the names of the buttons. In the installed copy those 8 names become the signs above.
 * <li>POP2.EXE names the buttons of the device used last, so touching the mouse brings the keyboard back. The
 *     messages now always name the pad when the game found one. The controls themselves do not change.
 * </ul>
 */
final class ButtonIcons {

    /** The archive files with the font; all six have the same copy. */
    private static final Set<Integer> FILES =
            Set.of(0xff0b5cba, 0xff0e01f5, 0xff0e027e, 0xff000cb9, 0xff0624a8, 0xff0c03fd);
    private static final HexFormat HEX = HexFormat.of();

    /** From left to right in the picture. */
    static final String[] BUTTONS = {"A", "B", "X", "Y", "LB", "RB", "LT", "RT"};
    private static final String[] PLAYSTATION = {"", "", "", "", "L1", "R1", "L2", "R2"};
    static final int[] SIGNS = {128, 136, 152, 162, 163, 165, 215, 176};
    /** Change when the drawings or signs change, so that installed ones are replaced. */
    private static final int VERSION = 2;
    private static final int LEFT = 90;
    private static final int WIDTH = 50;
    private static final int HEIGHT = 48;

    /** Start of the picture's entry: length, mark, key twice, kind; then 1024 x 256 and the font's key. */
    private static final byte[] PICTURE =
            HEX.parseHex("3800100099c0ffee7485002f7485002fffffffff43000a1000040001");
    private static final byte[] FONT = "FONTDESC\1\0\0\0".getBytes(StandardCharsets.ISO_8859_1);
    private static final int PICTURE_WIDTH = 1024;
    private static final int PICTURE_HEIGHT = 256;

    private final Path gameDir;

    ButtonIcons(Path gameDir) {
        this.gameDir = gameDir;
    }

    /**
     * @param brand whose buttons to show; null puts the original files back
     * @return whether the buttons are in place, so that popww.dll may use their signs
     */
    boolean show(PadBrand brand) throws IOException {
        GameArchive archive = new GameArchive(gameDir.resolve("prince.bf"));
        int version = brand == null ? 0 : 10 * VERSION + brand.ordinal();
        boolean ready = brand != null;
        if (archive.version() != version) {
            archive.undo();
            ready = ready && archive.replace(version, FILES, data -> draw(data, brand));
        } else if (version == 0) {
            ready = false;
        }
        preferPad(ready);
        return ready;
    }

    // ---- The font

    private static byte[] draw(byte[] data, PadBrand brand) {
        int font = Bytes.find(data, FONT);
        int start = Bytes.find(data, PICTURE);
        if (font < 0 || start < 0) {
            return null;
        }
        ByteBuffer file = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int pixels = start + 8 + file.getInt(start) - 4 * PICTURE_WIDTH * PICTURE_HEIGHT;
        BufferedImage buttons = picture(brand);
        // The picture is stored from the bottom up, in blue, green, red, alpha.
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < buttons.getWidth(); x++) {
                int at = pixels + 4 * ((HEIGHT - 1 - y) * PICTURE_WIDTH + LEFT + x);
                if ((file.getInt(at) >>> 24) > 8) {
                    return null; // not empty
                }
                file.putInt(at, buttons.getRGB(x, y));
            }
        }
        // Squares of one size: the sign, then left, bottom, right and top as parts of the picture.
        int found = 0;
        for (int at = font + FONT.length; file.getInt(at) != -1; at += 20) {
            for (int i = 0; i < SIGNS.length; i++) {
                if (file.getInt(at) == SIGNS[i]) {
                    float left = LEFT + WIDTH * i;
                    file.putFloat(at + 4, left / PICTURE_WIDTH);
                    file.putFloat(at + 8, (HEIGHT - 50f) / PICTURE_HEIGHT);
                    file.putFloat(at + 12, (left + WIDTH) / PICTURE_WIDTH);
                    file.putFloat(at + 16, (float) HEIGHT / PICTURE_HEIGHT);
                    found++;
                }
            }
        }
        return found == SIGNS.length ? data : null;
    }

    /** The eight buttons in a row, our own drawing. */
    static BufferedImage picture(PadBrand brand) {
        boolean sony = brand == PadBrand.PLAYSTATION;
        BufferedImage image =
                new BufferedImage(WIDTH * BUTTONS.length, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Color[] colors = {new Color(58, 150, 58), new Color(200, 48, 44), new Color(38, 104, 200),
                new Color(222, 160, 20)};
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        for (int i = 0; i < BUTTONS.length; i++) {
            boolean face = i < 4;
            Shape shape = face ? new Ellipse2D.Double(5, 2.5, 40, 40)
                    : i < 6 ? new RoundRectangle2D.Double(2.5, 8, 45, 29, 14, 14) : trigger();
            g.setTransform(AffineTransform.getTranslateInstance(WIDTH * i, 0));
            g.setColor(face && !sony ? colors[i] : new Color(52, 55, 62));
            g.fill(shape);
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(Color.WHITE);
            g.draw(shape);
            if (face && sony) {
                g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(SYMBOL_COLORS[i]);
                g.draw(symbol(i));
                continue;
            }
            Shape letters = new TextLayout((sony ? PLAYSTATION : BUTTONS)[i], new Font("Segoe UI", Font.BOLD, face ? 29 : 23),
                    g.getFontRenderContext()).getOutline(null);
            Rectangle2D size = letters.getBounds2D();
            g.translate(WIDTH / 2.0 - size.getCenterX(), (i < 6 ? 22.5 : 24) - size.getCenterY());
            g.fill(letters);
        }
        g.dispose();
        // Smoothing mixes in the color of clear pixels; white matches the outline.
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) >>> 24 == 0) {
                    image.setRGB(x, y, 0x00ffffff);
                }
            }
        }
        return image;
    }

    private static final Color[] SYMBOL_COLORS = {new Color(140, 180, 255), new Color(255, 120, 120),
            new Color(245, 150, 215), new Color(90, 225, 180)};

    /** The PlayStation button in the place of A, B, X or Y: cross, circle, square, triangle. */
    private static Shape symbol(int place) {
        if (place == 1) {
            return new Ellipse2D.Double(15.5, 13, 19, 19);
        }
        if (place == 2) {
            return new Rectangle2D.Double(16.5, 14, 17, 17);
        }
        Path2D lines = new Path2D.Double();
        if (place == 0) {
            lines.moveTo(17, 14.5);
            lines.lineTo(33, 30.5);
            lines.moveTo(33, 14.5);
            lines.lineTo(17, 30.5);
        } else {
            lines.moveTo(25, 11.5);
            lines.lineTo(35, 28.5);
            lines.lineTo(15, 28.5);
            lines.closePath();
        }
        return lines;
    }

    /** Round at the top like a trigger. */
    private static Shape trigger() {
        Area shape = new Area(new RoundRectangle2D.Double(3.5, 2.5, 43, 60, 32, 32));
        shape.intersect(new Area(new Rectangle2D.Double(0, 0, WIDTH, 30)));
        shape.add(new Area(new RoundRectangle2D.Double(3.5, 20, 43, 21, 12, 12)));
        return shape;
    }

    // ---- The names in popww.dll

    /** "[", name, "]" becomes only the name. */
    private static final byte[] TEXT = HEX.parseHex("015bc0015d006aff6826468b00");
    private static final byte[] PLAIN = HEX.parseHex("c000c0015d006aff6826468b00");
    /** Lengths of the first ten names: A, B, X, Y, LB, RB, Back, Start, LS, RS. */
    private static final int[] LENGTHS = {1, 1, 1, 1, 2, 2, 4, 5, 2, 2};
    /** Where the names of {@link #BUTTONS} are in the table. */
    private static final int[] PLACES = {0, 1, 2, 3, 4, 5, 37, 36};

    /** The library with our signs, or the same bytes when this is not the version we know. */
    static byte[] nameSigns(byte[] library) {
        try {
            byte[] result = library.clone();
            ByteBuffer file = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
            int text = Bytes.find(library, TEXT);
            int nt = file.getInt(0x3c);
            int base = file.getInt(nt + 24 + 28);
            int section = nt + 24 + file.getShort(nt + 20);
            for (int i = file.getShort(nt + 6); i > 0 && text >= 0; i--, section += 40) {
                int used = file.getInt(section + 8);
                int stored = file.getInt(section + 16);
                int start = file.getInt(section + 20);
                if (text < start || text >= start + stored) {
                    continue;
                }
                int table = nameTable(file, start, start + used);
                // The end of the section is empty and loaded with it.
                if (table < 0 || stored - used < SIGNS.length) {
                    return library;
                }
                for (int k = 0; k < SIGNS.length; k++) {
                    result[start + used + k] = (byte) SIGNS[k];
                    file.putInt(table + 8 * PLACES[k], base + file.getInt(section + 12) + used + k);
                    file.putInt(table + 8 * PLACES[k] + 4, 1);
                }
                System.arraycopy(PLAIN, 0, result, text, PLAIN.length);
                return result;
            }
        } catch (IndexOutOfBoundsException e) {
            // Not a library we understand.
        }
        return library;
    }

    private static int nameTable(ByteBuffer file, int from, int to) {
        next:
        for (int at = from; at + 8 * 52 <= to; at += 4) {
            for (int i = 0; i < LENGTHS.length; i++) {
                if (file.getInt(at + 8 * i + 4) != LENGTHS[i]) {
                    continue next;
                }
            }
            return at;
        }
        return -1;
    }

    // ---- The device in POP2.EXE

    /** Unused bytes between two functions, and what goes there. */
    private static final int SPARE = 0x4846d0;
    /** al = the game found a pad ? 2 : the device used last. */
    private static final byte[] DEVICE = HEX.parseHex("b00266833d98f09300ff7505a078f09300c3");
    /** The two functions behind the messages each read the device used last twice. */
    private static final int[] READS = {0x1a8a3, 0x1a9d3};
    private static final int[] COMPARES = {0x1a8f0, 0x1aa20};
    private static final byte[] READ = HEX.parseHex("a078f09300");
    private static final byte[] COMPARE = HEX.parseHex("803d78f0930002");

    private void preferPad(boolean enabled) throws IOException {
        Path executable = gameDir.resolve("POP2.EXE");
        if (!Files.isRegularFile(executable)) {
            return;
        }
        byte[] bytes = Files.readAllBytes(executable);
        byte[] original = bytes.clone();
        byte[] spare = new byte[DEVICE.length];
        Arrays.fill(spare, (byte) 0xcc);
        boolean known = swap(bytes, SPARE, enabled ? spare : DEVICE, enabled ? DEVICE : spare);
        for (int at : READS) {
            byte[] call = call(at);
            known &= swap(bytes, at, enabled ? READ : call, enabled ? call : READ);
        }
        for (int at : COMPARES) {
            byte[] call = Arrays.copyOf(call(at), COMPARE.length);
            call[5] = 0x3c; // cmp al, 2
            call[6] = 2;
            known &= swap(bytes, at, enabled ? COMPARE : call, enabled ? call : COMPARE);
        }
        if (known && !Arrays.equals(original, bytes)) {
            Path temporary = executable.resolveSibling("POP2.EXE.new");
            Files.write(temporary, bytes);
            Files.move(temporary, executable, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Positions in this file equal positions in memory, so a call needs only their difference. */
    private static byte[] call(int from) {
        return ByteBuffer.allocate(5).order(ByteOrder.LITTLE_ENDIAN)
                .put((byte) 0xe8).putInt(SPARE - from - 5).array();
    }

    private static boolean swap(byte[] bytes, int at, byte[] from, byte[] to) {
        if (at + from.length > bytes.length || !Arrays.equals(bytes, at, at + from.length, from, 0, from.length)) {
            return false;
        }
        System.arraycopy(to, 0, bytes, at, to.length);
        return true;
    }
}
