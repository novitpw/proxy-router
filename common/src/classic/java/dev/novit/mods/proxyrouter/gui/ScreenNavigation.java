package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenNavigation {
    private ScreenNavigation() {}

    public static void open(Minecraft minecraft, Screen screen) {
        minecraft.setScreen(screen);
    }

    static ToastComponent toasts(Minecraft minecraft) {
        return minecraft.getToasts();
    }
}
