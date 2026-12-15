package dev.novit.mods.proxyrouter.config;

import java.io.IOException;

public interface ProxySettings {
    State state();

    void reload();

    void save(ProxyConfig config) throws IOException;

    // An unreadable file leaves the last snapshot intact, but disables connections and saves.
    record State(ProxyConfig config, boolean available) {}
}
