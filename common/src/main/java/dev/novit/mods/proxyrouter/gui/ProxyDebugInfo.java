package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.mixin.ConnectionAccessor;
import dev.novit.mods.proxyrouter.net.ProxyTransport;
import net.minecraft.client.Minecraft;

public record ProxyDebugInfo(String label, String value) {
    public static ProxyDebugInfo active() {
        var listener = Minecraft.getInstance().getConnection();
        if (listener == null) {
            return null;
        }
        var connection = (ConnectionAccessor) listener.getConnection();
        var proxy = ProxyTransport.activeProxy(connection.proxyrouter$getChannel());
        if (proxy != null) {
            var label = ProxyText.get("proxy-router.debug.proxy").getString();
            var value = ProxyStatus.modeName(proxy.mode()).getString() + " " + proxy.address();
            return new ProxyDebugInfo(label, value);
        }
        return null;
    }
}
