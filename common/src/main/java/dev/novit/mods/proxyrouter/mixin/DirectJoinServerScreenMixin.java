package dev.novit.mods.proxyrouter.mixin;

import dev.novit.mods.proxyrouter.gui.ProxyRouteScreen;
import dev.novit.mods.proxyrouter.gui.ScreenNavigation;
import dev.novit.mods.proxyrouter.gui.ServerProxyControls;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DirectJoinServerScreen.class)
abstract class DirectJoinServerScreenMixin extends Screen {
    @Shadow private EditBox ipEdit;
    @Shadow private Button selectButton;
    @Unique private Button proxyrouter$proxyButton;

    protected DirectJoinServerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void proxyrouter$addProxyButton(CallbackInfo ci) {
        proxyrouter$proxyButton = addRenderableWidget(ServerProxyControls.create(ipEdit, selectButton, 24,
                server -> ScreenNavigation.open(minecraft, ProxyRouteScreen.forServer(this, server))));
    }

    @Inject(method = "updateSelectButtonStatus", at = @At("TAIL"))
    private void proxyrouter$addressChanged(CallbackInfo ci) {
        if (proxyrouter$proxyButton != null) {
            ServerProxyControls.update(proxyrouter$proxyButton, ipEdit.getValue());
        }
    }
}
