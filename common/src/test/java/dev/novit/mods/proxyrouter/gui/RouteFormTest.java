package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.ProxyConfig;
import dev.novit.mods.proxyrouter.config.Route;
import dev.novit.mods.proxyrouter.config.RouteChoice.Profile;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RouteFormTest {
    private final Endpoint server = Endpoint.server("play.example");
    private final Route proxy = new Route(Route.Mode.HTTP, Endpoint.proxy("localhost:8080"),
            "user", "pass", 8000, Route.Dns.LOCAL);

    @Test
    void inheritsGlobalUntilAnExplicitRouteIsSelected() throws RouteForm.InvalidInput {
        var config = ProxyConfig.DEFAULT.withGlobal(proxy);
        var form = new RouteForm(config, server);
        assertTrue(form.mode.isEmpty());
        assertEquals(config, form.applyTo(config));

        form.mode = Optional.of(Route.Mode.DIRECT);
        var direct = form.applyTo(config);
        assertEquals(Route.DIRECT, direct.routeFor(server));
        form.mode = Optional.empty();
        assertEquals(config, form.applyTo(direct));
    }

    @Test
    void editingGlobalPreservesLatestServerRulesAndProxyFields() throws RouteForm.InvalidInput {
        var config = ProxyConfig.DEFAULT.withGlobal(proxy);
        var form = new RouteForm(config, null);
        assertFalse(form.modes().contains(Optional.empty()));
        var updated = config.withServer(server, Route.DIRECT);
        assertEquals(updated, form.applyTo(updated));
    }

    @Test
    void createsProfileFromCurrentFieldsAndSelectsItInBothForms() throws RouteForm.InvalidInput {
        var config = ProxyConfig.DEFAULT.withGlobal(proxy);
        var global = new RouteForm(config, null);
        var create = new RouteForm(config, null, global);
        create.profileName = "  Дом  ";
        var saved = create.applyTo(config);
        assertEquals(proxy, saved.profiles().get("Дом"));
        assertEquals(proxy, saved.globalChoice());
        assertNull(global.selectedProfile());

        var profile = new Profile("Дом");
        global.selectProfile(saved, profile);
        var linked = global.applyTo(saved);
        assertEquals(profile, new RouteForm(linked, null).selectedProfile());
        var local = new RouteForm(linked, server);
        assertTrue(local.mode.isEmpty());
        local.selectProfile(linked, profile);
        linked = local.applyTo(linked);
        assertEquals(profile, new RouteForm(linked, server).selectedProfile());

        var edit = new RouteForm(linked, profile, local);
        edit.timeout = "6100";
        var updated = edit.applyTo(linked);
        assertEquals(6100, updated.global().timeoutMs());
        assertEquals(updated.global(), updated.routeFor(server));

        var copy = new RouteForm(updated, server);
        copy.useManualSettings();
        copy.timeout = "8000";
        var detached = copy.applyTo(updated);
        assertEquals(proxy, detached.routeFor(server));
        assertEquals(updated.global(), detached.global());
        assertEquals(updated.profiles(), detached.profiles());
        copy.mode = Optional.empty();
        assertEquals(updated.global(), copy.applyTo(detached).routeFor(server));
    }

    @Test
    void newProfileDoesNotCopyHiddenCredentials() {
        var config = ProxyConfig.DEFAULT.withProfile("Home", proxy).withGlobal(new Profile("Home"));
        var global = new RouteForm(config, null);
        var create = new RouteForm(config, null, global);
        assertTrue(create.username.isEmpty());
        assertTrue(create.password.isEmpty());
        global.useManualSettings();
        global.mode = Optional.of(Route.Mode.DIRECT);
        assertTrue(new RouteForm(config, null, global).password.isEmpty());
    }

    @Test
    void validatesProfileNamesAndProxySettings() {
        var config = ProxyConfig.DEFAULT.withProfile("Home", proxy);
        var create = new RouteForm(config, null, new RouteForm(config, server));
        assertEquals(Optional.of(Route.Mode.SOCKS5), create.mode);
        assertFalse(create.modes().contains(Optional.empty()));
        assertFalse(create.modes().contains(Optional.of(Route.Mode.DIRECT)));
        create.profileName = "   ";
        assertInvalid(create, RouteForm.Field.NAME, "profileName");
        create.profileName = " Home ";
        var duplicate = assertThrows(RouteForm.InvalidInput.class, () -> create.applyTo(config));
        assertEquals("duplicateProfile", duplicate.key);
        create.profileName = "Office";
        assertInvalid(create, RouteForm.Field.PROXY, "proxy");
    }

    @Test
    void checksTheDraftWithoutSavingOrRequiringAProfileName() throws RouteForm.InvalidInput {
        var config = ProxyConfig.DEFAULT.withGlobal(proxy).withProfile("Home", proxy);
        var local = new RouteForm(config, server);
        assertTrue(local.canCheck(config));
        assertEquals(proxy, local.routeForCheck(config));
        local.mode = Optional.of(Route.Mode.DIRECT);
        assertFalse(local.canCheck(config));
        assertEquals(Route.DIRECT, local.routeForCheck(config));
        local.selectProfile(config, new Profile("Home"));
        assertEquals(proxy, local.routeForCheck(config));

        var global = new RouteForm(config, null);
        global.timeout = "6100";
        assertEquals(6100, global.routeForCheck(config).timeoutMs());
        var draft = new RouteForm(config, null, global);
        assertTrue(draft.profileName.isEmpty());
        assertEquals(global.routeForCheck(config), draft.routeForCheck(config));
        draft.proxy = "missing-port";
        var error = assertThrows(RouteForm.InvalidInput.class, () -> draft.routeForCheck(config));
        assertEquals(RouteForm.Field.PROXY, error.field);
        assertEquals(proxy, config.global());
    }

    @Test
    void identifiesInvalidFieldsBeforeSaving() {
        var form = new RouteForm(ProxyConfig.DEFAULT, server);
        form.mode = Optional.of(Route.Mode.SOCKS5);
        assertInvalid(form, RouteForm.Field.PROXY, "proxy");
        form.proxy = "localhost:1080";
        form.timeout = "99";
        assertInvalid(form, RouteForm.Field.TIMEOUT, "timeout");
        form.timeout = "120001";
        assertInvalid(form, RouteForm.Field.TIMEOUT, "timeout");
        form.timeout = "invalid";
        assertInvalid(form, RouteForm.Field.TIMEOUT, "timeout");
    }

    @Test
    void reportsTheCredentialThatNeedsCorrection() {
        var form = new RouteForm(ProxyConfig.DEFAULT.withGlobal(proxy), null);
        form.username = "";
        assertInvalid(form, RouteForm.Field.USERNAME, "missingUsername");
        form.mode = Optional.of(Route.Mode.SOCKS5);
        assertInvalid(form, RouteForm.Field.USERNAME, "missingUsername");
        form.username = "имя";
        assertInvalid(form, RouteForm.Field.USERNAME, "socksAuth");
        form.username = "user:name";
        form.password = "пароль";
        assertInvalid(form, RouteForm.Field.PASSWORD, "socksAuth");
        form.password = "";
        assertInvalid(form, RouteForm.Field.PASSWORD, "missingPassword");
        form.mode = Optional.of(Route.Mode.HTTP);
        assertInvalid(form, RouteForm.Field.USERNAME, "httpAuth");
    }

    private void assertInvalid(RouteForm form, RouteForm.Field field, String key) {
        var error = assertThrows(RouteForm.InvalidInput.class, () -> form.applyTo(ProxyConfig.DEFAULT));
        assertEquals(field, error.field);
        assertEquals(key, error.key);
    }
}
