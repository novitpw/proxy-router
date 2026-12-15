package dev.novit.mods.proxyrouter.mixin.compat;

import dev.novit.mods.proxyrouter.gui.ProxyRowIndicator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerSelectionList.OnlineServerEntry.class, ServerSelectionList.NetworkServerEntry.class})
abstract class ServerRowGraphicsMixin extends ServerSelectionList.Entry {
    @Unique private final ProxyRowIndicator proxyrouter$indicator = new ProxyRowIndicator();

    @Inject(method = "renderContent", at = @At("TAIL"))
    private void proxyrouter$drawProxyIcon(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float partialTick, CallbackInfo ci) {
        var tooltip = proxyrouter$indicator.draw(this, graphics::fill, getContentX(), getContentY(), mouseX, mouseY);
        if (tooltip != null && graphics.containsPointInScissor(mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(tooltip, mouseX, mouseY);
        }
    }
}
