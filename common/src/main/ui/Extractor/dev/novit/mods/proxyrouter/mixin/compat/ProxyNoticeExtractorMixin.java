package dev.novit.mods.proxyrouter.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.novit.mods.proxyrouter.gui.ProxyIcon;
import dev.novit.mods.proxyrouter.gui.ProxyNotice;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TutorialToast.class)
abstract class ProxyNoticeExtractorMixin {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/toasts/TutorialToast$Icons;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
    private void proxyrouter$drawProxyIcon(TutorialToast.Icons icon, GuiGraphicsExtractor graphics,
            int x, int y, Operation<Void> original) {
        if ((Object) this instanceof ProxyNotice) {
            ProxyIcon.drawToast(graphics::fill, x, y);
        } else {
            original.call(icon, graphics, x, y);
        }
    }
}
