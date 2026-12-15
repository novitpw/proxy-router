package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.ProxyRouter;
import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

import java.util.Optional;
import java.util.function.Consumer;

public final class ServerProxyControls {
    private ServerProxyControls() {}

    public static Button create(EditBox address, Button anchor, int offset, Consumer<Endpoint> open) {
        var button = Button.builder(ProxyText.get("proxy-router.server.open"),
                ignored -> serverEndpoint(address.getValue()).ifPresent(open))
                .bounds(anchor.getX(), anchor.getY() - offset, anchor.getWidth(), 20).build();
        update(button, address.getValue());
        return button;
    }

    public static void update(Button button, String address) {
        var status = statusFor(address, ProxyRouter.config().state());
        button.active = status != null && status.available();
        button.setTooltip(Tooltip.create(status == null ? ProxyText.error("server") : status.description()));
    }

    static Optional<Endpoint> serverEndpoint(String input) {
        if (!ServerAddress.isValidAddress(input)) {
            return Optional.empty();
        }
        var address = ServerAddress.parseString(input);
        try {
            return Optional.of(new Endpoint(address.getHost(), address.getPort()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    static ProxyStatus statusFor(String address, ProxySettings.State settings) {
        return serverEndpoint(address).map(server -> ProxyStatus.forServer(settings, server)).orElse(null);
    }
}
