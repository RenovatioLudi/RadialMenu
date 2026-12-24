package gtnhqol.radialmenu.client;

import java.nio.file.Path;

import gtnhqol.radialmenu.client.action.ActionExecutors;
import gtnhqol.radialmenu.client.action.CommandActionExecutor;
import gtnhqol.radialmenu.client.action.KeyActionExecutor;
import gtnhqol.radialmenu.client.action.ProfileSwitchExecutor;
import gtnhqol.radialmenu.client.action.ScriptActionExecutor;
import gtnhqol.radialmenu.client.action.ScriptResumeExecutor;
import gtnhqol.radialmenu.client.action.SequenceExecutor;
import gtnhqol.radialmenu.client.icon.IconResourceReloadHandler;
import gtnhqol.radialmenu.client.input.InputPassthrough;
import gtnhqol.radialmenu.client.input.WheelInputHandler;
import gtnhqol.radialmenu.client.profile.ProfileManager;
import gtnhqol.radialmenu.client.profile.ProfileStorage;
import gtnhqol.radialmenu.config.ConfigFile;
import gtnhqol.radialmenu.client.action.ExtraActionExecutor;
import gtnhqol.radialmenu.client.extra.ItemUse;
import gtnhqol.radialmenu.core.action.ActionTypes;
import gtnhqol.radialmenu.core.action.ExtraActions;

/** What every loader's entry point does, in the order the original did it. */
public final class RadialClient {

    private static final WheelInputHandler WHEEL = new WheelInputHandler();

    private RadialClient() {}

    /** While the mod is constructed. */
    public static void init(Path gameDirectory) {
        ConfigFile.load(gameDirectory);

        // Menus live in the game folder rather than config: they are structured data players copy around.
        ProfileStorage.init(gameDirectory.toFile());

        ActionTypes.registerDefaults();
        ExtraActions.register();
        ActionExecutors.register(new KeyActionExecutor());
        ActionExecutors.register(new ProfileSwitchExecutor());
        ActionExecutors.register(new CommandActionExecutor());
        ActionExecutors.register(new SequenceExecutor());
        ActionExecutors.register(new ScriptActionExecutor());
        // Registered like any other executor, though no profile ever names it: a script's menu entries carry one, and
        // they go through the same queue as everything else.
        ActionExecutors.register(new ScriptResumeExecutor());
        ActionExecutors.register(new ExtraActionExecutor());
    }

    /** Once the game is up. */
    public static void onStarted() {
        ProfileManager.load();
        IconResourceReloadHandler.register();
    }

    /** Before any other mod's handler, at the start and at the end of a client tick. */
    public static void beforeTickHandlers() {
        WheelInputHandler.beginTickPhase();
    }

    /** After every other mod's handler at the start of a client tick. */
    public static void afterStartHandlers() {
        WheelInputHandler.endTickPhase(true);
        WHEEL.onClientTick();
        ItemUse.onClientTick();
        InputPassthrough.onClientTick();
    }

    /** After every other mod's handler at the end of a client tick. */
    public static void afterEndHandlers() {
        WheelInputHandler.endTickPhase(false);
    }
}
