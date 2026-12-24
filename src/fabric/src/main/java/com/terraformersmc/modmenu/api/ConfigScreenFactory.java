package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/** Stands in for Mod Menu's interface while compiling. The jar leaves it out. */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {

    S create(Screen parent);
}
