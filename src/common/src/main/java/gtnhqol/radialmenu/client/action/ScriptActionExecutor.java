package gtnhqol.radialmenu.client.action;

import gtnhqol.radialmenu.legacy.EnumChatFormatting;
import gtnhqol.radialmenu.legacy.Mc;

import gtnhqol.radialmenu.client.script.ScriptHost;
import gtnhqol.radialmenu.config.RadialMenuConfig;
import gtnhqol.radialmenu.core.action.ActionSpec;
import gtnhqol.radialmenu.core.action.ActionTypes;

/** Starts the Lua script an entry carries. */
public class ScriptActionExecutor implements IActionExecutor {

    @Override
    public String typeId() {
        return ActionTypes.SCRIPT;
    }

    @Override
    public boolean execute(ActionSpec spec) {
        if (!RadialMenuConfig.enableScripts) {
            // Said out loud rather than ignored: a slot that silently does nothing sends the player looking at the
            // script, which is the one place the fault is not.
            Mc.chat(EnumChatFormatting.RED + "Scripts are turned off in the RadialMenu config.");
            return false;
        }
        return ScriptHost.start(spec);
    }
}
