package dev.novit.mods.proxyrouter.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.novit.mods.proxyrouter.gui.ProxyNotice;
import dev.novit.mods.proxyrouter.net.ProxyTransport;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(targets = "net.minecraft.client.gui.screens.ConnectScreen$1")
abstract class ServerConnectorMixin {
    @WrapOperation(method = "run", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;execute(Ljava/lang/Runnable;)V"),
            slice = @Slice(from = @At(value = "INVOKE", remap = false,
                    target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Throwable;)V")))
    private void proxyrouter$notifyTimeout(Minecraft minecraft, Runnable disconnect, Operation<Void> original,
            @Local(ordinal = 0) Exception failure) {
        if (ProxyTransport.timedOut(failure)) {
            Runnable notify = () -> {
                disconnect.run();
                ProxyNotice.showTimeout(minecraft);
            };
            original.call(minecraft, notify);
        } else {
            original.call(minecraft, disconnect);
        }
    }
}
