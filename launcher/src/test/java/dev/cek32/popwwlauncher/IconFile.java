package dev.cek32.popwwlauncher;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Writes the icon drawn by AppIcon as a Windows .ico file. Not a test. Argument: output.ico. */
public final class IconFile {

    public static void main(String[] args) throws IOException {
        List<byte[]> images = new ArrayList<>();
        for (int size : AppIcon.SIZES) {
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(AppIcon.draw(size), "png", png);
            images.add(png.toByteArray());
        }
        int offset = 6 + 16 * images.size();
        ByteBuffer ico = ByteBuffer.allocate(offset + images.stream().mapToInt(i -> i.length).sum())
                .order(ByteOrder.LITTLE_ENDIAN);
        ico.putShort((short) 0).putShort((short) 1).putShort((short) images.size());
        for (int i = 0; i < images.size(); i++) {
            byte size = (byte) AppIcon.SIZES[i]; // 256 is stored as 0
            ico.put(size).put(size).put((byte) 0).put((byte) 0).putShort((short) 1).putShort((short) 32)
                    .putInt(images.get(i).length).putInt(offset);
            offset += images.get(i).length;
        }
        images.forEach(ico::put);
        Files.write(Path.of(args[0]), ico.array());
    }
}
