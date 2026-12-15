package dev.novit.mods.proxyrouter.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProxyConfigStoreTest {
    @TempDir Path directory;

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{} {}", "{'servers':{}}", "{/*comment*/}", "{servers:{}}"})
    void rejectsMalformedSettingsAcrossGsonVersions(String json) throws IOException {
        Files.writeString(directory.resolve("proxy-router.json"), json);
        var store = new ProxyConfigStore(directory);
        store.reload();
        assertFalse(store.state().available());
        assertThrows(IOException.class, () -> store.save(ProxyConfig.DEFAULT));
    }

    @Test
    void savesProxyOptionsAndExplicitDirectOverride() throws IOException {
        var global = new Route(Route.Mode.SOCKS5, Endpoint.proxy("localhost:1080"), "", "",
                Route.DEFAULT_TIMEOUT_MS, Route.Dns.PROXY);
        var http = new Route(Route.Mode.HTTP, Endpoint.proxy("[::1]:8080"), "user", "pass", 8000, Route.Dns.LOCAL);
        var config = ProxyConfig.DEFAULT.withGlobal(global)
                .withServer(Endpoint.server("PLAY.example."), Route.DIRECT)
                .withServer(Endpoint.server("play.example:25570"), http);

        new ProxyConfigStore(directory).save(config);
        var store = new ProxyConfigStore(directory);
        store.reload();

        assertTrue(store.state().available());
        var loaded = store.state().config();
        assertEquals(config, loaded);
        assertEquals(Route.DIRECT, loaded.routeFor(Endpoint.server("play.example:25565")));
        assertEquals(global, loaded.routeFor(Endpoint.server("play.example:25566")));
    }

    @Test
    void missingSettingsUseDefaultsWithoutReadingOtherFiles() throws IOException {
        var other = directory.resolve("other.json");
        var original = """
                {"global":{"mode":"socks5","address":"localhost:1080"}}
                """;
        Files.writeString(other, original);
        var store = new ProxyConfigStore(directory);
        store.reload();

        assertTrue(store.state().available());
        assertEquals(ProxyConfig.DEFAULT, store.state().config());
        var current = directory.resolve("proxy-router.json");
        assertFalse(Files.exists(current));

        store.save(ProxyConfig.DEFAULT);
        assertEquals("{}", Files.readString(current).strip());
        assertEquals(original, Files.readString(other));
    }

    @Test
    void invalidFileBlocksSavingAndKeepsLastSnapshotUntilReload() throws IOException {
        var store = new ProxyConfigStore(directory);
        var config = ProxyConfig.DEFAULT.withServer(Endpoint.server("play.example"), Route.DIRECT);
        store.save(config);
        var current = directory.resolve("proxy-router.json");
        var invalid = """
                {"servers":{"PLAY.example":{"mode":"direct"},"play.example:25565":{"mode":"direct"}}}
                """;
        Files.writeString(current, invalid);
        store.reload();

        assertFalse(store.state().available());
        assertEquals(config, store.state().config());
        assertThrows(IOException.class, () -> store.save(ProxyConfig.DEFAULT));
        assertEquals(invalid, Files.readString(current));

        Files.writeString(current, "{}");
        store.reload();
        assertTrue(store.state().available());
        assertEquals(ProxyConfig.DEFAULT, store.state().config());
    }
}
