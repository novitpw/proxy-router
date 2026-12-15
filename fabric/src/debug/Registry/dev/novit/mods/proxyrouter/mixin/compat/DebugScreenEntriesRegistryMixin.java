package dev.novit.mods.proxyrouter.mixin.compat;

import dev.novit.mods.proxyrouter.gui.ProxyDebugEntry;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugGroups;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(DebugScreenEntries.class)
abstract class DebugScreenEntriesRegistryMixin {
    @Shadow @Final @Mutable
    public static Map<DebugScreenProfile, Map<ResourceKey<DebugScreenEntry>, DebugScreenEntryStatus>> PROFILES;

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void proxyrouter$register(WritableRegistry<DebugScreenEntry> registry, CallbackInfo ci) {
        ProxyDebugEntry entry = (display, label, value) ->
                display.addFactToGroup(DebugGroups.MISC, label, fact -> fact.value(value));
        Registry.register(registry, ProxyDebugEntry.ID, entry);
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void proxyrouter$addToProfiles(CallbackInfo ci) {
        var key = ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, ProxyDebugEntry.ID);
        PROFILES = ProxyDebugEntry.withDefaults(PROFILES, key);
    }
}
