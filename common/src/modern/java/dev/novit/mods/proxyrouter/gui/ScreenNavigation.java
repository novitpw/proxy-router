package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenNavigation {
    private ScreenNavigation() {}

    public static void open(Minecraft minecraft, Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    static ToastManager toasts(Minecraft minecraft) {
        return minecraft.gui.toastManager();
    }
}
