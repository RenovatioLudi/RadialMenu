package gtnhqol.radialmenu.client.gui.editor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import gtnhqol.radialmenu.legacy.GuiButton;
import gtnhqol.radialmenu.legacy.GuiTextField;
import gtnhqol.radialmenu.legacy.I18n;
import net.minecraft.world.item.ItemStack;
import gtnhqol.radialmenu.legacy.EnumChatFormatting;

import gtnhqol.radialmenu.legacy.Mouse;

import gtnhqol.radialmenu.client.gui.GuiStack;
import gtnhqol.radialmenu.client.gui.ui.Ui;
import gtnhqol.radialmenu.client.gui.ui.UiCheckbox;
import gtnhqol.radialmenu.client.gui.ui.UiScreen;
import gtnhqol.radialmenu.client.gui.ui.UiTabButton;
import gtnhqol.radialmenu.client.icon.GameItems;
import gtnhqol.radialmenu.client.icon.IconRenderer;
import gtnhqol.radialmenu.client.icon.PlayerHeadIcons;
import gtnhqol.radialmenu.client.icon.PotionIcons;
import gtnhqol.radialmenu.client.icon.SpriteAtlas;
import gtnhqol.radialmenu.client.icon.UserIconLoader;
import gtnhqol.radialmenu.core.model.IconSpec;

/**
 * Picks a slot icon: a registry item, a sprite from the bundled Phosphor sheet, or a PNG the player supplied.
 *
 * <p>
 * Icons are stored as names rather than serialised stacks or raw pixels, so a profile file stays readable and
 * hand-editable.
 */
public class GuiIconPicker extends UiScreen {

    public interface Callback {

        void onIconPicked(IconSpec icon);
    }

    private enum Tab {
        ITEMS,
        SPRITES,
        EFFECTS,
        FILES,
        PLAYERS
    }

    /**
     * One cell of the grid: what to draw, what to call it, and what a search has to match.
     *
     * <p>
     * An item carries its metadata, because a great many of them are one registry name with the difference held
     * there - every dye, every colour of stained clay, every material family a GT pack adds. Listing the registry
     * name alone showed white stained clay and hid the other fifteen colours outright.
     *
     * <p>
     * The label is what the game calls the thing, and it is folded into the search text: a player hunting for lime
     * clay is reading tooltips, not {@code minecraft:stained_hardened_clay}.
     */
    private static final class Entry {

        final String id;
        final int meta;
        final String label;
        final String search;

        /**
         * The item's numeric id, or -1 for anything that is not an item.
         *
         * <p>
         * Kept because it is the name half the tools in a pack still use: WorldEdit, NEI's id display and plenty of
         * configs speak {@code 458:15}, and a player copying a block from one of those has only the number.
         */
        final int numericId;

        Entry(String id, int meta, String label) {
            this(id, meta, label, -1);
        }

        Entry(String id, int meta, String label, int numericId) {
            this.id = id;
            this.meta = meta;
            this.label = label == null || label.isEmpty() ? id : label;
            this.search = (id + ' ' + this.label).toLowerCase();
            this.numericId = numericId;
        }
    }

    /**
     * A search that is a numeric id, with or without its metadata: {@code 458}, {@code 458:15}, {@code 458#15}.
     *
     * <p>
     * Matched exactly rather than as text: as a substring, {@code 45} would match every name with a 45 in it and every
     * id from 145 to 4599, which is not a search anyone typing a number meant.
     */
    private static final Pattern NUMERIC_ID = Pattern.compile("(\\d+)(?:[:#](\\d+))?");

    private static final int ID_TAB_BASE = 10;
    private static final int ID_COLOR = 20;
    private static final int ID_REFRESH = 21;
    private static final int ID_ORIGINAL = 22;
    private static final int ID_HAND = 23;

    private static final int CELL = 20;

    private static final String VANILLA = "minecraft";

    /** Enough for the swatch and a six-digit hex beside it. */
    private static final int COLOR_WIDTH = 66;

    /** Room under the grid for the name of the icon being hovered. */
    private static final int NAME_HEIGHT = 10;

    private final Callback callback;

    private Tab tab = Tab.ITEMS;

    private final List<Entry> itemEntries = new ArrayList<>();
    private final List<Entry> visible = new ArrayList<>();

