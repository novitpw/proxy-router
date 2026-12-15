package dev.novit.mods.proxyrouter.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.novit.mods.proxyrouter.gui.ProxyIcon;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerSelectionList.class)
abstract class ServerSelectionListMixin {
    @ModifyReturnValue(method = "getRowWidth", at = @At("RETURN"))
    private int proxyrouter$leaveRoomForProxyIcon(int width) {
        int listWidth = ((ServerSelectionList) (Object) this).getWidth();
        return Math.min(width, Math.max(1, listWidth - 2 * ProxyIcon.ROW_INSET));
    }
}
