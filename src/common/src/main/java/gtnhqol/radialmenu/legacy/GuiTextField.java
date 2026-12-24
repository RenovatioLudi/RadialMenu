package gtnhqol.radialmenu.legacy;

/** 1.7.10's single line text box, rebuilt on the shims: same look, same keys. */
public class GuiTextField {

    private static final int ENABLED_COLOR = 0xFFE0E0E0;
    private static final int DISABLED_COLOR = 0xFF707070;

    private final FontRenderer font;
    public int xPosition;
    public int yPosition;
    public int width;
    public int height;

    private String text = "";
    private int maxStringLength = 32;
    private int cursorCounter;
    private boolean focused;
    private boolean enabled = true;
    private int scroll;
    private int cursor;
    private int selectionEnd;

    public GuiTextField(FontRenderer font, int x, int y, int width, int height) {
        this.font = font;
        this.xPosition = x;
        this.yPosition = y;
        this.width = width;
        this.height = height;
    }

    public void updateCursorCounter() {
        cursorCounter++;
    }

    public void setText(String value) {
        text = value.length() > maxStringLength ? value.substring(0, maxStringLength) : value;
        setCursorPositionEnd();
    }

    public String getText() {
        return text;
    }

    public String getSelectedText() {
        return text.substring(Math.min(cursor, selectionEnd), Math.max(cursor, selectionEnd));
    }

    public void writeText(String added) {
        String clean = ChatAllowedCharacters.filterAllowedCharacters(added);
        int from = Math.min(cursor, selectionEnd);
        int to = Math.max(cursor, selectionEnd);
        int room = maxStringLength - text.length() - (from - to);
        if (clean.length() > room) clean = clean.substring(0, Math.max(0, room));
        text = text.substring(0, from) + clean + text.substring(to);
        moveCursorBy(from - selectionEnd + clean.length());
    }

    private void deleteFromCursor(int amount) {
        if (text.isEmpty()) return;
        if (selectionEnd != cursor) {
            writeText("");
            return;
        }
        boolean back = amount < 0;
        int from = back ? Math.max(0, cursor + amount) : cursor;
        int to = back ? cursor : Math.min(text.length(), cursor + amount);
        text = text.substring(0, from) + text.substring(to);
        if (back) moveCursorBy(amount);
    }

    private int wordBoundary(boolean back) {
        int i = cursor;
        if (back) {
            while (i > 0 && text.charAt(i - 1) == ' ') i--;
            while (i > 0 && text.charAt(i - 1) != ' ') i--;
        } else {
            int space = text.indexOf(' ', i);
            if (space < 0) return text.length();
            i = space;
            while (i < text.length() && text.charAt(i) == ' ') i++;
        }
        return i;
    }

    public void moveCursorBy(int amount) {
        setCursorPosition(selectionEnd + amount);
    }

    public void setCursorPosition(int position) {
        cursor = Math.max(0, Math.min(text.length(), position));
        setSelectionPos(cursor);
    }

    public void setCursorPositionZero() {
        setCursorPosition(0);
    }

    public void setCursorPositionEnd() {
        setCursorPosition(text.length());
    }

    public int getCursorPosition() {
        return cursor;
    }

    public void setSelectionPos(int position) {
        int length = text.length();
        selectionEnd = Math.max(0, Math.min(length, position));
        scroll = Math.max(0, Math.min(scroll, length));
        int inner = innerWidth();
        String shown = font.trimStringToWidth(text.substring(scroll), inner);
        int end = shown.length() + scroll;
        if (selectionEnd == scroll) scroll -= font.trimStringToWidth(text, inner, true).length();
        if (selectionEnd > end) scroll += selectionEnd - end;
        else if (selectionEnd <= scroll) scroll -= scroll - selectionEnd;
        scroll = Math.max(0, Math.min(scroll, length));
    }

    private int innerWidth() {
        return width - 8;
    }

