package dev.novit.mods.proxyrouter.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.novit.mods.proxyrouter.gui.GlobalProxyButton;
import dev.novit.mods.proxyrouter.gui.ProxyRouteScreen;
import dev.novit.mods.proxyrouter.gui.ProxyRowIndicator;
import dev.novit.mods.proxyrouter.gui.ScreenNavigation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
abstract class JoinMultiplayerScreenMixin extends Screen {
    @Shadow protected ServerSelectionList serverSelectionList;

    @Unique private final GlobalProxyButton proxyrouter$globalProxy = new GlobalProxyButton();

    protected JoinMultiplayerScreenMixin(Component title) {
        super(title);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && serverSelectionList.isMouseOver(event.x(), event.y())) {
            // The icon sits outside the row, so the list's normal hit test misses it.
            for (var entry : serverSelectionList.children()) {
                var server = ProxyRowIndicator.serverAt(entry, entry.getContentX(), entry.getContentY(), event.x(), event.y());
                if (server.isPresent()) {
                    ScreenNavigation.open(minecraft, ProxyRouteScreen.forServer(this, server.get()));
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Redirect(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addTitleHeader(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/Font;)V"))
    private void proxyrouter$addProxyButton(HeaderAndFooterLayout layout, Component title, Font font) {
        layout.setHeaderHeight(54);
        var header = LinearLayout.vertical().spacing(5);
        header.defaultCellSetting().alignHorizontallyCenter();
        header.addChild(new StringWidget(title, font));
        header.addChild(proxyrouter$globalProxy.create(minecraft, this));
        layout.addToHeader(header);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void proxyrouter$refreshGlobalButton(CallbackInfo ci) {
        proxyrouter$globalProxy.refresh();
    }
}
