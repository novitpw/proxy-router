package dev.novit.mods.proxyrouter.net;

import com.google.common.net.InetAddresses;
import dev.novit.mods.proxyrouter.config.Route;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.DefaultFullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.proxy.ProxyConnectException;
import io.netty.handler.ssl.SslHandler;
import io.netty.util.concurrent.DefaultThreadFactory;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class ProxyCheck {
    public static final String HOST = "api.ipify.org";
    private static final int PORT = 443;

    public enum Status { SUCCESS, TIMEOUT, PROXY_DNS, SERVICE, AUTH, REJECTED, FAILED }

    public record Result(Status status, String ip, long elapsedMs) {
        private Result(Status failure) {
            this(failure, "", 0);
        }
    }

    private ProxyCheck() {}

    public static CompletableFuture<Result> start(Route route) {
        if (route.mode() == Route.Mode.DIRECT) {
            throw new IllegalArgumentException("A proxy check requires a proxy route");
        }
        var result = new CompletableFuture<Result>();
        long started = System.nanoTime();
        result.completeOnTimeout(new Result(Status.TIMEOUT), route.timeoutMs(), TimeUnit.MILLISECONDS);
        // DNS and initialising the default trust store can block the caller.
        CompletableFuture.runAsync(() -> {
            var proxy = new InetSocketAddress(route.proxy().host(), route.proxy().port());
            if (proxy.isUnresolved()) {
                result.complete(new Result(Status.PROXY_DNS));
                return;
            }
            if (result.isDone()) {
                return;
            }
            var destination = route.dns() == Route.Dns.PROXY
                    ? InetSocketAddress.createUnresolved(HOST, PORT) : new InetSocketAddress(HOST, PORT);
            if (route.dns() == Route.Dns.LOCAL && destination.isUnresolved()) {
                result.complete(new Result(Status.SERVICE));
            } else if (!result.isDone()) {
                connect(route, proxy, destination, started, result);
            }
        }).exceptionally(failure -> {
            result.complete(new Result(failureStatus(failure)));
            return null;
        });
        return result;
    }

    // NioEventLoopGroup works with both Netty 4.1 and 4.2.
    @SuppressWarnings("deprecation")
    private static void connect(Route route, InetSocketAddress proxy, InetSocketAddress destination,
            long started, CompletableFuture<Result> result) {
        var group = new NioEventLoopGroup(1, new DefaultThreadFactory("proxy-check", true));
        result.whenComplete((value, error) -> group.shutdownGracefully(0, 0, TimeUnit.MILLISECONDS));
        if (result.isDone()) {
            return;
        }
        var bootstrap = new Bootstrap().group(group).channel(NioSocketChannel.class)
                .handler(new ChannelInitializer<Channel>() {
                    @Override
                    protected void initChannel(Channel channel) throws Exception {
                        var engine = SSLContext.getDefault().createSSLEngine(HOST, PORT);
                        engine.setUseClientMode(true);
                        var params = engine.getSSLParameters();
                        params.setEndpointIdentificationAlgorithm("HTTPS");
                        engine.setSSLParameters(params);
                        var tls = new SslHandler(engine);
                        tls.setHandshakeTimeoutMillis(route.timeoutMs());
                        channel.pipeline().addLast(tls, new HttpClientCodec(), new HttpObjectAggregator(64),
                                new ResponseHandler(result, started));
                    }
                });
        var tunnel = ProxyTransport.connectThroughProxy(bootstrap, destination, route, proxy);
        result.whenComplete((value, error) -> {
            tunnel.cancel(false);
            tunnel.channel().close();
        });
        tunnel.addListener(future -> {
            if (!future.isSuccess()) {
                result.complete(new Result(failureStatus(future.cause())));
            } else if (!result.isDone()) {
                var request = new DefaultFullHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.GET, "/");
                request.headers().set(HttpHeaderNames.HOST, HOST).set(HttpHeaderNames.CONNECTION, "close");
                tunnel.channel().writeAndFlush(request).addListener(write -> {
                    if (!write.isSuccess()) {
                        result.complete(new Result(Status.SERVICE));
                    }
                });
            }
        });
    }

    private static class ResponseHandler extends SimpleChannelInboundHandler<FullHttpResponse> {
        private final CompletableFuture<Result> result;
        private final long started;

        ResponseHandler(CompletableFuture<Result> result, long started) {
            this.result = result;
            this.started = started;
        }

        @Override
        protected void channelRead0(ChannelHandlerContext context, FullHttpResponse response) {
            var ip = response.content().toString(StandardCharsets.US_ASCII).strip();
            if (response.decoderResult().isSuccess() && response.status().code() == 200
                    && InetAddresses.isInetAddress(ip)) {
                result.complete(new Result(Status.SUCCESS, ip, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)));
            } else {
                result.complete(new Result(Status.SERVICE));
            }
        }

        @Override
        public void channelInactive(ChannelHandlerContext context) {
            result.complete(new Result(Status.FAILED));
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
            result.complete(new Result(failureStatus(cause)));
            context.close();
        }
    }

    private static Status failureStatus(Throwable failure) {
        if (ProxyTransport.timedOut(failure)) {
            return Status.TIMEOUT;
        }
        for (var cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SSLException) {
                return Status.SERVICE;
            }
            if (cause instanceof ProxyConnectException) {
                // Netty reports the proxy's reply in the exception text. Never display it to the player.
                var message = cause.getMessage();
                if (message != null && (message.contains("status: 407") || message.contains("authStatus:")
                        || message.contains("authMethod:"))) {
                    return Status.AUTH;
                }
                return Status.REJECTED;
            }
        }
        return Status.FAILED;
    }
}