    private GuiTextField searchField;
    private String query = "";

    /**
     * Tint applied to sprites and user PNGs; items carry their own colours and ignore it.
     *
     * <p>
     * Blank by default, meaning the sprite inherits the profile's tint and the profile the mod's config. Starting
     * from an explicit white would quietly pin every new icon to a colour the player never chose.
     */
    private String color = "";

    /**
     * Whether a user PNG keeps the colours it was drawn with.
     *
     * <p>
     * A white tint already multiplies to no change, so this is not about the arithmetic - it is about not silently
     * carrying a colour picked for the monochrome sprites over onto artwork that has its own.
     */
    private boolean originalColors = true;

    private int gridTop;
    private int gridLeft;
    private int columns;
    private int scrollRow;

    /** Only the item list is offered: for choosing an item rather than a picture. */
    private boolean itemsOnly;

    public GuiIconPicker(Callback callback) {
        this(callback, null);
    }

    static GuiIconPicker itemsOnly(Callback callback) {
        GuiIconPicker picker = new GuiIconPicker(callback);
        picker.itemsOnly = true;
        return picker;
    }

    /** @param currentColor tint of the icon being replaced, so re-picking does not silently reset it to white */
    public GuiIconPicker(Callback callback, String currentColor) {
        this.callback = callback;
        if (currentColor != null && !currentColor.trim()
            .isEmpty()) {
            this.color = currentColor;
        }
    }

    @Override
    protected String titleKey() {
        return itemsOnly ? "radialmenu.editor.pickItem" : "radialmenu.editor.pickIcon";
    }

    @Override
    protected int panelWidth() {
        return 360;
    }

    @Override
    protected void buildControls() {
        if (itemEntries.isEmpty()) {
            loadItems();
        }

        int left = contentLeft();
        int y = contentTop();

        // Search first, then the tabs. A selected tab deliberately has no bottom edge so it joins the sheet below
        // it, so anything between the two reads as a mistake.
        //
        // Measured from the right edge inwards, each control from the one beside it. Three independent offsets left
        // the gaps at three pixels on one side of the colour button and four on the other - the sort of difference
        // that is invisible to write and obvious to look at.
        int refreshLeft = contentRight() - Ui.ROW;
        // Words, like the refresh button beside it. A sprite of a hand was tried and read as something from a
        // different screen among buttons that all say what they do.
        String handLabel = I18n.format("radialmenu.icons.hand");
        int handWidth = this.fontRendererObj.getStringWidth(handLabel) + Ui.PAD * 2;
        int handLeft = refreshLeft - Ui.GAP - handWidth;
        int colorLeft = itemsOnly ? handLeft : handLeft - Ui.GAP - COLOR_WIDTH;
        int searchWidth = colorLeft - Ui.GAP - left;

        searchField = new GuiTextField(this.fontRendererObj, left + 1, y + 3, searchWidth - 2, 14);
        searchField.setMaxStringLength(64);
        searchField.setText(query);
        searchField.setCursorPositionEnd();
        searchField.setFocused(true);

        // Blank label: the swatch and the hex are drawn together in the overlay, because a centred button label
        // would sit underneath the swatch.
        GuiButton colorButton = new GuiButton(ID_COLOR, colorLeft, y, COLOR_WIDTH, Ui.ROW, "");
        // Only sprites and untinted-by-choice PNGs take a colour; an item or an effect carries its own.
        colorButton.enabled = tab == Tab.SPRITES || (tab == Tab.FILES && !originalColors);
        if (!itemsOnly) {
            this.buttonList.add(colorButton);
            tooltip(ID_COLOR, I18n.format("radialmenu.icons.color.tip"));
        }
        GuiButton handButton = new GuiButton(ID_HAND, handLeft, y, handWidth, Ui.ROW, handLabel);
        IconSpec held = heldItem();
        handButton.enabled = held != null;
        this.buttonList.add(handButton);
        tooltip(
            ID_HAND,
            held == null ? I18n.format("radialmenu.icons.hand.empty")
                : I18n.format("radialmenu.icons.hand.tip", heldName()));
        this.buttonList.add(new GuiButton(ID_REFRESH, refreshLeft, y, Ui.ROW, Ui.ROW, "R"));
        tooltip(ID_REFRESH, I18n.format("radialmenu.icons.refresh.tip"));

        y += Ui.STEP;

        Tab[] tabs = itemsOnly ? new Tab[0] : Tab.values();
        int tabWidth = (contentWidth() - (tabs.length - 1) * 2) / Math.max(1, tabs.length);
        for (int i = 0; i < tabs.length; i++) {
            this.buttonList.add(
                new UiTabButton(
                    ID_TAB_BASE + i,
                    left + i * (tabWidth + 2),
                    y,
                    tabWidth,
                    I18n.format(
                        "radialmenu.icons." + tabs[i].name()
                            .toLowerCase()),
                    tabs[i] == tab));
        }

        int afterTabs = itemsOnly ? y : y + UiTabButton.HEIGHT;

        if (tab == Tab.FILES) {
            this.buttonList.add(
                new UiCheckbox(
                    ID_ORIGINAL,
                    left,
                    afterTabs + Ui.GAP,
                    contentWidth(),
                    I18n.format("radialmenu.icons.original"),
                    originalColors));
            tooltip(ID_ORIGINAL, I18n.format("radialmenu.icons.original.tip"));
            afterTabs += Ui.STEP;
        }

        // The grid frame starts exactly where the tabs end, so the selected one runs into it.
        gridTop = afterTabs;
        gridLeft = left;
        columns = Math.max(1, contentWidth() / CELL);

        refilter();
        addBottomBar("gui.cancel", null, null);
    }

