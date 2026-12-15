package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.network.chat.Component;

abstract class TimedToast extends TutorialToast {
    TimedToast(Minecraft minecraft, Component title, Component message, int duration) {
        super(minecraft.font, Icons.RECIPE_BOOK, title, message, false, duration);
    }
}
