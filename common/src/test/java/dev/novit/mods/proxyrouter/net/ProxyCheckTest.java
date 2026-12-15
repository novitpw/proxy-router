package dev.novit.mods.proxyrouter.net;

import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.Route;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@Isolated
class ProxyCheckTest {
    private static SSLContext tls;

    @BeforeAll
    static void localHttpsService(@TempDir Path temp) throws Exception {
        // Emulate ipify behind the loopback proxy. No Internet access or real credentials are needed.
        var store = temp.resolve("test.p12");
        var keytool = Path.of(System.getProperty("java.home"), "bin", "keytool");
        var process = new ProcessBuilder(keytool.toString(), "-genkeypair", "-alias", "ipify", "-keyalg", "EC",
                "-keystore", store.toString(), "-storepass", "changeit", "-dname", "CN=api.ipify.org",
                "-ext", "SAN=DNS:api.ipify.org").inheritIO().start();
        assertEquals(0, process.waitFor());
        var keys = KeyStore.getInstance(store.toFile(), "changeit".toCharArray());
        var km = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        km.init(keys, "changeit".toCharArray());
        var tm = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tm.init(keys);
        tls = SSLContext.getInstance("TLS");
        tls.init(km.getKeyManagers(), tm.getTrustManagers(), null);
    }

    @ParameterizedTest
    @EnumSource(value = Route.Mode.class, names = {"HTTP", "SOCKS5"})
    void fetchesPublicIpOnlyAfterAuthenticatedTunnelAndHttps(Route.Mode mode) throws Exception {
        var result = request(mode, "203.0.113.42\n");
        assertEquals(ProxyCheck.Status.SUCCESS, result.status());
        assertEquals("203.0.113.42", result.ip());
        assertTrue(result.elapsedMs() >= 0);
    }

    @Test
    void rejectsNonIpBody() throws Exception {
        var result = request(Route.Mode.HTTP, "not an address");
        assertEquals(ProxyCheck.Status.SERVICE, result.status());
        assertEquals("", result.ip());
    }

    private ProxyCheck.Result request(Route.Mode mode, String body) throws Exception {
        var previous = SSLContext.getDefault();
        try (var listener = listener()) {
            SSLContext.setDefault(tls);
            var result = ProxyCheck.start(route(listener, mode, 5000));
            try (var socket = listener.accept()) {
                socket.setSoTimeout(5000);
                if (mode == Route.Mode.HTTP) {
                    var headers = headers(socket);
                    assertTrue(headers.startsWith("connect api.ipify.org:443 http/1.1"));
                    assertTrue(headers.contains("proxy-authorization: basic "));
                    send(socket, "HTTP/1.1 200 OK\r\n\r\n");
                } else {
                    acceptSocks(socket);
                }
                try (var https = (SSLSocket) tls.getSocketFactory().createSocket(socket, "localhost", 443, false)) {
                    https.setUseClientMode(false);
                    var headers = headers(https);
                    assertTrue(headers.startsWith("get / http/1.1"));
                    assertTrue(headers.contains("host: api.ipify.org"));
                    assertFalse(headers.contains("authorization"));
                    send(https, "HTTP/1.1 200 OK\r\nContent-Length: " + body.length() + "\r\n\r\n" + body);
                    return result.get(6, TimeUnit.SECONDS);
                }
            }
        } finally {
            SSLContext.setDefault(previous);
        }
    }

    @Test
    void reportsRejectedCredentials() throws Exception {
        try (var listener = listener()) {
            var result = ProxyCheck.start(route(listener, Route.Mode.HTTP, 5000));
            try (var socket = listener.accept()) {
                socket.setSoTimeout(5000);
                headers(socket);
                send(socket, "HTTP/1.1 407 Proxy Authentication Required\r\nContent-Length: 0\r\n\r\n");
                assertEquals(ProxyCheck.Status.AUTH, result.get(6, TimeUnit.SECONDS).status());
            }
        }
    }

    @Test
    void timesOutAndCancelsWithoutFallingBackToDirect() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> ProxyCheck.start(Route.DIRECT));
        try (var listener = listener()) {
            var slow = ProxyCheck.start(route(listener, Route.Mode.SOCKS5, 400));
            assertEquals(ProxyCheck.Status.TIMEOUT, slow.get(3, TimeUnit.SECONDS).status());
        }
        try (var listener = listener()) {
            var check = ProxyCheck.start(route(listener, Route.Mode.HTTP, 5000));
            try (var socket = listener.accept()) {
                socket.setSoTimeout(3000);
                headers(socket);
                assertTrue(check.cancel(false));
                assertEquals(-1, socket.getInputStream().read());
            }
        }
    }

    private static ServerSocket listener() throws IOException {
        var listener = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        listener.setSoTimeout(6000);
        return listener;
    }

    private static Route route(ServerSocket listener, Route.Mode mode, int timeout) {
        return new Route(mode, new Endpoint("127.0.0.1", listener.getLocalPort()), "user", "pass",
                timeout, Route.Dns.PROXY);
    }

    private static String headers(Socket socket) throws IOException {
        var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
        var lines = new StringBuilder();
        for (String line; (line = reader.readLine()) != null && !line.isEmpty();) {
            lines.append(line).append('\n');
        }
        return lines.toString().toLowerCase(java.util.Locale.ROOT);
    }

    private static void send(Socket socket, String text) throws IOException {
        socket.getOutputStream().write(text.getBytes(StandardCharsets.US_ASCII));
    }

    private static void acceptSocks(Socket socket) throws IOException {
        var in = socket.getInputStream();
        var out = socket.getOutputStream();
        assertEquals(5, in.read());
        in.skipNBytes(in.read());
        out.write(new byte[]{5, 2});
        assertEquals(1, in.read());
        assertEquals("user", new String(in.readNBytes(in.read()), StandardCharsets.US_ASCII));
        assertEquals("pass", new String(in.readNBytes(in.read()), StandardCharsets.US_ASCII));
        out.write(new byte[]{1, 0});
        assertArrayEquals(new byte[]{5, 1, 0, 3}, in.readNBytes(4));
        assertEquals("api.ipify.org", new String(in.readNBytes(in.read()), StandardCharsets.US_ASCII));
        assertEquals(443, in.read() * 256 + in.read());
        out.write(new byte[]{5, 0, 0, 1, 127, 0, 0, 1, 0, 80});
    }
}
