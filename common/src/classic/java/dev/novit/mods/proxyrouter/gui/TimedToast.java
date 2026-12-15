package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.network.chat.Component;

abstract class TimedToast extends TutorialToast {
    private final int duration;

    TimedToast(Minecraft minecraft, Component title, Component message, int duration) {
        super(Icons.RECIPE_BOOK, title, message, false);
        this.duration = duration;
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long elapsed) {
        if (elapsed >= duration * toasts.getNotificationDisplayTimeMultiplier()) {
            hide();
        }
        return super.render(graphics, toasts, elapsed);
    }
}
