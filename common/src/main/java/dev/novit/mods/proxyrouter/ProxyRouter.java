package dev.novit.mods.proxyrouter;

import dev.novit.mods.proxyrouter.config.ProxyConfigStore;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import dev.novit.mods.proxyrouter.net.ConnectionRoutes;

import java.nio.file.Path;
import java.util.Objects;

public final class ProxyRouter {
    public static final String MOD_ID = "proxy-router";

    private static final ConnectionRoutes ROUTES = new ConnectionRoutes();
    private static volatile ProxySettings config;

    private ProxyRouter() {}

    public static void initialize(Path configDirectory) {
        var store = new ProxyConfigStore(configDirectory);
        store.reload();
        config = store;
    }

    public static ConnectionRoutes routes() {
        return ROUTES;
    }

    public static ProxySettings config() {
        return Objects.requireNonNull(config, "Proxy Router has not been initialized");
    }
}
