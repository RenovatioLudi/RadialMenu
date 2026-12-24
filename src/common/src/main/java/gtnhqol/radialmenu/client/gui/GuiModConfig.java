package gtnhqol.radialmenu.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.screens.Screen;

import gtnhqol.radialmenu.config.ConfigFile;
import gtnhqol.radialmenu.legacy.EnumChatFormatting;
import gtnhqol.radialmenu.legacy.FontRenderer;
import gtnhqol.radialmenu.legacy.Gfx;
import gtnhqol.radialmenu.legacy.Gui;
import gtnhqol.radialmenu.legacy.GuiButton;
import gtnhqol.radialmenu.legacy.GuiButtonExt;
import gtnhqol.radialmenu.legacy.GuiScreen;
import gtnhqol.radialmenu.legacy.GuiTextField;
import gtnhqol.radialmenu.legacy.I18n;
import gtnhqol.radialmenu.legacy.Keyboard;
import gtnhqol.radialmenu.legacy.Mc;
import gtnhqol.radialmenu.legacy.Mouse;
import gtnhqol.radialmenu.legacy.ResourceLocation;

/**
 * The settings screen, laid out as the one Forge 1.7.10 built for the original: a button per category, then a list of
 * settings with undo and reset beside each. Nothing is written until Done on the first page.
 */
public class GuiModConfig extends GuiScreen {

    private static final String UNDO = "\u21B6";
    private static final String RESET = "\u2604";
    private static final int ROW = 20;
    private static final long TOOLTIP_DELAY_MS = 800L;
    /** The tile 1.7.10 covers its option screens with, 32 gui pixels to a tile. */
    private static final ResourceLocation DIRT = new ResourceLocation("textures/block/dirt.png");

    private static final int DONE = 0;
    private static final int RESET_ALL = 1;
    private static final int UNDO_ALL = 2;

    private final Screen parent;
    /** Null on the first page, which lists the categories. */
    private final ConfigFile.Category category;
    /** What the player has typed or picked and not yet saved, shared by every page. */
    private final Map<ConfigFile.Setting, String> pending;
    private final List<Row> rows = new ArrayList<>();

    private GuiButtonExt undoAll;
    private GuiButtonExt resetAll;
    private CheckBox applyGlobally;
    private boolean everywhere;
    private int scroll;
    private int scrollGrab = -1;
    private int labelX;
    private int controlX;
    private int controlWidth;
    private int scrollBarX;
    private String hovered;
    private long hoveredSince;

    public GuiModConfig(Screen parent) {
        this(parent, null, new HashMap<>());
    }

    private GuiModConfig(Screen parent, ConfigFile.Category category, Map<ConfigFile.Setting, String> pending) {
        this.parent = parent;
        this.category = category;
        this.pending = pending;
    }

    private static final class Row {

        ConfigFile.Category opens;
        ConfigFile.Setting setting;
        GuiButtonExt value;
        GuiTextField text;
        GuiButtonExt undo;
        GuiButtonExt reset;
    }

    private static final class CheckBox extends GuiButtonExt {

        CheckBox(int x, int y, String text) {
            super(3, x, y, 13 + FontRenderer.INSTANCE.getStringWidth(text), 11, text);
        }

        void draw(boolean checked) {
            drawFace(0, xPosition, yPosition, 11, 11);
            FontRenderer font = FontRenderer.INSTANCE;
            if (checked) font.drawStringWithShadow("x", xPosition + 6 - font.getStringWidth("x") / 2, yPosition + 1, 0xFFE0E0E0);
            font.drawStringWithShadow(displayString, xPosition + 13, yPosition + 2, 0xFFE0E0E0);
        }
    }

    /** A button whose label starts with a glyph at twice the size. */
    private static final class GlyphButton extends GuiButtonExt {

        private final String glyph;

        GlyphButton(int id, int x, int y, int width, String glyph, String text) {
            super(id, x, y, width, 20, text);
            this.glyph = glyph;
        }

