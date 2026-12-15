package dev.novit.mods.proxyrouter.net;

import com.google.common.net.InetAddresses;
import dev.novit.mods.proxyrouter.config.Endpoint;
import dev.novit.mods.proxyrouter.config.Route;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ConnectTimeoutException;
import io.netty.channel.DefaultChannelPromise;
import io.netty.handler.proxy.HttpProxyHandler;
import io.netty.handler.proxy.ProxyConnectException;
import io.netty.handler.proxy.ProxyHandler;
import io.netty.handler.proxy.Socks5ProxyHandler;
import io.netty.resolver.NoopAddressResolverGroup;
import io.netty.util.AttributeKey;
import io.netty.util.concurrent.GlobalEventExecutor;

import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.util.concurrent.TimeoutException;

public final class ProxyTransport {
    private static final AttributeKey<ActiveProxy> ACTIVE_PROXY = AttributeKey.valueOf(ProxyTransport.class, "activeProxy");

    private ProxyTransport() {}

    public record ActiveProxy(Route.Mode mode, Endpoint address) {}

    public static ActiveProxy activeProxy(Channel channel) {
        return channel != null && channel.isActive() && channel.hasAttr(ACTIVE_PROXY)
                ? channel.attr(ACTIVE_PROXY).get() : null;
    }

    public static boolean timedOut(Throwable failure) {
        for (var cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConnectTimeoutException || cause instanceof SocketTimeoutException
                    || cause instanceof TimeoutException || cause instanceof io.netty.handler.timeout.TimeoutException) {
                return true;
            }
            // Netty uses the same exception type for handshake timeouts and proxy rejection.
            if (cause instanceof ProxyConnectException && cause.getMessage() != null
                    && cause.getMessage().endsWith(", timeout")) {
                return true;
            }
        }
        return false;
    }

    public static ChannelFuture connect(Bootstrap bootstrap, InetSocketAddress destination, Route route) {
        if (route.mode() == Route.Mode.DIRECT) {
            if (destination.isUnresolved()) {
                throw new IllegalStateException("Unresolved Minecraft address without a proxy route");
            }
            return bootstrap.connect(destination.getAddress(), destination.getPort());
        }

        var proxyAddress = new InetSocketAddress(route.proxy().host(), route.proxy().port());
        return connectThroughProxy(bootstrap, destination, route, proxyAddress);
    }

    static ChannelFuture connectThroughProxy(Bootstrap bootstrap, InetSocketAddress destination,
            Route route, InetSocketAddress proxyAddress) {
        var handler = proxyHandler(route, proxyAddress);
        var vanillaHandler = bootstrap.config().handler();
        bootstrap.handler(new ChannelInitializer<Channel>() {
            @Override
            protected void initChannel(Channel channel) {
                channel.pipeline().addLast("proxy-router", handler);
                channel.pipeline().addLast(vanillaHandler);
            }
        });
        var tcp = bootstrap.resolver(NoopAddressResolverGroup.INSTANCE)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, route.timeoutMs())
                .connect(tunnelTarget(destination, route.mode()));
        return awaitHandshake(tcp, handler, new ActiveProxy(route.mode(), route.proxy()));
    }

    private static InetSocketAddress tunnelTarget(InetSocketAddress destination, Route.Mode mode) {
        // The socket given to Minecraft keeps its host name for the Minecraft handshake.
        // CONNECT uses the numeric address when vanilla DNS/SRV resolution already ran.
        if (!destination.isUnresolved() && mode == Route.Mode.HTTP) {
            return InetSocketAddress.createUnresolved(destination.getAddress().getHostAddress(), destination.getPort());
        }
        if (destination.isUnresolved() && InetAddresses.isInetAddress(destination.getHostString())) {
            return new InetSocketAddress(InetAddresses.forString(destination.getHostString()), destination.getPort());
        }
        return destination;
    }

    private static ChannelFuture awaitHandshake(ChannelFuture tcp, ProxyHandler handler, ActiveProxy proxy) {
        // Vanilla installs its protocol immediately after the returned future succeeds.
        var tunnel = new DefaultChannelPromise(tcp.channel(), GlobalEventExecutor.INSTANCE);
        tcp.addListener(connected -> {
            if (!connected.isSuccess()) {
                tunnel.tryFailure(connected.cause());
                return;
            }
            handler.connectFuture().addListener(negotiated -> {
                if (negotiated.isSuccess()) {
                    tcp.channel().attr(ACTIVE_PROXY).set(proxy);
                    tunnel.trySuccess();
                } else {
                    tunnel.tryFailure(negotiated.cause());
                }
            });
        });
        tunnel.addListener(finished -> {
            if (finished.isCancelled()) {
                tcp.cancel(false);
                tcp.channel().close();
            }
        });
        return tunnel;
    }

    private static ProxyHandler proxyHandler(Route route, InetSocketAddress proxy) {
        boolean authenticate = !route.username().isEmpty();
        ProxyHandler handler = switch (route.mode()) {
            case HTTP -> authenticate
                    ? new HttpProxyHandler(proxy, route.username(), route.password())
                    : new HttpProxyHandler(proxy);
            case SOCKS5 -> authenticate
                    ? new Socks5ProxyHandler(proxy, route.username(), route.password())
                    : new Socks5ProxyHandler(proxy);
            case DIRECT -> throw new IllegalArgumentException("A direct route has no proxy handler");
        };
        handler.setConnectTimeoutMillis(route.timeoutMs());
        return handler;
    }
}
