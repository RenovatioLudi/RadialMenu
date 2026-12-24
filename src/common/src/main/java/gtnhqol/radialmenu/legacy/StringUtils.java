package gtnhqol.radialmenu.legacy;

public final class StringUtils {

    private StringUtils() {}

    public static String stripControlCodes(String text) {
        return net.minecraft.util.StringUtil.stripColor(text);
    }
}
