package com.terraformersmc.modmenu.api;

/** Stands in for Mod Menu's interface while compiling. The jar leaves it out. */
public interface ModMenuApi {

    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> null;
    }
}