    /** The hovered name is drawn below the grid, so it gets a line of its own rather than the panel's padding. */
    @Override
    protected int footerHeight() {
        return NAME_HEIGHT;
    }

    private int gridBottom() {
        return viewportBottom();
    }

    /**
     * Every item and its kinds, in the order {@link GameItems#all} groups them: by mod, then as their author
     * registered them, so tiers, tools and material families come out adjacent.
     *
     * <p>
     * Built once, on the first open. Asking every item in a large pack for its name is a while's work; doing it per
     * keystroke would not be.
     */
    private void loadItems() {
        for (GameItems.Kind kind : GameItems.all()) {
            itemEntries.add(new Entry(kind.id, 0, kind.label, kind.numericId));
        }
    }

    private int rowsVisible() {
        return Math.max(1, (gridBottom() - gridTop - 2) / CELL);
    }

    private void refilter() {
        String needle = query.trim()
            .toLowerCase();
        visible.clear();

        switch (tab) {
            case ITEMS:
                Matcher numeric = NUMERIC_ID.matcher(needle);
                if (numeric.matches()) {
                    int id = Integer.parseInt(numeric.group(1));
                    int meta = numeric.group(2) == null ? -1 : Integer.parseInt(numeric.group(2));
                    for (Entry entry : itemEntries) {
                        if (entry.numericId == id && (meta < 0 || entry.meta == meta)) {
                            visible.add(entry);
                        }
                    }
                    break;
                }
                for (Entry entry : itemEntries) {
                    if (matches(entry, needle)) {
                        visible.add(entry);
                    }
                }
                break;
            case SPRITES:
                for (SpriteAtlas.Sprite sprite : SpriteAtlas.search(needle)) {
                    visible.add(new Entry(sprite.name, 0, null));
                }
                break;
            case EFFECTS:
                for (String name : PotionIcons.list()) {
                    // Matched on the translated name as well: a player looking for Speed should not have to know
                    // the game calls it potion.moveSpeed.
                    Entry entry = new Entry(name, 0, I18n.format(name));
                    if (matches(entry, needle)) {
                        visible.add(entry);
                    }
                }
                break;
            case FILES:
                for (String name : UserIconLoader.listFiles()) {
                    Entry entry = new Entry(name, 0, null);
                    if (matches(entry, needle)) {
                        visible.add(entry);
                    }
                }
                break;
            case PLAYERS:
                fillPlayers(needle);
                break;
            default:
                break;
        }
        clampScroll();
    }

