package gtnhqol.radialmenu.client.gui.editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import gtnhqol.radialmenu.legacy.GuiButton;
import gtnhqol.radialmenu.legacy.GuiTextField;
import gtnhqol.radialmenu.legacy.I18n;
import net.minecraft.client.KeyMapping;

import gtnhqol.radialmenu.legacy.Mouse;

import gtnhqol.radialmenu.client.gui.GuiStack;
import gtnhqol.radialmenu.client.gui.ui.Ui;
import gtnhqol.radialmenu.client.gui.ui.UiList;
import gtnhqol.radialmenu.client.gui.ui.UiScreen;
import gtnhqol.radialmenu.client.input.KeyBindingLookup;

/**
 * Picks a keybinding for a menu entry.
 *
 * <p>
 * Grouped under category headings, the way the vanilla controls screen presents them - with a hundred bindings in a
 * modded pack, a flat alphabetical list gives no way to find the one mod you are looking for.
 *
 * <p>
 * Every registered binding is listed, including ones with no key assigned and ones whose default is a mouse button.
 * MineMenu filters on {@code getKeyCodeDefault() >= 0}, which quietly drops the mouse-default bindings; since the
 * point here is to reach bindings the player never gave a key, the list stays unfiltered.
 */
public class GuiKeyBindPicker extends UiScreen {

    /** Receives the chosen binding's description and category. */
    public interface Callback {

        void onKeyBindPicked(String description, String category);
    }

    /** A row is either a category heading or a binding under it. */
    private static final class Row {

        final String heading;
        final KeyMapping binding;

        Row(String heading, KeyMapping binding) {
            this.heading = heading;
            this.binding = binding;
        }
    }

    private final Callback callback;

    private final List<Row> rows = new ArrayList<>();

    private GuiTextField searchField;
    private String query = "";

    private UiList list;
    private int listScroll;

    public GuiKeyBindPicker(Callback callback) {
        this.callback = callback;
    }

    @Override
    protected String titleKey() {
        return "radialmenu.editor.pickKeybind";
    }

    @Override
    protected int panelWidth() {
        return 360;
    }

    @Override
    protected void buildControls() {
        searchField = new GuiTextField(
            this.fontRendererObj,
            contentLeft() + 1,
            contentTop() + 3,
            contentWidth() - 2,
            14);
        searchField.setMaxStringLength(64);
        searchField.setText(query);
        searchField.setCursorPositionEnd();
        searchField.setFocused(true);

        // The search sits above the frame; the frame itself takes the shared edges like every other box.
        list = new UiList(viewportLeft(), contentTop() + Ui.STEP, viewportRight(), viewportBottom(), 12);
        rebuildRows();
        list.scrollTo(listScroll, rows.size());

        addBottomBar("gui.cancel", null, null);
    }

    /** Flattens the bindings into headings and entries, keeping categories in the order the game registered them. */
    private void rebuildRows() {
        rows.clear();

        String needle = query.trim()
            .toLowerCase();
        Map<String, List<KeyMapping>> byCategory = new LinkedHashMap<>();

        for (KeyMapping binding : KeyBindingLookup.all()) {
            if (!needle.isEmpty() && !matches(binding, needle)) {
                continue;
            }
            String category = KeyBindingLookup.categoryOf(binding);
            List<KeyMapping> bucket = byCategory.get(category);
            if (bucket == null) {
                bucket = new ArrayList<>();
                byCategory.put(category, bucket);
            }
            bucket.add(binding);
        }

        for (Map.Entry<String, List<KeyMapping>> entry : byCategory.entrySet()) {
            rows.add(new Row(I18n.format(entry.getKey()), null));
            for (KeyMapping binding : entry.getValue()) {
                rows.add(new Row(null, binding));
            }
        }
    }

    private static boolean matches(KeyMapping binding, String needle) {
        return contains(I18n.format(binding.getName()), needle)
            || contains(binding.getName(), needle)
            || contains(I18n.format(KeyBindingLookup.categoryOf(binding)), needle)
            || contains(KeyBindingLookup.categoryOf(binding), needle);
    }

    private static boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase()
            .contains(needle);
    }

    @Override
    protected void drawContent(int mouseX, int mouseY, float partialTicks) {
        searchField.drawTextBox();
        list.drawFrame();

        int hovered = list.itemAt(mouseX, mouseY, rows.size());

        for (int i = 0; i < list.rowsVisible() && i + list.firstRow() < rows.size(); i++) {
            Row row = rows.get(i + list.firstRow());
            int y = list.rowTop(i);

            if (row.heading != null) {
                this.fontRendererObj.drawString(row.heading, list.textLeft(), y + 2, Ui.TEXT_HEADER);
                continue;
            }

            list.drawRowBackground(i, false, i + list.firstRow() == hovered);

            String name = I18n.format(row.binding.getName());
            this.fontRendererObj.drawString(Ui.fit(name, list.textWidth() - 80), list.textLeft() + 6, y + 2, Ui.TEXT);

            boolean unbound = KeyBindingLookup.isUnbound(row.binding);
            String key = unbound ? I18n.format("radialmenu.editor.unbound")
                : row.binding.getTranslatedKeyMessage().getString();
            this.fontRendererObj.drawString(
                key,
                list.right - 8 - this.fontRendererObj.getStringWidth(key),
                y + 2,
                unbound ? Ui.TEXT_MUTED : Ui.TEXT);
        }

        list.drawScrollbar(rows.size());
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        list.scroll(Mouse.getEventDWheel(), rows.size());
        listScroll = list.firstRow();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (!isShowing()) {
            return;
        }
        searchField.mouseClicked(mouseX, mouseY, mouseButton);

        if (mouseButton != 0) {
            return;
        }
        int index = list.itemAt(mouseX, mouseY, rows.size());
        if (index < 0) {
            return;
        }
        Row row = rows.get(index);
        // Headings are labels, not choices.
        if (row.binding == null) {
            return;
        }
        callback.onKeyBindPicked(row.binding.getName(), KeyBindingLookup.categoryOf(row.binding));
        GuiStack.pop();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ID_PRIMARY) {
            onCancel();
        }
    }

    @Override
    protected boolean handleKey(char typedChar, int keyCode) {
        if (searchField.textboxKeyTyped(typedChar, keyCode)) {
            query = searchField.getText();
            listScroll = 0;
            rebuildRows();
            list.scrollTo(0, rows.size());
            return true;
        }
        return false;
    }
}
