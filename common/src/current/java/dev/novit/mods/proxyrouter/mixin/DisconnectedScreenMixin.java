package dev.novit.mods.proxyrouter.mixin;

import dev.novit.mods.proxyrouter.gui.ProxyNotice;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisconnectedScreen.class)
abstract class DisconnectedScreenMixin extends Screen {
    @Shadow @Final private DisconnectionDetails details;
    @Unique private boolean proxyrouter$notified;

    protected DisconnectedScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void proxyrouter$notifyTimeout(CallbackInfo ci) {
        if (!proxyrouter$notified
                && details.reason().getContents() instanceof TranslatableContents reason
                && reason.getKey().equals("disconnect.timeout")) {
            proxyrouter$notified = true;
            ProxyNotice.showTimeout(minecraft);
        }
    }
}
