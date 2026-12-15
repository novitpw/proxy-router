package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.ProxyRouter;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@FunctionalInterface
public interface ProxyDebugEntry extends DebugScreenEntry {
    Identifier ID = Identifier.fromNamespaceAndPath(ProxyRouter.MOD_ID, "active");
    Identifier OLD_ID = Identifier.fromNamespaceAndPath(ProxyRouter.MOD_ID, "proxy-router");

    void displayProxy(DebugScreenDisplayer displayer, String label, String value);

    @Override
    default void display(DebugScreenDisplayer displayer, Level level, LevelChunk clientChunk, LevelChunk serverChunk) {
        var proxy = ProxyDebugInfo.active();
        if (proxy != null) {
            displayProxy(displayer, proxy.label(), proxy.value());
        }
    }

    @Override
    default boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }

    static <K> void placeAfterServer(List<K> enabled, K server, K proxy) {
        if (enabled.contains(server) && enabled.remove(proxy)) {
            enabled.add(enabled.indexOf(server) + 1, proxy);
        }
    }

    static <K> void restoreVisibility(Map<K, DebugScreenEntryStatus> entries, K key, K oldKey) {
        var previous = entries.remove(oldKey);
        entries.putIfAbsent(key, previous != null ? previous : DebugScreenEntryStatus.IN_OVERLAY);
    }

    static <K> Map<DebugScreenProfile, Map<K, DebugScreenEntryStatus>> withDefaults(
            Map<DebugScreenProfile, Map<K, DebugScreenEntryStatus>> profiles, K key) {
        var result = new HashMap<>(profiles);
        result.replaceAll((profile, entries) -> {
            var updated = new HashMap<>(entries);
            updated.putIfAbsent(key, DebugScreenEntryStatus.IN_OVERLAY);
            return updated;
        });
        return result;
    }
}
