package dev.novit.mods.proxyrouter.neoforge;

import dev.novit.mods.proxyrouter.gui.ProxyDebugEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterDebugEntriesEvent;

final class NeoForgeDebug {
    static void register(IEventBus bus) {
        bus.addListener((RegisterDebugEntriesEvent event) -> {
            ProxyDebugEntry entry = (display, label, value) -> display.addLine(label + ": " + value);
            event.register(ProxyDebugEntry.ID, entry);
            for (var profile : DebugScreenProfile.values()) {
                event.includeInProfile(ProxyDebugEntry.ID, profile, DebugScreenEntryStatus.IN_OVERLAY);
            }
        });
    }
}
