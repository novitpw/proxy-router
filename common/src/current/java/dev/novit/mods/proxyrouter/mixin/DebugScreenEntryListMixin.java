package dev.novit.mods.proxyrouter.mixin;

import dev.novit.mods.proxyrouter.gui.ProxyDebugEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(DebugScreenEntryList.class)
abstract class DebugScreenEntryListMixin {
    @Shadow @Final private List<Object> currentlyEnabled;

    // Use the same key type as the vanilla server entry (ResourceKey since 26.4).
    @Unique
    private static Object proxyrouter$key(Identifier id) {
        Object server = DebugScreenEntries.TPS;
        return server instanceof ResourceKey<?> key ? ResourceKey.create(key.registryKey(), id) : id;
    }

    @Accessor("allStatuses")
    protected abstract Map<Object, DebugScreenEntryStatus> proxyrouter$getStatuses();

    @Inject(method = "load", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;rebuildCurrentList()V"))
    private void proxyrouter$defaultVisibility(CallbackInfo ci) {
        ProxyDebugEntry.restoreVisibility(proxyrouter$getStatuses(),
                proxyrouter$key(ProxyDebugEntry.ID), proxyrouter$key(ProxyDebugEntry.OLD_ID));
    }

    // The vanilla TPS entry emits both the server description and packet counters.
    @Inject(method = "rebuildCurrentList", at = @At("TAIL"))
    private void proxyrouter$orderNetworkInfo(CallbackInfo ci) {
        ProxyDebugEntry.placeAfterServer(currentlyEnabled, DebugScreenEntries.TPS, proxyrouter$key(ProxyDebugEntry.ID));
    }
}
