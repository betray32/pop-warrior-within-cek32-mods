package dev.cek32.popwwlauncher;

public record Resolution(int width, int height) {

    @Override
    public String toString() {
        return width + " × " + height;
    }
}
