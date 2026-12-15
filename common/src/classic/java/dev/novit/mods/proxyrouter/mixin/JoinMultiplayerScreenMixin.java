package dev.novit.mods.proxyrouter.mixin;

import dev.novit.mods.proxyrouter.gui.GlobalProxyButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
abstract class JoinMultiplayerScreenMixin extends Screen {
    @Shadow protected ServerSelectionList serverSelectionList;

    @Unique private final GlobalProxyButton proxyrouter$globalProxy = new GlobalProxyButton();

    protected JoinMultiplayerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void proxyrouter$addProxyButton(CallbackInfo ci) {
        // Leave the vanilla title and 64-pixel footer in place, including after a resize.
        serverSelectionList.setRectangle(width, height - 54 - 64, 0, 54);
        var button = proxyrouter$globalProxy.create(minecraft, this);
        button.setPosition((width - button.getWidth()) / 2, 31);
        addRenderableWidget(button);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void proxyrouter$refreshGlobalButton(CallbackInfo ci) {
        proxyrouter$globalProxy.refresh();
    }
}
