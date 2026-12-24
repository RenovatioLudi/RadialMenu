package gtnhqol.radialmenu.client.command;

import com.mojang.brigadier.suggestion.SuggestionProvider;
//#if >=26.4
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;

import net.minecraft.commands.suggestions.SerializableCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
//#endif
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import gtnhqol.radialmenu.client.gui.GuiStack;
import gtnhqol.radialmenu.client.gui.editor.GuiProfileManager;
import gtnhqol.radialmenu.client.profile.ProfileManager;
import gtnhqol.radialmenu.client.profile.ProfileStorage;
import gtnhqol.radialmenu.legacy.EnumChatFormatting;
import gtnhqol.radialmenu.legacy.Mc;

/**
 * Client-side {@code /radialmenu}.
 *
 * <p>
 * Registered as a client command, so it never reaches the server and works on any server, modded or not. It is also
 * the entry point that costs no keybinding - the point of the mod being to stop spending keys.
 */
public final class CommandRadialMenu {

    private static final String USAGE = "/radialmenu <edit|profile|profiles|reload>";

    private CommandRadialMenu() {}

    /** The command for a loader's client dispatcher, whatever that dispatcher's source type is. */
    public static <S> LiteralArgumentBuilder<S> command() {
        return LiteralArgumentBuilder.<S>literal("radialmenu")
            .executes(context -> {
                run(new String[0]);
                return 1;
            })
            .then(
                RequiredArgumentBuilder.<S, String>argument("args", StringArgumentType.greedyString())
                    .suggests(CommandRadialMenu.<S>suggestions())
                    .executes(context -> {
                        run(StringArgumentType.getString(context, "args")
                            .trim()
                            .split(" +"));
                        return 1;
                    }));
    }

    //#if >=26.4
    /**
     * 26.4 only takes suggestion providers of its own kind, and NeoForge drops the connection over any other. The type
     * must not be {@code AskServer.TYPE}: NeoForge would then call this with its own command source, which the wrapper
     * refuses. A client command is never sent over the network, so the type is not registered anywhere.
     */
    private static <S> SuggestionProvider<S> suggestions() {
        SerializableCustomSuggestion suggestion = new SerializableCustomSuggestion() {

            @Override
            public CompletableFuture<Suggestions> generate(CommandContext<? extends SuggestionContext> context,
                SuggestionsBuilder builder) {
                return suggest(builder).buildFuture();
            }

            @Override
            public SerializableCustomSuggestion.Type<? extends SerializableCustomSuggestion> type() {
                return SerializableCustomSuggestion.singletonType(this);
            }
        };
        return suggestion.<S>toBrigadier();
    }
    //#else
    private static <S> SuggestionProvider<S> suggestions() {
        return (context, builder) -> suggest(builder).buildFuture();
    }
    //#endif

    private static void run(String[] args) {
        if (args.length == 0) {
            reply(USAGE);
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if ("edit".equals(sub)) {
            // Deferred by a tick: opening a screen from here would be undone by the chat screen closing afterwards.
            GuiStack.requestOpen(new GuiProfileManager());
            return;
        }

        if ("profiles".equals(sub)) {
            List<String> names = ProfileStorage.listProfileNames();
            reply("Profiles: " + (names.isEmpty() ? "-" : String.join(", ", names)));
            reply("Active: " + ProfileManager.activeName());
            return;
        }

        if ("profile".equals(sub)) {
            if (args.length < 2) {
                reply("Active profile: " + ProfileManager.activeName());
                return;
            }
            String target = args[1];
            if (ProfileManager.switchTo(target)) {
                reply("Switched to profile " + target);
            } else {
                replyError("No profile named " + target);
            }
            return;
        }

        if ("reload".equals(sub)) {
            ProfileManager.load();
            reply("Reloaded profiles from disk");
            return;
        }

        reply(USAGE);
    }

    /** Completes the word under the cursor, as the original's tab completion does. */
    private static SuggestionsBuilder suggest(SuggestionsBuilder builder) {
        String typed = builder.getRemaining();
        int space = typed.lastIndexOf(' ');
        List<String> words = new ArrayList<>();
        if (space < 0) {
            words.add("edit");
            words.add("profile");
            words.add("profiles");
            words.add("reload");
        } else if (typed.substring(0, space)
            .trim()
            .equalsIgnoreCase("profile")) {
                words.addAll(ProfileStorage.listProfileNames());
            }
        SuggestionsBuilder word = builder.createOffset(builder.getStart() + space + 1);
        String start = word.getRemaining()
            .toLowerCase(Locale.ROOT);
        for (String candidate : words) {
            if (candidate.toLowerCase(Locale.ROOT)
                .startsWith(start)) {
                word.suggest(candidate);
            }
        }
        return word;
    }

    private static void reply(String message) {
        Mc.chat(EnumChatFormatting.GRAY + "[RadialMenu] " + message);
    }

    private static void replyError(String message) {
        Mc.chat(EnumChatFormatting.RED + "[RadialMenu] " + message);
    }
}
