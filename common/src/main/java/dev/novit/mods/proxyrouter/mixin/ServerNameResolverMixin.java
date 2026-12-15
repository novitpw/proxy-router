package dev.novit.mods.proxyrouter.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.novit.mods.proxyrouter.ProxyRouter;
import net.minecraft.client.multiplayer.resolver.AddressCheck;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Optional;

@Mixin(ServerNameResolver.class)
abstract class ServerNameResolverMixin {
    @Shadow @Final private AddressCheck addressCheck;

    @WrapMethod(method = "resolveAddress")
    private Optional<ResolvedServerAddress> proxyrouter$route(
            ServerAddress address, Operation<Optional<ResolvedServerAddress>> vanilla) {
        return ProxyRouter.routes().resolve(ProxyRouter.config().state(), address,
                () -> vanilla.call(address), addressCheck::isAllowed);
    }
}
