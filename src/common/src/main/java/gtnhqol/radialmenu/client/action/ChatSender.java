package gtnhqol.radialmenu.client.action;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;

import gtnhqol.radialmenu.RadialMenu;
import gtnhqol.radialmenu.core.action.Placeholders;

/**
 * Sends a chat line or slash command as the player.
 *
 * <p>
 * Goes through the ordinary chat path, which is what keeps the mod client-only: the server sees exactly what it would
 * have seen had the player typed it, so nothing needs installing server-side and nothing works that the player could
 * not have done by hand. Client commands, this mod's own included, are picked out by the loader on the way.
 */
public final class ChatSender {

    /** The longest line a server accepts; a longer one gets the player disconnected. */
    private static final int MAX_LINE = 256;

    private ChatSender() {}

    public static void send(String rawText) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        String text = typeable(Placeholders.apply(rawText, context(mc.player)))
            .trim();
        if (text.length() > MAX_LINE) {
            text = text.substring(0, MAX_LINE);
        }
        if (text.isEmpty()) {
            return;
        }

        if (text.startsWith("/")) {
            if (text.length() > 1) {
                mc.player.connection.sendCommand(text.substring(1));
            }
        } else {
            mc.player.connection.sendChat(text);
        }
        RadialMenu.LOGGER.debug("Sent: {}", text);
    }

    /** Only what a player can type: a server disconnects whoever sends a section sign or a control character. */
    static String typeable(String text) {
        StringBuilder kept = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\t') {
                kept.append(' ');
            } else if (c >= ' ' && c != 127 && c != '\u00a7') {
                kept.append(c);
            }
        }
        return kept.toString();
    }

    /** Values available to {@code {name}} placeholders. */
    public static Map<String, String> context(LocalPlayer player) {
        Map<String, String> values = new HashMap<>();
        values.put(Placeholders.PLAYER, player.getName()
            .getString());
        values.put(Placeholders.DIMENSION, dimension(player.level()));
        values.put(Placeholders.X, Integer.toString((int) Math.floor(player.getX())));
        values.put(Placeholders.Y, Integer.toString((int) Math.floor(player.getY())));
        values.put(Placeholders.Z, Integer.toString((int) Math.floor(player.getZ())));
        return values;
    }

    /** The original's numbers for the three dimensions it knows, and the name of any other. */
    public static String dimension(Level level) {
        if (level.dimension() == Level.OVERWORLD) {
            return "0";
        }
        if (level.dimension() == Level.NETHER) {
            return "-1";
        }
        if (level.dimension() == Level.END) {
            return "1";
        }
        //#if <=1.21.1
        return level.dimension()
            .location()
            .toString();
        //#else
        return level.dimension()
            .identifier()
            .toString();
        //#endif
    }
}
