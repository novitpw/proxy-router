package dev.novit.mods.proxyrouter.neoforge;

import dev.novit.mods.proxyrouter.ProxyRouter;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

@Mod(value = "proxy_router", dist = Dist.CLIENT)
public final class NeoForgeClient {
    public NeoForgeClient(IEventBus bus) {
        ProxyRouter.initialize(FMLPaths.CONFIGDIR.get());
        NeoForgeDebug.register(bus);
    }
}
