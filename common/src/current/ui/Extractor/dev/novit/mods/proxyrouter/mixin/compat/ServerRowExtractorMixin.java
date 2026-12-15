package dev.novit.mods.proxyrouter.mixin.compat;

import dev.novit.mods.proxyrouter.gui.ProxyRowIndicator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerSelectionList.OnlineServerEntry.class, ServerSelectionList.NetworkServerEntry.class})
abstract class ServerRowExtractorMixin extends ServerSelectionList.Entry {
    @Unique private final ProxyRowIndicator proxyrouter$indicator = new ProxyRowIndicator();

    // Minecraft 26.4 removed the mouse coordinates from extractContent.
    @Group(name = "proxyrouter_draw", min = 1, max = 1)
    @Inject(method = "extractContent(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZF)V", at = @At("TAIL"), require = 0)
    private void proxyrouter$drawWithMouse(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            boolean hovered, float partialTick, CallbackInfo ci) {
        proxyrouter$drawProxyIcon(graphics, mouseX, mouseY);
    }

    @Group(name = "proxyrouter_draw")
    @Inject(method = "extractContent(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Z)V", at = @At("TAIL"), require = 0)
    private void proxyrouter$drawWithContext(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        var window = client.getWindow();
        proxyrouter$drawProxyIcon(graphics, (int) client.mouseHandler.getScaledXPos(window),
                (int) client.mouseHandler.getScaledYPos(window));
    }

    @Unique
    private void proxyrouter$drawProxyIcon(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        var tooltip = proxyrouter$indicator.draw(this, graphics::fill, getContentX(), getContentY(), mouseX, mouseY);
        if (tooltip != null && graphics.containsPointInScissor(mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(tooltip, mouseX, mouseY);
        }
    }
}
