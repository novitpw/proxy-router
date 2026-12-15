package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.ProxyRouter;
import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import dev.novit.mods.proxyrouter.mixin.LanServerEntryAccessor;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.network.chat.Component;

import java.util.Optional;

public final class ProxyRowIndicator {
    private String address;
    private ProxySettings.State settings;
    private ProxyStatus activeStatus;

    public static Optional<Endpoint> serverAt(ServerSelectionList.Entry entry, int rowX, int rowY,
            double mouseX, double mouseY) {
        if (!ProxyIcon.contains(rowX - ProxyIcon.ROW_INSET, rowY, mouseX, mouseY)) {
            return Optional.empty();
        }
        var address = addressOf(entry);
        if (address == null) {
            return Optional.empty();
        }
        var settings = ProxyRouter.config().state();
        return ServerProxyControls.serverEndpoint(address)
                .filter(server -> ProxyStatus.forServer(settings, server).enabled());
    }

    private static String addressOf(ServerSelectionList.Entry entry) {
        if (entry instanceof ServerSelectionList.OnlineServerEntry online) {
            return online.getServerData().ip;
        }
        if (entry instanceof LanServerEntryAccessor lan) {
            return lan.proxyrouter$getLanServer().getAddress();
        }
        return null;
    }

    public Component draw(ServerSelectionList.Entry entry, ProxyIcon.Pixels pixels, int rowX, int y,
            int mouseX, int mouseY) {
        var address = addressOf(entry);
        var status = address == null ? null : activeFor(address);
        if (status == null) {
            return null;
        }
        int x = rowX - ProxyIcon.ROW_INSET;
        ProxyIcon.draw(pixels, x, y, 1);
        if (!ProxyIcon.contains(x, y, mouseX, mouseY)) {
            return null;
        }
        return ProxyText.get("proxy-router.indicator.tooltip", status.description());
    }

    private ProxyStatus activeFor(String currentAddress) {
        var currentSettings = ProxyRouter.config().state();
        if (currentSettings != settings || !currentAddress.equals(address)) {
            var status = ServerProxyControls.statusFor(currentAddress, currentSettings);
            activeStatus = status != null && status.enabled() ? status : null;
            settings = currentSettings;
            address = currentAddress;
        }
        return activeStatus;
    }
}
