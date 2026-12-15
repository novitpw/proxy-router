package dev.novit.mods.proxyrouter.net;

import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.Route;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ProxyTransportTest {
    @ParameterizedTest
    @EnumSource(value = Route.Mode.class, names = {"HTTP", "SOCKS5"})
    void activeProxyBelongsOnlyToTheEstablishedTunnel(Route.Mode mode) {
        var route = new Route(mode, Endpoint.proxy("127.0.0.1:8080"),
                "user", "secret", Route.DEFAULT_TIMEOUT_MS, Route.Dns.PROXY);
        var destination = InetSocketAddress.createUnresolved("play.example", 25565);
        var bootstrap = new EmbeddedBootstrap().handler(new ChannelInboundHandlerAdapter());
        var tunnel = ProxyTransport.connect(bootstrap, destination, route);
        var channel = (EmbeddedChannel) tunnel.channel();
        var direct = new EmbeddedChannel();
        try {
            assertNull(ProxyTransport.activeProxy(channel));
            if (mode == Route.Mode.HTTP) {
                channel.writeInbound(Unpooled.copiedBuffer("HTTP/1.1 200 OK\r\n\r\n", StandardCharsets.US_ASCII));
            } else {
                // Select password authentication, accept credentials, then confirm CONNECT.
                channel.writeInbound(Unpooled.wrappedBuffer(new byte[]{5, 2}));
                channel.writeInbound(Unpooled.wrappedBuffer(new byte[]{1, 0}));
                channel.writeInbound(Unpooled.wrappedBuffer(new byte[]{5, 0, 0, 1, 127, 0, 0, 1, 0, 80}));
            }
            assertTrue(tunnel.isSuccess());
            assertEquals(new ProxyTransport.ActiveProxy(mode, route.proxy()), ProxyTransport.activeProxy(channel));
            assertNull(ProxyTransport.activeProxy(direct));
            channel.close();
            assertNull(ProxyTransport.activeProxy(channel));
        } finally {
            channel.finishAndReleaseAll();
            direct.finishAndReleaseAll();
        }
    }

    private static class EmbeddedBootstrap extends Bootstrap {
        @Override
        public ChannelFuture connect(SocketAddress remote) {
            // Install the proxy handler before simulating TCP activation.
            var channel = new EmbeddedChannel() {
                boolean connected;

                @Override
                public boolean isActive() {
                    return connected && super.isActive();
                }
            };
            channel.pipeline().addLast(config().handler());
            var tcp = channel.connect(remote);
            channel.connected = true;
            channel.pipeline().fireChannelActive();
            return tcp;
        }
    }
}
