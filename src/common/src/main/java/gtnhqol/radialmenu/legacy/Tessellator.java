package gtnhqol.radialmenu.legacy;

import java.util.Arrays;

/** The original's vertex calls, collected and handed to the gui renderer. */
public final class Tessellator {

    public static final Tessellator instance = new Tessellator();

    private float[] xy = new float[2048];
    private int[] colors = new int[1024];
    private int corners;
    private int color = 0xFFFFFFFF;
    private boolean batching;

    private Tessellator() {}

    /** Holds what is drawn until {@link #endBatch}, so one ring is one element to the renderer. */
    public void beginBatch() {
        batching = true;
    }

    public void endBatch() {
        batching = false;
        flush();
    }

    public void startDrawingQuads() {}

    public void setColorRGBA(int red, int green, int blue, int alpha) {
        color = (alpha & 255) << 24 | (red & 255) << 16 | (green & 255) << 8 | (blue & 255);
    }

    public void setColor(int argb) {
        color = argb;
    }

    public void addVertex(double x, double y, double z) {
        if (corners == colors.length) {
            colors = Arrays.copyOf(colors, corners * 2);
            xy = Arrays.copyOf(xy, corners * 4);
        }
        xy[corners * 2] = (float) x;
        xy[corners * 2 + 1] = (float) y;
        colors[corners] = color;
        corners++;
    }

    public void draw() {
        if (!batching) flush();
    }

    private void flush() {
        if (corners > 0) {
            Gfx.quads(xy, colors, corners);
            corners = 0;
        }
    }
}
