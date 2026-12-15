package dev.novit.mods.proxyrouter.net;

import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxyConfig;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import dev.novit.mods.proxyrouter.config.Route;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionRoutesTest {
    private final ConnectionRoutes routes = new ConnectionRoutes();
    private final ServerAddress server = ServerAddress.parseString("play.example.");
    private final Route proxy = new Route(Route.Mode.SOCKS5, Endpoint.proxy("localhost:1080"),
            "", "", Route.DEFAULT_TIMEOUT_MS, Route.Dns.PROXY);

    @Test
    void proxyDnsKeepsIndependentRoutesForEqualDestinations() {
        var http = new Route(Route.Mode.HTTP, Endpoint.proxy("localhost:8080"),
                "", "", Route.DEFAULT_TIMEOUT_MS, Route.Dns.PROXY);
        var first = routes.resolve(settings(proxy), server, () -> fail("Local DNS"), address -> true)
                .orElseThrow().asInetSocketAddress();
        var second = routes.resolve(settings(http), server, () -> fail("Local DNS"), address -> true)
                .orElseThrow().asInetSocketAddress();

        assertTrue(first.isUnresolved());
        assertEquals("play.example", first.getHostString());
        assertEquals(first, second);
        assertEquals(proxy, routes.routeFor(first));
        assertEquals(http, routes.routeFor(second));
    }

    @Test
    void localDnsKeepsVanillaResultAndAttachesProxyOnlyToThatSocket() {
        var local = new Route(Route.Mode.HTTP, proxy.proxy(), "", "", 8000, Route.Dns.LOCAL);
        var socket = new InetSocketAddress(InetAddress.getLoopbackAddress(), 25570);
        var resolved = ResolvedServerAddress.from(socket);

        var result = routes.resolve(settings(local), server, () -> Optional.of(resolved), address -> fail());
        assertSame(resolved, result.orElseThrow());
        assertEquals(local, routes.routeFor(socket));
        assertEquals(Route.DIRECT, routes.routeFor(new InetSocketAddress(socket.getAddress(), socket.getPort())));
    }

    @Test
    void directOverrideUsesVanillaResolutionDespiteGlobalProxy() {
        var config = ProxyConfig.DEFAULT.withGlobal(proxy).withServer(Endpoint.server("play.example"), Route.DIRECT);
        var socket = new InetSocketAddress(InetAddress.getLoopbackAddress(), 25565);
        var resolved = ResolvedServerAddress.from(socket);

        var result = routes.resolve(new ProxySettings.State(config, true), server,
                () -> Optional.of(resolved), address -> fail());
        assertSame(resolved, result.orElseThrow());
        assertEquals(Route.DIRECT, routes.routeFor(socket));
    }

    @Test
    void unavailableSettingsAndBlockedAddressesNeverFallBackToDirect() {
        var unavailable = new ProxySettings.State(ProxyConfig.DEFAULT, false);
        assertTrue(routes.resolve(unavailable, server, () -> fail(), address -> fail()).isEmpty());
        assertTrue(routes.resolve(settings(proxy), server, () -> fail(), address -> false).isEmpty());
        assertTrue(routes.resolve(settings(proxy), server, () -> fail(), address -> address == server).isEmpty());
    }

    private ProxySettings.State settings(Route route) {
        return new ProxySettings.State(ProxyConfig.DEFAULT.withGlobal(route), true);
    }
}
