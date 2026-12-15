package dev.novit.mods.proxyrouter.mixin.compat;

import dev.novit.mods.proxyrouter.gui.ProxyRouteScreen;
import dev.novit.mods.proxyrouter.gui.ProxyRowIndicator;
import dev.novit.mods.proxyrouter.gui.ScreenNavigation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mixin(ServerSelectionList.class)
abstract class ServerRowGraphicsMixin extends ObjectSelectionList<ServerSelectionList.Entry> {
    @Shadow @Final private JoinMultiplayerScreen screen;
    @Unique private final Map<ServerSelectionList.Entry, ProxyRowIndicator> proxyrouter$icons = new WeakHashMap<>();

    protected ServerRowGraphicsMixin(Minecraft minecraft, int width, int height, int y, int itemHeight) {
        super(minecraft, width, height, y, itemHeight);
    }

    // In 1.20.4 only the list knows where each row is on screen.
    @Override
    protected void renderItem(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
            int index, int x, int y, int width, int height) {
        super.renderItem(graphics, mouseX, mouseY, partialTick, index, x, y, width, height);
        var entry = getEntry(index);
        var indicator = proxyrouter$icons.computeIfAbsent(entry, ignored -> new ProxyRowIndicator());
        var tooltip = indicator.draw(entry, graphics::fill, x, y, mouseX, mouseY);
        if (tooltip != null && isMouseOver(mouseX, mouseY)) {
            screen.setToolTip(List.of(tooltip));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isMouseOver(mouseX, mouseY)) {
            for (int i = 0; i < children().size(); i++) {
                var server = ProxyRowIndicator.serverAt(getEntry(i), getRowLeft(), getRowTop(i), mouseX, mouseY);
                if (server.isPresent()) {
                    ScreenNavigation.open(minecraft, ProxyRouteScreen.forServer(screen, server.get()));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
