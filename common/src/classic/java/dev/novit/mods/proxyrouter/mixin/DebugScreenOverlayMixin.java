package dev.novit.mods.proxyrouter.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.novit.mods.proxyrouter.gui.ProxyDebugInfo;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {
    @ModifyReturnValue(method = "getGameInformation", at = @At("RETURN"))
    private List<String> proxyrouter$showActiveProxy(List<String> lines) {
        var proxy = ProxyDebugInfo.active();
        if (proxy != null) {
            // In both vanilla layouts the third line shows the server and packet counters.
            lines.add(Math.min(3, lines.size()), proxy.label() + ": " + proxy.value());
        }
        return lines;
    }
}
