package dev.novit.mods.proxyrouter.config;

import dev.novit.mods.proxyrouter.config.RouteChoice.Profile;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

public record ProxyConfig(RouteChoice globalChoice, NavigableMap<Endpoint, RouteChoice> servers,
                          NavigableMap<String, Route> profiles) {
    public static final ProxyConfig DEFAULT = new ProxyConfig(Route.DIRECT,
            Collections.emptyNavigableMap(), Collections.emptyNavigableMap());

    public ProxyConfig {
        servers = Collections.unmodifiableNavigableMap(new TreeMap<>(servers));
        profiles = Collections.unmodifiableNavigableMap(new TreeMap<>(profiles));
        profiles.forEach((name, route) -> {
            if (!Profile.validName(name) || route.mode() == Route.Mode.DIRECT) {
                throw new IllegalArgumentException("Invalid proxy profile");
            }
        });
        // Reject dangling references at load time, before any connection can use this snapshot.
        resolve(globalChoice, profiles);
        for (var choice : servers.values()) {
            resolve(choice, profiles);
        }
    }

    private static Route resolve(RouteChoice choice, NavigableMap<String, Route> profiles) {
        if (choice instanceof Profile profile) {
            var route = profiles.get(profile.name());
            if (route == null) {
                throw new IllegalArgumentException("Unknown proxy profile");
            }
            return route;
        }
        return (Route) Objects.requireNonNull(choice);
    }

    public Route global() {
        return resolve(globalChoice, profiles);
    }

    public Route routeFor(Endpoint server) {
        return resolve(servers.getOrDefault(server, globalChoice), profiles);
    }

    public ProxyConfig withGlobal(RouteChoice choice) {
        return new ProxyConfig(choice, servers, profiles);
    }

    public ProxyConfig withServer(Endpoint server, RouteChoice choice) {
        var updated = new TreeMap<>(servers);
        if (choice == null) {
            updated.remove(server);
        } else {
            updated.put(server, choice);
        }
        return new ProxyConfig(globalChoice, updated, profiles);
    }

    public ProxyConfig withProfile(String name, Route route) {
        var updated = new TreeMap<>(profiles);
        updated.put(name, route);
        return new ProxyConfig(globalChoice, servers, updated);
    }

    public ProxyConfig editProfile(Profile previous, String name, Route route) {
        if (previous.name().equals(name)) {
            return withProfile(name, route);
        }
        if (profiles.containsKey(name)) {
            throw new IllegalArgumentException("Duplicate profile name");
        }
        var updated = new TreeMap<>(profiles);
        updated.put(name, route);
        return replaceProfile(previous, new Profile(name), updated);
    }

    public ProxyConfig withoutProfile(Profile profile) {
        // Keep the last working proxy as an inline rule wherever the profile was selected.
        return replaceProfile(profile, profiles.get(profile.name()), new TreeMap<>(profiles));
    }

    private ProxyConfig replaceProfile(Profile profile, RouteChoice replacement, TreeMap<String, Route> updated) {
        updated.remove(profile.name());
        var rules = new TreeMap<>(servers);
        rules.replaceAll((server, choice) -> profile.equals(choice) ? replacement : choice);
        return new ProxyConfig(profile.equals(globalChoice) ? replacement : globalChoice, rules, updated);
    }
}
