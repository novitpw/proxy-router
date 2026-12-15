package dev.novit.mods.proxyrouter.neoforge;

import dev.novit.mods.proxyrouter.gui.ProxyDebugEntry;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugGroups;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AppendDebugScreenProfilesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

final class NeoForgeDebug {
    static void register(IEventBus bus) {
        bus.addListener((RegisterEvent event) -> {
            ProxyDebugEntry entry = (display, label, value) ->
                    display.addFactToGroup(DebugGroups.MISC, label, fact -> fact.value(value));
            event.register(ClientRegistries.DEBUG_SCREEN_ENTRY, ProxyDebugEntry.ID, () -> entry);
        });
        bus.addListener((AppendDebugScreenProfilesEvent event) -> {
            var key = ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, ProxyDebugEntry.ID);
            for (var profile : DebugScreenProfile.values()) {
                event.includeInProfile(key, profile, DebugScreenEntryStatus.IN_OVERLAY);
            }
        });
    }
}
