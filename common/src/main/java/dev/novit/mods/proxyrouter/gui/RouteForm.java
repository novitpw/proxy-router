package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxyConfig;
import dev.novit.mods.proxyrouter.config.Route;
import dev.novit.mods.proxyrouter.config.RouteChoice;
import dev.novit.mods.proxyrouter.config.RouteChoice.Profile;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

final class RouteForm {
    private static final List<Optional<Route.Mode>> GLOBAL_MODES =
            Arrays.stream(Route.Mode.values()).map(Optional::of).toList();
    private static final List<Optional<Route.Mode>> SERVER_MODES =
            Stream.concat(Stream.of(Optional.<Route.Mode>empty()), GLOBAL_MODES.stream()).toList();
    private static final List<Optional<Route.Mode>> PROFILE_MODES =
            List.of(Optional.of(Route.Mode.SOCKS5), Optional.of(Route.Mode.HTTP));

    private final Endpoint server;
    final Profile editedProfile;
    // Only the profile editor has a name field. A new profile starts with an empty name.
    String profileName;
    private Profile selectedProfile;
    // An empty selection inherits the global route. DIRECT explicitly overrides it.
    Optional<Route.Mode> mode;
    String proxy;
    String username;
    String password;
    String timeout;
    Route.Dns dns;

    RouteForm(ProxyConfig config, Endpoint server) {
        this.server = server;
        this.editedProfile = null;
        var existing = server == null ? config.globalChoice() : config.servers().get(server);
        if (existing instanceof Profile profile) {
            selectProfile(config, profile);
        } else {
            load(existing == null ? Route.DIRECT : (Route) existing);
            if (existing == null) {
                mode = Optional.empty();
            }
        }
    }

    RouteForm(ProxyConfig config, Profile profile, RouteForm source) {
        server = null;
        editedProfile = profile;
        profileName = profile == null ? "" : profile.name();
        if (profile != null) {
            load(config.profiles().get(profile.name()));
        } else if (source.usesProxy() && source.selectedProfile == null) {
            // Only copy fields the user can see in the manual settings.
            mode = source.mode;
            proxy = source.proxy;
            username = source.username;
            password = source.password;
            timeout = source.timeout;
            dns = source.dns;
        } else {
            load(Route.DIRECT);
            mode = Optional.of(Route.Mode.SOCKS5);
        }
    }

    private void load(Route route) {
        mode = Optional.of(route.mode());
        proxy = route.proxy() == null ? "" : route.proxy().toString();
        username = route.username();
        password = route.password();
        timeout = Integer.toString(route.timeoutMs());
        dns = route.dns();
    }

    Profile selectedProfile() {
        return selectedProfile;
    }

    void selectProfile(ProxyConfig config, Profile profile) {
        load(config.profiles().get(profile.name()));
        selectedProfile = profile;
    }

    void useManualSettings() {
        selectedProfile = null;
    }

    List<Optional<Route.Mode>> modes() {
        if (profileName != null) {
            return PROFILE_MODES;
        }
        return server == null ? GLOBAL_MODES : SERVER_MODES;
    }

    boolean usesProxy() {
        return mode.orElse(Route.Mode.DIRECT) != Route.Mode.DIRECT;
    }

    boolean canCheck(ProxyConfig config) {
        return mode.isEmpty() ? config.global().mode() != Route.Mode.DIRECT : usesProxy();
    }

    Route routeForCheck(ProxyConfig config) throws InvalidInput {
        if (mode.isEmpty()) {
            return config.global();
        }
        if (selectedProfile != null) {
            return config.profiles().get(selectedProfile.name());
        }
        return usesProxy() ? readProxy() : Route.DIRECT;
    }

    ProxyConfig applyTo(ProxyConfig config) throws InvalidInput {
        if (profileName != null) {
            var name = profileName.strip();
            if (!Profile.validName(name)) {
                throw new InvalidInput(Field.NAME, "profileName");
            }
            if (config.profiles().containsKey(name) && (editedProfile == null || !name.equals(editedProfile.name()))) {
                throw new InvalidInput(Field.NAME, "duplicateProfile");
            }
            var route = readProxy();
            return editedProfile == null ? config.withProfile(name, route) : config.editProfile(editedProfile, name, route);
        }
        RouteChoice choice = selectedProfile;
        if (choice == null && mode.isPresent()) {
            choice = usesProxy() ? readProxy() : Route.DIRECT;
        }
        return server == null ? config.withGlobal(choice) : config.withServer(server, choice);
    }

    private Route readProxy() throws InvalidInput {
        Endpoint address;
        try {
            address = Endpoint.proxy(proxy);
        } catch (IllegalArgumentException e) {
            throw new InvalidInput(Field.PROXY, "proxy");
        }
        int millis;
        try {
            millis = Integer.parseInt(timeout.strip());
        } catch (NumberFormatException e) {
            throw new InvalidInput(Field.TIMEOUT, "timeout");
        }
        if (!Route.validTimeout(millis)) {
            throw new InvalidInput(Field.TIMEOUT, "timeout");
        }
        var selected = mode.orElseThrow();
        try {
            return new Route(selected, address, username, password, millis, dns);
        } catch (IllegalArgumentException e) {
            if (username.isEmpty()) {
                throw new InvalidInput(Field.USERNAME, "missingUsername");
            }
            if (selected == Route.Mode.HTTP) {
                throw new InvalidInput(Field.USERNAME, "httpAuth");
            }
            if (!Route.validSocksCredential(username)) {
                throw new InvalidInput(Field.USERNAME, "socksAuth");
            }
            throw new InvalidInput(Field.PASSWORD, password.isEmpty() ? "missingPassword" : "socksAuth");
        }
    }

    enum Field { NAME, PROXY, TIMEOUT, USERNAME, PASSWORD }

    static final class InvalidInput extends Exception {
        final Field field;
        final String key;

        InvalidInput(Field field, String key) {
            super(key);
            this.field = field;
            this.key = key;
        }
    }
}
