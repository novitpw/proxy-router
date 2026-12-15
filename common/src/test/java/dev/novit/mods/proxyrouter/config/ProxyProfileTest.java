package dev.novit.mods.proxyrouter.config;

import dev.novit.mods.proxyrouter.config.RouteChoice.Profile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProxyProfileTest {
    private final Endpoint server = Endpoint.server("play.example");
    private final Endpoint other = Endpoint.server("other.example");
    private final Profile profile = new Profile("Дом");
    private final Route socks = new Route(Route.Mode.SOCKS5, Endpoint.proxy("localhost:1080"),
            "user", "secret", 5000, Route.Dns.LOCAL);
    private final Route http = new Route(Route.Mode.HTTP, Endpoint.proxy("[::1]:8080"),
            "", "", Route.DEFAULT_TIMEOUT_MS, Route.Dns.PROXY);

    @Test
    void persistsReferencesAndUnusedProfilesWithoutDuplicatingCredentials(@TempDir Path directory) throws IOException {
        var config = ProxyConfig.DEFAULT.withProfile(profile.name(), socks).withProfile("Backup", http)
                .withGlobal(profile).withServer(server, profile).withServer(other, Route.DIRECT);
        new ProxyConfigStore(directory).save(config);
        var json = Files.readString(directory.resolve("proxy-router.json"));
        assertTrue(json.contains("secret"));
        assertEquals(json.indexOf("secret"), json.lastIndexOf("secret"));

        var store = new ProxyConfigStore(directory);
        store.reload();
        assertTrue(store.state().available());
        assertEquals(config, store.state().config());
        var changed = store.state().config().withGlobal(Route.DIRECT);
        assertEquals(socks, changed.routeFor(server));
        assertEquals(Route.DIRECT, changed.routeFor(other));
        assertEquals(Route.DIRECT, changed.routeFor(Endpoint.server("new.example")));
    }

    @Test
    void editingRenamingAndDeletingPreserveExplicitOverrides() {
        var config = ProxyConfig.DEFAULT.withProfile(profile.name(), socks)
                .withGlobal(profile).withServer(server, profile).withServer(other, socks);
        var renamed = config.editProfile(profile, "Office", http);
        assertEquals(http, renamed.global());
        assertEquals(http, renamed.routeFor(server));
        assertEquals(http, renamed.routeFor(Endpoint.server("new.example")));
        assertEquals(socks, renamed.routeFor(other));
        assertFalse(renamed.profiles().containsKey(profile.name()));
        assertEquals(socks, config.global());

        var removed = renamed.withoutProfile(new Profile("Office"));
        assertEquals(ProxyConfig.DEFAULT.withGlobal(http).withServer(server, http).withServer(other, socks), removed);
        assertEquals(removed, ProxyConfigJson.decode(ProxyConfigJson.encode(removed)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"global\":{\"profile\":\"missing\"}}",
            "{\"servers\":{\"play.example\":{\"profile\":\"missing\"}}}",
            "{\"profiles\":{\"a\":{\"mode\":\"direct\"}}}",
            "{\"profiles\":{\"a\":{\"profile\":\"a\"}}}",
            "{\"profiles\":{\"  \":{\"mode\":\"http\",\"address\":\"localhost:80\"}}}",
            "{\"profiles\":{\"a\":{\"mode\":\"http\",\"address\":\"localhost:80\"}},\"global\":{\"profile\":\"a\",\"mode\":\"direct\"}}"
    })
    void rejectsInvalidProfilesAndAmbiguousRules(String json) {
        assertThrows(IllegalArgumentException.class, () -> ProxyConfigJson.decode(json));
    }
}