    /**
     * Who the player can pick a head of: whoever is here, plus everyone a head was already cut for.
     *
     * <p>
     * The search box doubles as an entry field here. A name typed into it is offered as its own cell even when
     * nobody by that name is around, because the head of someone offline is exactly the case this icon exists for -
     * it will be drawn from the cache, or the next time they log in.
     */
    private void fillPlayers(String needle) {
        Set<String> seen = new HashSet<>();
        List<String> names = new ArrayList<>(PlayerHeadIcons.listLoaded());
        names.addAll(PlayerHeadIcons.listCached());

        String typed = query.trim();
        if (!typed.isEmpty()) {
            visible.add(new Entry(typed, 0, null));
            seen.add(typed.toLowerCase());
        }
        for (String name : names) {
            if (!seen.add(name.toLowerCase())) {
                continue;
            }
            Entry entry = new Entry(name, 0, null);
            if (matches(entry, needle)) {
                visible.add(entry);
            }
        }
    }

    /** One haystack per entry, so the id and the name the player reads are searched in a single pass. */
    private static boolean matches(Entry entry, String needle) {
        return needle.isEmpty() || entry.search.contains(needle);
    }

    private void clampScroll() {
        int maxRow = Math.max(0, (visible.size() + columns - 1) / columns - rowsVisible());
        scrollRow = Math.max(0, Math.min(maxRow, scrollRow));
    }

    /**
     * What to call the entry under the cursor.
     *
     * <p>
     * An effect is named by its unlocalized key, which is what gets stored; showing "potion.moveSpeed" where the
     * game says "Speed" would make the player translate it themselves. An item gets both halves: the name it is
     * known by, and the id and metadata someone writing a profile by hand would have to type. A sprite or a file is
     * already the id it is stored under.
     */
    private String hoverLabel(Entry entry) {
        switch (tab) {
            case ITEMS:
                return entry.label + " ("
                    + entry.id
                    + (entry.meta != 0 ? "#" + entry.meta : "")
                    + ", "
                    + entry.numericId
                    + (entry.meta != 0 ? ":" + entry.meta : "")
                    + ")";
            case EFFECTS:
                return entry.label;
            default:
                return entry.id;
        }
    }

    /**
     * What to say when a tab has nothing in it.
     *
     * <p>
     * A tab fed by the world rather than by the search has its own answer: told "nothing matches that search" when
     * the real reason is that nobody is online, a player would keep retyping the name.
     */
    private String emptyMessageKey() {
        switch (tab) {
            case FILES:
                return "radialmenu.icons.noFiles";
            case PLAYERS:
                return "radialmenu.icons.noPlayers";
            default:
                return "radialmenu.icons.noMatches";
        }
    }

    /** Builds the spec for an entry of the current tab, so drawing and picking cannot disagree about it. */
    private IconSpec specFor(Entry entry) {
        switch (tab) {
            case SPRITES:
                return IconSpec.sprite(SpriteAtlas.qualify(entry.id), color);
            case EFFECTS:
                return IconSpec.effect(entry.id);
            case PLAYERS:
                return IconSpec.player(entry.id);
            case FILES:
                IconSpec file = IconSpec.file(entry.id);
                // Null means untinted, which is how the artwork's own colours survive.
                file.color = originalColors ? null : color;
                return file;
            case ITEMS:
            default:
                return IconSpec.item(entry.id, entry.meta);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == ID_PRIMARY) {
            onCancel();
            return;
        }
        if (button.id == ID_COLOR) {
            GuiStack.push(new GuiColorPicker(color, new GuiColorPicker.Result() {

                @Override
                public void onColorPicked(String hex) {
                    color = hex;
                    requestRebuild();
                }
            }));
            return;
        }
        if (button.id == ID_ORIGINAL) {
            ((UiCheckbox) button).toggle();
            originalColors = ((UiCheckbox) button).checked;
            requestRebuild();
            return;
        }
        if (button.id == ID_HAND) {
            IconSpec held = heldItem();
            if (held != null) {
                callback.onIconPicked(held);
                GuiStack.pop();
            }
            return;
        }
        if (button.id == ID_REFRESH) {
            // Picks up a PNG just dropped into the folder, without restarting the game.
            UserIconLoader.refresh();
            requestRebuild();
            return;
        }

        int tabIndex = button.id - ID_TAB_BASE;
        Tab[] tabs = Tab.values();
        if (tabIndex >= 0 && tabIndex < tabs.length) {
            tab = tabs[tabIndex];
            scrollRow = 0;
            requestRebuild();
        }
    }

