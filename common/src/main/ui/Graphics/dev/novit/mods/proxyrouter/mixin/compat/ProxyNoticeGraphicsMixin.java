package dev.novit.mods.proxyrouter.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.novit.mods.proxyrouter.gui.ProxyIcon;
import dev.novit.mods.proxyrouter.gui.ProxyNotice;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TutorialToast.class)
abstract class ProxyNoticeGraphicsMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/toasts/TutorialToast$Icons;render(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
    private void proxyrouter$drawProxyIcon(TutorialToast.Icons icon, GuiGraphics graphics,
            int x, int y, Operation<Void> original) {
        if ((Object) this instanceof ProxyNotice) {
            ProxyIcon.drawToast(graphics::fill, x, y);
        } else {
            original.call(icon, graphics, x, y);
        }
    }
}
