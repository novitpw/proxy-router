package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import dev.novit.mods.proxyrouter.config.Route;
import dev.novit.mods.proxyrouter.config.RouteChoice;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public record ProxyStatus(Component description, boolean enabled, boolean available) {
    static ProxyStatus forServer(ProxySettings.State settings, Endpoint server) {
        if (!settings.available()) {
            return unavailable();
        }
        var config = settings.config();
        var choice = config.servers().get(server);
        return of(config.routeFor(server).mode(), choice == null ? config.globalChoice() : choice, choice == null);
    }

    public static ProxyStatus global(ProxySettings.State settings) {
        return settings.available() ? of(settings.config().global().mode(), settings.config().globalChoice(), true)
                : unavailable();
    }

    private static ProxyStatus of(Route.Mode mode, RouteChoice choice, boolean global) {
        var source = global ? "proxy-router.status.global" : "proxy-router.status.rule";
        var description = ProxyText.get(source, modeName(mode));
        if (choice instanceof RouteChoice.Profile profile) {
            description.append(" · ").append(profile.name());
        }
        return new ProxyStatus(description, mode != Route.Mode.DIRECT, true);
    }

    public Component globalButtonLabel() {
        if (!available) {
            return ProxyText.get("proxy-router.global.open",
                    ProxyText.get("proxy-router.status.error").withStyle(ChatFormatting.RED));
        }
        var state = enabled
                ? ProxyText.get("proxy-router.status.on").withStyle(ChatFormatting.GREEN)
                : ProxyText.get("proxy-router.status.off").withStyle(ChatFormatting.GRAY);
        return ProxyText.get("proxy-router.global.open", state);
    }

    static Component modeName(Route.Mode mode) {
        return ProxyText.get("proxy-router.mode." + mode.name().toLowerCase(Locale.ROOT));
    }

    private static ProxyStatus unavailable() {
        return new ProxyStatus(ProxyText.get("proxy-router.status.unavailable"), false, false);
    }
}
