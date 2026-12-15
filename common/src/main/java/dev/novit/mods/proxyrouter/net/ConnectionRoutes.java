package dev.novit.mods.proxyrouter.net;

import com.google.common.collect.MapMaker;
import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxySettings;
import dev.novit.mods.proxyrouter.config.Route;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

import java.net.InetSocketAddress;
import java.util.Optional;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class ConnectionRoutes {
    // Weak keys compare by identity, so concurrent attempts to the same host can use different routes.
    private final ConcurrentMap<InetSocketAddress, Route> routes = new MapMaker().weakKeys().makeMap();

    public Route routeFor(InetSocketAddress destination) {
        return routes.getOrDefault(destination, Route.DIRECT);
    }

    public Optional<ResolvedServerAddress> resolve(ProxySettings.State settings, ServerAddress address,
            Supplier<Optional<ResolvedServerAddress>> vanilla, Predicate<ServerAddress> allowed) {
        if (!settings.available()) {
            return Optional.empty();
        }
        Endpoint server;
        try {
            server = new Endpoint(address.getHost(), address.getPort());
        } catch (IllegalArgumentException e) {
            return settings.config().global().mode() == Route.Mode.DIRECT ? vanilla.get() : Optional.empty();
        }

        var route = settings.config().routeFor(server);
        if (route.mode() == Route.Mode.DIRECT) {
            return vanilla.get();
        }
        if (route.dns() == Route.Dns.LOCAL) {
            return vanilla.get().map(resolved -> remember(resolved, route));
        }
        var normalized = ServerAddress.parseString(server.toString());
        if (!allowed.test(address) || !allowed.test(normalized)) {
            return Optional.empty();
        }
        var destination = InetSocketAddress.createUnresolved(server.host(), server.port());
        return Optional.of(remember(new RemoteDestination(destination, server.host()), route));
    }

    private ResolvedServerAddress remember(ResolvedServerAddress resolved, Route route) {
        routes.put(resolved.asInetSocketAddress(), route);
        return resolved;
    }

    private record RemoteDestination(InetSocketAddress asInetSocketAddress, String getHostName)
            implements ResolvedServerAddress {
        @Override
        public String getHostIp() {
            return getHostName;
        }

        @Override
        public int getPort() {
            return asInetSocketAddress.getPort();
        }
    }
}
