package dev.novit.mods.proxyrouter.mixin;

import dev.novit.mods.proxyrouter.ProxyRouter;
import dev.novit.mods.proxyrouter.net.ProxyTransport;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.net.InetAddress;
import java.net.InetSocketAddress;

@Mixin(Connection.class)
abstract class ProxyConnectionMixin {
    @Redirect(method = "connect", at = @At(value = "INVOKE", remap = false,
            target = "Lio/netty/bootstrap/Bootstrap;connect(Ljava/net/InetAddress;I)Lio/netty/channel/ChannelFuture;"))
    private static ChannelFuture proxyrouter$connect(Bootstrap bootstrap, InetAddress ip, int port,
            InetSocketAddress destination) {
        return ProxyTransport.connect(bootstrap, destination, ProxyRouter.routes().routeFor(destination));
    }
}