        @Override
        protected void drawLabel(FontRenderer font) {
            int glyphWidth = font.getStringWidth(glyph) * 2;
            String text = fit(font, displayString, width - 6 - glyphWidth);
            int textWidth = font.getStringWidth(text);
            Gfx.push();
            Gfx.scale(2.0F, 2.0F);
            int glyphX = (int) ((xPosition + width / 2 - textWidth / 2) / 2.0F - glyphWidth / 4.0F + 2);
            int glyphY = (int) ((yPosition + (height - 8) / 4.0F - 1) / 2.0F);
            font.drawStringWithShadow(glyph, glyphX - font.getStringWidth(glyph) / 2, glyphY, textColor());
            Gfx.pop();
            font.drawStringWithShadow(text, xPosition + width / 2 + glyphWidth / 2 - textWidth / 2,
                yPosition + (height - 8) / 2, textColor());
        }
    }

    @Override
    public void initGui() {
        buildRows();
        layout();

        everywhere = false;
        FontRenderer font = fontRendererObj;
        String done = I18n.format("gui.done");
        String undo = " " + I18n.format("radialmenu.configgui.undoChanges");
        String reset = " " + I18n.format("radialmenu.configgui.resetToDefault");
        String global = I18n.format("radialmenu.configgui.applyGlobally");
        int doneWidth = Math.max(font.getStringWidth(done) + 20, 100);
        int undoWidth = font.getStringWidth(undo) + font.getStringWidth(UNDO) * 2 + 20;
        int resetWidth = font.getStringWidth(reset) + font.getStringWidth(RESET) * 2 + 20;
        int checkWidth = font.getStringWidth(global) + 13;
        int left = width / 2 - (doneWidth + 5 + undoWidth + 5 + resetWidth + 5 + checkWidth) / 2;

        buttonList.add(new GuiButtonExt(DONE, left, height - 29, doneWidth, 20, done));
        undoAll = new GlyphButton(UNDO_ALL, left + doneWidth + 5, height - 29, undoWidth, UNDO, undo);
        resetAll = new GlyphButton(RESET_ALL, left + doneWidth + 5 + undoWidth + 5, height - 29, resetWidth, RESET, reset);
        buttonList.add(resetAll);
        buttonList.add(undoAll);
        applyGlobally = new CheckBox(left + doneWidth + 5 + undoWidth + 5 + resetWidth + 5, height - 24, global);
    }

    private void buildRows() {
        rows.clear();
        if (category == null) {
            for (ConfigFile.Category each : ConfigFile.CATEGORIES) {
                Row row = new Row();
                row.opens = each;
                row.value = new GuiButtonExt(10, 0, 0, 300, 18, I18n.format(each.langKey));
                row.undo = new GuiButtonExt(11, 0, 0, 18, 18, UNDO);
                row.reset = new GuiButtonExt(12, 0, 0, 18, 18, RESET);
                rows.add(row);
            }
            return;
        }
        for (ConfigFile.Setting setting : category.settings) {
            Row row = new Row();
            row.setting = setting;
            row.undo = new GuiButtonExt(11, 0, 0, 18, 18, UNDO);
            row.reset = new GuiButtonExt(12, 0, 0, 18, 18, RESET);
            rows.add(row);
        }
    }

    private void layout() {
        if (category == null) {
            scrollBarX = width / 2 + 200;
        } else {
            int widest = 0;
            for (Row row : rows) widest = Math.max(widest, fontRendererObj.getStringWidth(row.setting.name));
            int view = widest + 8 + width / 2;
            labelX = width / 2 - view / 2;
            controlX = labelX + widest + 8;
            int right = width / 2 + view / 2 - 45 + 40;
            scrollBarX = right + 5;
            controlWidth = right - controlX - 45;
        }
        for (Row row : rows) {
            if (row.setting == null) continue;
            if (row.setting.type() == boolean.class || row.setting.type().isEnum()) {
                row.value = new GuiButtonExt(10, controlX, 0, controlWidth, 18, "");
            } else {
                row.text = new GuiTextField(fontRendererObj, controlX + 2, 0, controlWidth - 4, 16);
                row.text.setMaxStringLength(10000);
                row.text.setText(value(row.setting));
            }
        }
        scroll = Math.min(scroll, maxScroll());
    }

    private String value(ConfigFile.Setting setting) {
        String waiting = pending.get(setting);
        return waiting != null ? waiting : setting.get();
    }

