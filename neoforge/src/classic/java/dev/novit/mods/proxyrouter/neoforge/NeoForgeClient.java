package dev.novit.mods.proxyrouter.neoforge;

import dev.novit.mods.proxyrouter.ProxyRouter;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

// NeoForge 20.4 has no @Mod(dist = ...).
@Mod("proxy_router")
public final class NeoForgeClient {
    public NeoForgeClient() {
        if (FMLEnvironment.dist.isClient()) {
            ProxyRouter.initialize(FMLPaths.CONFIGDIR.get());
        }
    }
}
