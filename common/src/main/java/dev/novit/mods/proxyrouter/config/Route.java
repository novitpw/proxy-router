package dev.novit.mods.proxyrouter.config;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

public record Route(Mode mode, Endpoint proxy, String username, String password, int timeoutMs, Dns dns) implements RouteChoice {
    public static final int DEFAULT_TIMEOUT_MS = 10_000;
    public static final Route DIRECT = new Route(Mode.DIRECT, null, "", "", DEFAULT_TIMEOUT_MS, Dns.PROXY);

    public Route {
        Objects.requireNonNull(mode);
        Objects.requireNonNull(username);
        Objects.requireNonNull(password);
        Objects.requireNonNull(dns);
        if (mode == Mode.DIRECT) {
            proxy = null;
            username = "";
            password = "";
            timeoutMs = DEFAULT_TIMEOUT_MS;
            dns = Dns.PROXY;
        } else {
            Objects.requireNonNull(proxy);
            if (!validTimeout(timeoutMs)) {
                throw new IllegalArgumentException("Timeout must be between 100 and 120000 ms");
            }
            if (username.isEmpty() && !password.isEmpty()) {
                throw new IllegalArgumentException("A username is required with a password");
            }
            if (mode == Mode.HTTP && username.contains(":")) {
                throw new IllegalArgumentException("HTTP Basic usernames cannot contain a colon");
            }
            if (mode == Mode.SOCKS5 && !username.isEmpty()
                    && (!validSocksCredential(username) || !validSocksCredential(password))) {
                throw new IllegalArgumentException("SOCKS5 requires two ASCII credentials of 1–255 characters");
            }
        }
    }

    public static boolean validTimeout(int millis) {
        return millis >= 100 && millis <= 120_000;
    }

    public static boolean validSocksCredential(String credential) {
        return !credential.isEmpty() && credential.length() <= 255
                && StandardCharsets.US_ASCII.newEncoder().canEncode(credential);
    }

    @Override
    public String toString() {
        return mode == Mode.DIRECT ? mode.name() : mode.name() + " " + proxy;
    }

    public enum Mode {
        DIRECT, SOCKS5, HTTP
    }

    public enum Dns {
        PROXY, LOCAL
    }
}
