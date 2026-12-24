package gtnhqol.radialmenu.legacy;

import net.minecraft.client.Minecraft;

/** Forge 1.7.10's slider: a disabled-looking track with an eight pixel knob and the value written on it. */
public class GuiSlider extends GuiButton {

    public double sliderValue;
    public boolean dragging;
    private final double minValue;
    private final double maxValue;
    private final String prefix;
    private final String suffix;
    private final boolean decimals;
    private final boolean drawValue;

    public GuiSlider(int id, int x, int y, int width, int height, String prefix, String suffix, double minValue,
        double maxValue, double value, boolean decimals, boolean drawValue) {
        super(id, x, y, width, height, prefix);
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.sliderValue = maxValue > minValue ? (value - minValue) / (maxValue - minValue) : 0;
        this.prefix = prefix;
        this.suffix = suffix;
        this.decimals = decimals;
        this.drawValue = drawValue;
        updateSlider();
    }

    @Override
    public int getHoverState(boolean hovered) {
        return 0;
    }

    @Override
    protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        if (dragging) {
            sliderValue = (mouseX - (xPosition + 4)) / (double) (width - 8);
            updateSlider();
        }
        int knob = xPosition + (int) (sliderValue * (width - 8));
        drawFace(1, knob, yPosition, 8, height);
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        if (!super.mousePressed(mc, mouseX, mouseY)) return false;
        sliderValue = (mouseX - (xPosition + 4)) / (double) (width - 8);
        updateSlider();
        dragging = true;
        return true;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        dragging = false;
    }

    public void updateSlider() {
        sliderValue = Math.max(0.0, Math.min(1.0, sliderValue));
        String value = decimals ? String.format("%.1f", getValue()) : Integer.toString(getValueInt());
        displayString = drawValue ? prefix + value + suffix : "";
    }

    public double getValue() {
        return sliderValue * (maxValue - minValue) + minValue;
    }

    public int getValueInt() {
        return (int) Math.round(getValue());
    }
}
