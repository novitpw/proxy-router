package dev.novit.mods.proxyrouter.mixin;

import dev.novit.mods.proxyrouter.gui.ProxyRouteScreen;
import dev.novit.mods.proxyrouter.gui.ScreenNavigation;
import dev.novit.mods.proxyrouter.gui.ServerProxyControls;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ManageServerScreen.class)
abstract class ManageServerScreenMixin extends Screen {
    @Shadow private EditBox ipEdit;
    @Shadow private EditBox nameEdit;
    @Shadow private Button addButton;

    @Unique private Button proxyrouter$proxyButton;
    @Unique private String proxyrouter$draftName;
    @Unique private String proxyrouter$draftAddress;

    protected ManageServerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void proxyrouter$addProxyButton(CallbackInfo ci) {
        if (proxyrouter$draftAddress != null) {
            nameEdit.setValue(proxyrouter$draftName);
            ipEdit.setValue(proxyrouter$draftAddress);
            proxyrouter$draftName = null;
            proxyrouter$draftAddress = null;
        }
        proxyrouter$proxyButton = addRenderableWidget(ServerProxyControls.create(ipEdit, addButton, 21, server -> {
            proxyrouter$draftName = nameEdit.getValue();
            proxyrouter$draftAddress = ipEdit.getValue();
            ScreenNavigation.open(minecraft, ProxyRouteScreen.forServer(this, server));
        }));
    }

    @Inject(method = "updateAddButtonStatus", at = @At("TAIL"))
    private void proxyrouter$addressChanged(CallbackInfo ci) {
        if (proxyrouter$proxyButton != null) {
            ServerProxyControls.update(proxyrouter$proxyButton, ipEdit.getValue());
        }
    }
}