    private boolean changed(ConfigFile.Setting setting) {
        return !value(setting).equals(setting.get());
    }

    private boolean isDefault(ConfigFile.Setting setting) {
        return value(setting).trim().equals(setting.defaultValue());
    }

    /** The settings Undo and Reset at the bottom act on. */
    private List<ConfigFile.Setting> reach() {
        List<ConfigFile.Setting> settings = new ArrayList<>();
        if (category != null) settings.addAll(category.settings);
        else if (everywhere) ConfigFile.CATEGORIES.forEach(each -> settings.addAll(each.settings));
        return settings;
    }

    private int top() {
        return category == null ? 23 : 33;
    }

    private int bottom() {
        return height - 32;
    }

    private int maxScroll() {
        return Math.max(0, rows.size() * ROW - (bottom() - top() - 4));
    }

    /** A list too short to scroll sits in the middle of the space, as 1.7.10's does. */
    private int centring() {
        return Math.max(0, (bottom() - top() - 4 - rows.size() * ROW) / 2);
    }

    private int rowY(int index) {
        return top() + 4 + index * ROW - scroll + centring();
    }

    /** What a row's undo and reset act on: its setting, or everything in the category it opens. */
    private static List<ConfigFile.Setting> settingsOf(Row row) {
        return row.setting != null ? List.of(row.setting) : row.opens.settings;
    }

    /** A strip of the screen in the dirt texture; {@code offset} is how far it has scrolled. */
    private void dirt(int from, int to, int offset, int shade) {
        Gfx.texture(DIRT, 0, from, width, to - from, 0, (from + offset) / 32.0F, width / 32.0F,
            (to + offset) / 32.0F, shade);
    }

    private boolean insideList(int mouseY) {
        return mouseY >= top() && mouseY <= bottom();
    }

    @Override
    public void updateScreen() {
        for (Row row : rows) {
            if (row.text != null) row.text.updateCursorCounter();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        dirt(top(), bottom(), scroll - centring(), 0xFF202020);

        List<String> tooltip = null;
        String over = null;
        int hoverX = insideList(mouseY) ? mouseX : -10000;
        Gfx.clip(0, top(), width, bottom());
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int y = rowY(i);
            ConfigFile.Setting setting = row.setting;
            if (setting == null) {
                row.value.xPosition = width / 2 - 150;
                row.value.yPosition = y;
                row.value.drawButton(mc, hoverX, mouseY);
            } else {
                boolean changed = changed(setting);
                boolean valid = setting.accepts(value(setting));
                String style = !valid ? EnumChatFormatting.RED
                    : changed ? EnumChatFormatting.WHITE : EnumChatFormatting.GRAY;
                fontRendererObj.drawString(style + (changed ? EnumChatFormatting.ITALIC : "") + setting.name, labelX,
                    y + (ROW - 4) / 2 - fontRendererObj.FONT_HEIGHT / 2, 0xFFFFFFFF);
                if (row.value != null) {
                    String value = value(setting);
                    row.value.displayString = setting.type() == boolean.class ? I18n.format(value) : value;
                    row.value.labelColor = setting.type() != boolean.class ? 0
                        : value.equals("true") ? 0x00AA00 : 0xAA0000;
                    row.value.yPosition = y;
                    row.value.drawButton(mc, hoverX, mouseY);
                } else {
                    row.text.yPosition = y + 1;
                    row.text.drawTextBox();
                }
            }
            row.undo.xPosition = scrollBarX - 44;
            row.undo.yPosition = y;
            row.undo.enabled = settingsOf(row).stream().anyMatch(this::changed);
            row.undo.drawButton(mc, hoverX, mouseY);
            row.reset.xPosition = scrollBarX - 22;
            row.reset.yPosition = y;
            row.reset.enabled = settingsOf(row).stream().anyMatch(each -> !isDefault(each));
            row.reset.drawButton(mc, hoverX, mouseY);

            if (insideList(mouseY)) {
                String key = setting != null ? setting.name : row.opens.name;
                if (setting != null && mouseX >= 2 && mouseX <= controlX - 8 && mouseY >= y && mouseY <= y + ROW - 4) {
                    over = key;
                    tooltip = describe(setting);
                } else if (setting == null && covers(row.value, mouseX, mouseY)) {
                    over = key;
                    tooltip = wrap(EnumChatFormatting.GREEN + row.value.displayString + "\n" + EnumChatFormatting.RED
                        + I18n.format("radialmenu.configgui.noTooltip"));
                } else if (covers(row.undo, mouseX, mouseY)) {
                    over = key + UNDO;
                    tooltip = List.of(I18n.format("radialmenu.configgui.undoChanges"));
                } else if (covers(row.reset, mouseX, mouseY)) {
                    over = key + RESET;
                    tooltip = List.of(I18n.format("radialmenu.configgui.resetToDefault"));
                }
            }
        }
        Gfx.endClip();
        dirt(0, top(), 0, 0xFF404040);
        dirt(bottom(), height, 0, 0xFF404040);
        Gfx.fill(0, top(), width, top() + 4, 0xFF000000, 0x00000000);
        Gfx.fill(0, bottom() - 4, width, bottom(), 0x00000000, 0xFF000000);
        drawScrollBar();

        drawCenteredString(fontRendererObj, I18n.format("radialmenu.configgui.title"), width / 2, 8, 0xFFFFFFFF);
        if (category != null) {
            drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(I18n.format(category.langKey), width - 6),
                width / 2, 18, 0xFFFFFFFF);
        }

