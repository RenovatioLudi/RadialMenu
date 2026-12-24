package gtnhqol.radialmenu.legacy;

/** The original's rectangle and string helpers. */
public class Gui {

    protected Gui() {}

    public static void drawRect(int left, int top, int right, int bottom, int color) {
        if (left < right) {
            int swap = left;
            left = right;
            right = swap;
        }
        if (top < bottom) {
            int swap = top;
            top = bottom;
            bottom = swap;
        }
        Gfx.fill(right, bottom, left, top, color);
    }
}
