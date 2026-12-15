package dev.novit.mods.proxyrouter.gui;

public final class ProxyIcon {
    static final int WIDTH = 12;
    static final int HEIGHT = 13;
    public static final int ROW_INSET = WIDTH + 4;

    private static final int OUTLINE = 0xff10162a;
    private static final int STEEL = 0xffb3ceef;
    private static final int LED = 0xffa4ff38;
    private static final int ARROW = 0xff54f98a;

    private ProxyIcon() {}

    static boolean contains(int x, int y, double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + HEIGHT;
    }

    public static void drawToast(Pixels pixels, int x, int y) {
        // Center the doubled sprite on the vanilla 20 x 20 icon.
        draw(pixels, x + 10 - WIDTH, y + 10 - HEIGHT, 2);
    }

    public static void draw(Pixels pixels, int x, int y, int scale) {
        Pixels sprite = (left, top, right, bottom, color) ->
                pixels.fill(x + left * scale, y + top * scale, x + right * scale, y + bottom * scale, color);

        // Proxy rack
        sprite.fill(3, 0, 9, 5, OUTLINE);
        for (int row = 1; row <= 3; row += 2) {
            sprite.fill(4, row, 7, row + 1, STEEL);
            sprite.fill(7, row, 8, row + 1, LED);
        }

        // Client to proxy (up-right), then proxy to world (down-right)
        sprite.fill(1, 4, 11, 9, OUTLINE);
        sprite.fill(0, 7, 1, 9, OUTLINE);
        sprite.fill(11, 5, 12, 9, OUTLINE);
        sprite.fill(2, 5, 5, 6, ARROW);
        sprite.fill(4, 6, 5, 8, ARROW);
        sprite.fill(8, 8, 11, 9, ARROW);
        sprite.fill(10, 6, 11, 8, ARROW);
        for (int step = 0; step < 3; step++) {
            sprite.fill(1 + step, 8 - step, 2 + step, 9 - step, ARROW);
            sprite.fill(7 + step, 5 + step, 8 + step, 6 + step, ARROW);
        }

        // Monitor and grass block
        sprite.fill(0, 9, 5, 13, OUTLINE);
        sprite.fill(1, 10, 4, 12, 0xff00cced);
        sprite.fill(1, 10, 2, 11, 0xffc5ffff);
        sprite.fill(2, 12, 3, 13, STEEL);
        sprite.fill(7, 9, 12, 13, OUTLINE);
        sprite.fill(8, 10, 11, 11, 0xff83df20);
        sprite.fill(8, 11, 10, 13, 0xffc97c3b);
        sprite.fill(10, 11, 11, 13, 0xff87441d);
    }

    @FunctionalInterface
    public interface Pixels {
        void fill(int left, int top, int right, int bottom, int color);
    }
}