        List<ConfigFile.Setting> reach = reach();
        undoAll.enabled = reach.stream().anyMatch(this::changed);
        resetAll.enabled = reach.stream().anyMatch(setting -> !isDefault(setting));
        super.drawScreen(mouseX, mouseY, partialTicks);
        applyGlobally.draw(everywhere);

        // The bottom buttons explain themselves even while greyed out.
        if (tooltip == null && covers(undoAll, mouseX, mouseY)) {
            over = "undoAll";
            tooltip = wrap(I18n.format("radialmenu.configgui.tooltip.undoAll"));
        } else if (tooltip == null && covers(resetAll, mouseX, mouseY)) {
            over = "resetAll";
            tooltip = wrap(I18n.format("radialmenu.configgui.tooltip.resetAll"));
        } else if (tooltip == null && covers(applyGlobally, mouseX, mouseY)) {
            over = "applyGlobally";
            tooltip = wrap(I18n.format("radialmenu.configgui.tooltip.applyGlobally"));
        }
        long now = System.currentTimeMillis();
        if (over == null || !over.equals(hovered)) {
            hovered = over;
            hoveredSince = now;
        } else if (now - hoveredSince >= TOOLTIP_DELAY_MS) {
            drawHoveringText(tooltip, mouseX, mouseY, fontRendererObj);
        }
    }

    /** Whether a tooltip's area takes in the cursor: the button with its far edges, pressable or not. */
    private static boolean covers(GuiButton button, int x, int y) {
        return x >= button.xPosition && x <= button.xPosition + button.width && y >= button.yPosition
            && y <= button.yPosition + button.height;
    }

    private List<String> wrap(String text) {
        return fontRendererObj.listFormattedStringToWidth(text, 300);
    }

    /**
     * As 1.7.10 words it: the comment with its note on the end, then the note again. The second one drops the range of
     * a decimal number, which the original keeps as text.
     */
    private List<String> describe(ConfigFile.Setting setting) {
        String[] choices = setting.choices();
        String note = choices == null ? " " + setting.note()
            : "\nPossible values: [" + String.join(", ", choices) + "]\n " + setting.note();
        List<String> lines = new ArrayList<>(
            wrap(EnumChatFormatting.GREEN + setting.name + "\n" + EnumChatFormatting.YELLOW + setting.comment + note));
        lines.addAll(wrap(EnumChatFormatting.AQUA
            + (setting.type() == int.class ? setting.note() : "[default: " + setting.defaultValue() + "]")));
        return lines;
    }

    private void drawScrollBar() {
        int max = maxScroll();
        if (max == 0) return;
        int thumb = thumbHeight();
        int y = Math.max(top(), scroll * (bottom() - top() - thumb) / max + top());
        Gui.drawRect(scrollBarX, top(), scrollBarX + 6, bottom(), 0xFF000000);
        Gui.drawRect(scrollBarX, y, scrollBarX + 6, y + thumb, 0xFF808080);
        Gui.drawRect(scrollBarX, y, scrollBarX + 5, y + thumb - 1, 0xFFC0C0C0);
    }

    private int thumbHeight() {
        int view = bottom() - top();
        return Math.max(32, Math.min(view - 8, view * view / Math.max(1, rows.size() * ROW)));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == DONE) {
            done();
        } else if (button.id == RESET_ALL) {
            for (ConfigFile.Setting setting : reach()) put(setting, setting.defaultValue());
        } else if (button.id == UNDO_ALL) {
            for (ConfigFile.Setting setting : reach()) put(setting, setting.get());
        }
    }

    private void done() {
        if (category == null && !pending.isEmpty()) {
            pending.forEach(ConfigFile.Setting::set);
            pending.clear();
            ConfigFile.save();
        }
        Mc.open(parent);
    }

    private void put(ConfigFile.Setting setting, String value) {
        if (value.equals(setting.get())) pending.remove(setting);
        else pending.put(setting, value);
        for (Row row : rows) {
            if (row.setting == setting && row.text != null) row.text.setText(value);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        if (applyGlobally.mousePressed(mc, mouseX, mouseY)) {
            applyGlobally.playPressSound();
            everywhere = !everywhere;
            return;
        }
        if (maxScroll() > 0 && mouseX >= scrollBarX && mouseX < scrollBarX + 6 && insideList(mouseY)) {
            scrollGrab = mouseY;
            return;
        }
        for (Row row : rows) {
            if (row.text != null) row.text.mouseClicked(insideList(mouseY) ? mouseX : -10000, mouseY, button);
        }
        if (insideList(mouseY)) {
            for (Row row : rows) {
                if (row.value != null && row.value.mousePressed(mc, mouseX, mouseY)) {
                    row.value.playPressSound();
                    if (row.opens != null) Mc.open(new GuiModConfig(this, row.opens, pending));
                    else press(row.setting);
                    return;
                }
                if (row.undo != null && row.undo.mousePressed(mc, mouseX, mouseY)) {
                    row.undo.playPressSound();
                    for (ConfigFile.Setting setting : settingsOf(row)) put(setting, setting.get());
                    return;
                }
                if (row.reset != null && row.reset.mousePressed(mc, mouseX, mouseY)) {
                    row.reset.playPressSound();
                    for (ConfigFile.Setting setting : settingsOf(row)) put(setting, setting.defaultValue());
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private void press(ConfigFile.Setting setting) {
        String value = value(setting);
        String[] choices = setting.choices();
        if (choices == null) {
            put(setting, String.valueOf(!Boolean.parseBoolean(value)));
            return;
        }
        int next = 0;
        for (int i = 0; i < choices.length; i++) {
            if (choices[i].equals(value)) next = (i + 1) % choices.length;
        }
        put(setting, choices[next]);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceClick) {
        if (scrollGrab < 0) return;
        int room = Math.max(1, bottom() - top() - thumbHeight());
        scrollBy((mouseY - scrollGrab) * maxScroll() / room);
        scrollGrab = mouseY;
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int which) {
        if (which == 0) scrollGrab = -1;
        super.mouseMovedOrUp(mouseX, mouseY, which);
    }

    @Override
    public void handleMouseInput() {
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollBy(wheel < 0 ? ROW / 2 : -ROW / 2);
    }

    private void scrollBy(int amount) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll + amount));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            Mc.open(parent);
            return;
        }
        for (Row row : rows) {
            if (row.text == null || !row.text.isFocused()) continue;
            String before = row.text.getText();
            row.text.textboxKeyTyped(typedChar, keyCode);
            String after = row.text.getText();
            if (after.equals(before)) continue;
            // Number boxes take nothing that could not be part of a number.
            Class<?> type = row.setting.type();
            if (type == int.class && !after.matches("-?\\d*")
                || type == float.class && !after.matches("-?\\d*\\.?\\d*")) {
                row.text.setText(before);
                continue;
            }
            if (after.equals(row.setting.get())) pending.remove(row.setting);
            else pending.put(row.setting, after);
        }
    }
}