    @Override
    protected void drawContent(int mouseX, int mouseY, float partialTicks) {
        searchField.drawTextBox();
        if (tab == Tab.ITEMS && searchField.getText()
            .isEmpty()) {
            // Said in the box, because a search that takes numeric ids is otherwise one nobody finds out about.
            this.fontRendererObj.drawString(
                I18n.format("radialmenu.icons.search.hint"),
                searchField.xPosition + 4,
                searchField.yPosition + (searchField.height - 8) / 2,
                Ui.TEXT_MUTED);
        }
        // The grid needs a ground of its own; against the bare panel the icons read as scattered rather than listed.
        Ui.list(gridLeft, gridTop, contentRight(), gridBottom());

        Entry hovered = null;
        int rows = rowsVisible();

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int index = (row + scrollRow) * columns + column;
                if (index >= visible.size()) {
                    break;
                }
                int x = gridLeft + 2 + column * CELL;
                int y = gridTop + 2 + row * CELL;

                if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) {
                    drawRect(x, y, x + CELL, y + CELL, Ui.ROW_HOVER);
                    hovered = visible.get(index);
                }
                IconRenderer.draw(specFor(visible.get(index)), x + 2, y + 2);
            }
        }

        if (visible.isEmpty()) {
            this.drawCenteredString(
                this.fontRendererObj,
                EnumChatFormatting.GRAY + I18n.format(emptyMessageKey()),
                this.width / 2,
                gridTop + 8,
                Ui.TEXT);
        }

        if (hovered != null) {
            this.drawCenteredString(
                this.fontRendererObj,
                Ui.fit(hoverLabel(hovered), contentWidth()),
                this.width / 2,
                gridBottom() + Ui.GAP,
                0xFFFFFF80);
        }
    }

    /** The item in the player's hand, as an icon, or null for an empty hand. */
    private IconSpec heldItem() {
        ItemStack stack = heldStack();
        return stack.isEmpty() ? null : IconSpec.item(GameItems.idOf(stack), 0);
    }

    private ItemStack heldStack() {
        if (this.mc == null || this.mc.player == null) {
            return ItemStack.EMPTY;
        }
        return this.mc.player.getMainHandItem();
    }

    /** Guarded like every other display name here: it is the item's own code, and it can throw. */
    private String heldName() {
        return GameItems.label(heldStack());
    }

    @Override
    protected void drawOverlay(int mouseX, int mouseY, float partialTicks) {
        for (Object raw : this.buttonList) {
            GuiButton button = (GuiButton) raw;
            if (button.id != ID_COLOR) {
                continue;
            }
            int swatchTop = button.yPosition + 4;
            boolean inherited = color.trim()
                .isEmpty();

            // An inherited tint still has a colour - the profile's, or the config's - so the swatch shows that one
            // rather than a blank, and the label says where it came from.
            int shown = inherited ? IconRenderer.resolveTint(null) : IconSpec.parseRgb(color, 0xFFFFFF);
            Ui.frame(
                button.xPosition + 4,
                swatchTop,
                button.xPosition + 16,
                swatchTop + 12,
                0xFF000000 | shown,
                0xFF000000);

            String label = inherited ? I18n.format("radialmenu.editor.inherit") : color;
            this.fontRendererObj.drawString(
                Ui.fit(label, button.width - 24),
                button.xPosition + 20,
                button.yPosition + (Ui.ROW - 8) / 2,
                button.enabled ? Ui.TEXT : Ui.TEXT_MUTED);
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scrollRow += wheel > 0 ? -1 : 1;
            clampScroll();
        }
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
        int rows = rowsVisible();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int index = (row + scrollRow) * columns + column;
                if (index >= visible.size()) {
                    return;
                }
                int x = gridLeft + 2 + column * CELL;
                int y = gridTop + 2 + row * CELL;
                if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) {
                    callback.onIconPicked(specFor(visible.get(index)));
                    GuiStack.pop();
                    return;
                }
            }
        }
    }

    @Override
    protected boolean handleKey(char typedChar, int keyCode) {
        if (searchField.textboxKeyTyped(typedChar, keyCode)) {
            query = searchField.getText();
            scrollRow = 0;
            refilter();
            return true;
        }
        return false;
    }
}