    public boolean textboxKeyTyped(char typed, int key) {
        if (!focused) return false;
        boolean ctrl = GuiScreen.isCtrlKeyDown();
        boolean shift = GuiScreen.isShiftKeyDown();
        if (ctrl && key == Keyboard.KEY_A) {
            setCursorPositionEnd();
            setSelectionPos(0);
            return true;
        }
        if (ctrl && key == Keyboard.KEY_C) {
            GuiScreen.setClipboardString(getSelectedText());
            return true;
        }
        if (ctrl && key == Keyboard.KEY_V) {
            if (enabled) writeText(GuiScreen.getClipboardString());
            return true;
        }
        if (ctrl && key == Keyboard.KEY_X) {
            GuiScreen.setClipboardString(getSelectedText());
            if (enabled) writeText("");
            return true;
        }
        if (key == Keyboard.KEY_BACK) {
            if (enabled) deleteFromCursor(ctrl ? wordBoundary(true) - cursor : -1);
            return true;
        }
        if (key == Keyboard.KEY_DELETE) {
            if (enabled) deleteFromCursor(ctrl ? wordBoundary(false) - cursor : 1);
            return true;
        }
        if (key == Keyboard.KEY_HOME) {
            if (shift) setSelectionPos(0);
            else setCursorPositionZero();
            return true;
        }
        if (key == Keyboard.KEY_END) {
            if (shift) setSelectionPos(text.length());
            else setCursorPositionEnd();
            return true;
        }
        if (key == Keyboard.KEY_LEFT || key == Keyboard.KEY_RIGHT) {
            boolean back = key == Keyboard.KEY_LEFT;
            if (shift) setSelectionPos(ctrl ? wordBoundary(back) : selectionEnd + (back ? -1 : 1));
            else if (ctrl) setCursorPosition(wordBoundary(back));
            else moveCursorBy(back ? -1 : 1);
            return true;
        }
        if (typed != 0 && ChatAllowedCharacters.isAllowedCharacter(typed)) {
            if (enabled) writeText(Character.toString(typed));
            return true;
        }
        return false;
    }

    public void mouseClicked(int mouseX, int mouseY, int button) {
        boolean inside = mouseX >= xPosition && mouseX < xPosition + width && mouseY >= yPosition
            && mouseY < yPosition + height;
        setFocused(inside);
        if (focused && button == 0) {
            String shown = font.trimStringToWidth(text.substring(scroll), innerWidth());
            setCursorPosition(font.trimStringToWidth(shown, mouseX - xPosition - 4).length() + scroll);
        }
    }

    public void drawTextBox() {
        Gui.drawRect(xPosition - 1, yPosition - 1, xPosition + width + 1, yPosition + height + 1, 0xFFA0A0A0);
        Gui.drawRect(xPosition, yPosition, xPosition + width, yPosition + height, 0xFF000000);
        int color = enabled ? ENABLED_COLOR : DISABLED_COLOR;
        int at = cursor - scroll;
        int selection = selectionEnd - scroll;
        String shown = font.trimStringToWidth(text.substring(scroll), innerWidth());
        boolean cursorShown = at >= 0 && at <= shown.length();
        boolean blink = focused && cursorCounter / 6 % 2 == 0 && cursorShown;
        int left = xPosition + 4;
        int top = yPosition + (height - 8) / 2;
        int x = left;
        if (selection > shown.length()) selection = shown.length();
        if (!shown.isEmpty()) {
            String head = cursorShown ? shown.substring(0, at) : shown;
            x = font.drawStringWithShadow(head, left, top, color);
        }
        boolean middle = cursor < text.length() || text.length() >= maxStringLength;
        int cursorX = x;
        if (!cursorShown) {
            cursorX = at > 0 ? left + width : left;
        } else if (middle) {
            cursorX = x - 1;
            x--;
        }
        if (!shown.isEmpty() && cursorShown && at < shown.length()) {
            font.drawStringWithShadow(shown.substring(at), x, top, color);
        }
        if (blink) {
            if (middle) Gui.drawRect(cursorX, top - 1, cursorX + 1, top + 1 + font.FONT_HEIGHT, 0xFFD0D0D0);
            else font.drawStringWithShadow("_", cursorX, top, color);
        }
        if (selection != at) {
            int end = left + font.getStringWidth(shown.substring(0, Math.max(0, selection)));
            Gui.drawRect(cursorX, top - 1, end - 1, top + 1 + font.FONT_HEIGHT, 0x800000FF);
        }
    }

    public void setMaxStringLength(int length) {
        maxStringLength = length;
        if (text.length() > length) text = text.substring(0, length);
    }

    public void setFocused(boolean value) {
        if (value && !focused) cursorCounter = 0;
        focused = value;
    }

    public boolean isFocused() {
        return focused;
    }

    public void setEnabled(boolean value) {
        enabled = value;
    }
}
