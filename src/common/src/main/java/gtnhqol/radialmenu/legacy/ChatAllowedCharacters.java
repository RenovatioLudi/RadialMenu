package gtnhqol.radialmenu.legacy;

public final class ChatAllowedCharacters {

    private ChatAllowedCharacters() {}

    public static boolean isAllowedCharacter(char c) {
        return c != 167 && c >= ' ' && c != 127;
    }

    /** The text with every character a text box would refuse taken out. */
    public static String filterAllowedCharacters(String text) {
        StringBuilder kept = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (isAllowedCharacter(text.charAt(i))) kept.append(text.charAt(i));
        }
        return kept.toString();
    }
}
