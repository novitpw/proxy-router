package dev.novit.mods.proxyrouter.fabric;

import dev.novit.mods.proxyrouter.ProxyRouter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ProxyRouter.initialize(FabricLoader.getInstance().getConfigDir());
    }
}
