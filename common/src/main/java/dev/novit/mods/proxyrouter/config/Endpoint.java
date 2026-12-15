package dev.novit.mods.proxyrouter.config;

import com.google.common.net.HostAndPort;
import com.google.common.net.InetAddresses;

import java.net.IDN;
import java.util.Locale;

public record Endpoint(String host, int port) implements Comparable<Endpoint> {
    public Endpoint {
        var address = host.strip();
        if (InetAddresses.isInetAddress(address)) {
            host = InetAddresses.toAddrString(InetAddresses.forString(address));
        } else {
            var name = IDN.toASCII(address, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
            host = name.endsWith(".") ? name.substring(0, name.length() - 1) : name;
            if (host.isEmpty() || host.length() > 253) {
                throw new IllegalArgumentException("Invalid host");
            }
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port");
        }
    }

    public static Endpoint server(String value) {
        var address = HostAndPort.fromString(value.strip()).withDefaultPort(25565);
        return new Endpoint(address.getHost(), address.getPort());
    }

    public static Endpoint proxy(String value) {
        var address = HostAndPort.fromString(value.strip());
        if (!address.hasPort()) {
            throw new IllegalArgumentException("A proxy port is required");
        }
        return new Endpoint(address.getHost(), address.getPort());
    }

    @Override
    public String toString() {
        return HostAndPort.fromParts(host, port).toString();
    }

    @Override
    public int compareTo(Endpoint other) {
        var comparison = host.compareTo(other.host);
        return comparison == 0 ? Integer.compare(port, other.port) : comparison;
    }
}
