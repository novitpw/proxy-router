package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.ProxyRouter;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class GlobalProxyButton {
    private Button button;
    private ProxySettings.State lastState;

    public Button create(Minecraft minecraft, Screen parent) {
        button = Button.builder(Component.empty(),
                ignored -> ScreenNavigation.open(minecraft, ProxyRouteScreen.forGlobal(parent))).width(128).build();
        lastState = null;
        refresh();
        return button;
    }

    public void refresh() {
        var state = ProxyRouter.config().state();
        if (button != null && state != lastState) {
            var status = ProxyStatus.global(state);
            button.setMessage(status.globalButtonLabel());
            button.setTooltip(Tooltip.create(status.description()));
            lastState = state;
        }
    }
}
