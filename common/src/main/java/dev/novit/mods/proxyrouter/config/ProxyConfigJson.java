package dev.novit.mods.proxyrouter.config;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import java.util.Locale;
import java.util.TreeMap;

final class ProxyConfigJson {
    private ProxyConfigJson() {}

    static ProxyConfig decode(String json) {
        var config = ConfigParser.parse(json);
        if (config == null) {
            throw new IllegalArgumentException("Missing root object");
        }
        var profiles = new TreeMap<String, Route>();
        if (config.has("profiles")) {
            for (var entry : config.getAsJsonObject("profiles").entrySet()) {
                profiles.put(entry.getKey(), decodeRoute(entry.getValue().getAsJsonObject()));
            }
        }
        var global = config.has("global") ? decodeChoice(config.getAsJsonObject("global")) : Route.DIRECT;
        var servers = new TreeMap<Endpoint, RouteChoice>();
        if (config.has("servers")) {
            for (var entry : config.getAsJsonObject("servers").entrySet()) {
                var endpoint = Endpoint.server(entry.getKey());
                if (servers.putIfAbsent(endpoint, decodeChoice(entry.getValue().getAsJsonObject())) != null) {
                    throw new IllegalArgumentException("Duplicate normalized server address");
                }
            }
        }
        return new ProxyConfig(global, servers, profiles);
    }

    static String encode(ProxyConfig config) {
        var root = new JsonObject();
        if (!config.profiles().isEmpty()) {
            var profiles = new JsonObject();
            config.profiles().forEach((name, route) -> profiles.add(name, encodeRoute(route)));
            root.add("profiles", profiles);
        }
        if (!Route.DIRECT.equals(config.globalChoice())) {
            root.add("global", encodeChoice(config.globalChoice()));
        }
        if (!config.servers().isEmpty()) {
            var servers = new JsonObject();
            config.servers().forEach((endpoint, choice) -> servers.add(endpoint.toString(), encodeChoice(choice)));
            root.add("servers", servers);
        }
        return ConfigParser.JSON.toJson(root) + "\n";
    }

    private static RouteChoice decodeChoice(JsonObject value) {
        if (value.has("profile") && value.size() == 1) {
            return new RouteChoice.Profile(requiredString(value, "profile"));
        }
        return decodeRoute(value);
    }

    private static JsonObject encodeChoice(RouteChoice choice) {
        if (choice instanceof RouteChoice.Profile profile) {
            var result = new JsonObject();
            result.addProperty("profile", profile.name());
            return result;
        }
        return encodeRoute((Route) choice);
    }

    private static Route decodeRoute(JsonObject value) {
        if (value.has("profile")) {
            throw new IllegalArgumentException("Expected inline proxy settings");
        }
        var mode = Route.Mode.valueOf(requiredString(value, "mode").toUpperCase(Locale.ROOT));
        if (mode == Route.Mode.DIRECT) {
            return Route.DIRECT;
        }
        int timeout = value.has("timeoutMs")
                ? value.getAsJsonPrimitive("timeoutMs").getAsBigDecimal().intValueExact()
                : Route.DEFAULT_TIMEOUT_MS;
        var dns = value.has("dns")
                ? Route.Dns.valueOf(requiredString(value, "dns").toUpperCase(Locale.ROOT))
                : Route.Dns.PROXY;
        return new Route(mode, Endpoint.proxy(requiredString(value, "address")),
                optionalString(value, "username"), optionalString(value, "password"), timeout, dns);
    }

    private static String requiredString(JsonObject value, String key) {
        var element = value.get(key);
        if (element == null || element instanceof JsonNull || !element.isJsonPrimitive()
                || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected a string for " + key);
        }
        return element.getAsString();
    }

    private static String optionalString(JsonObject value, String key) {
        return value.has(key) ? requiredString(value, key) : "";
    }

    private static JsonObject encodeRoute(Route route) {
        var result = new JsonObject();
        result.addProperty("mode", route.mode().name().toLowerCase(Locale.ROOT));
        if (route.proxy() != null) {
            result.addProperty("address", route.proxy().toString());
            if (!route.username().isEmpty()) {
                result.addProperty("username", route.username());
            }
            if (!route.password().isEmpty()) {
                result.addProperty("password", route.password());
            }
            if (route.timeoutMs() != Route.DEFAULT_TIMEOUT_MS) {
                result.addProperty("timeoutMs", route.timeoutMs());
            }
            if (route.dns() != Route.Dns.PROXY) {
                result.addProperty("dns", route.dns().name().toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }
}
