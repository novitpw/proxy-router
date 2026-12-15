package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProxyDebugEntryTest {
    @Test
    void placesProxyAfterServerAcrossRebuildsWithoutReorderingOtherEntries() {
        var enabled = new ArrayList<>(List.of("proxy", "fps", "tps", "memory"));
        ProxyDebugEntry.placeAfterServer(enabled, "tps", "proxy");
        ProxyDebugEntry.placeAfterServer(enabled, "tps", "proxy");
        assertEquals(List.of("fps", "tps", "proxy", "memory"), enabled);
    }

    @Test
    void serverAndProxyCanBeHiddenIndependently() {
        for (var visible : List.of(List.of("fps", "proxy"), List.of("fps", "tps"), List.of("fps"))) {
            var enabled = new ArrayList<>(visible);
            ProxyDebugEntry.placeAfterServer(enabled, "tps", "proxy");
            assertEquals(visible, enabled);
        }
    }

    @Test
    void customProfilesDefaultToF3AndKeepExplicitChoicesOnReload() {
        var fps = Identifier.withDefaultNamespace("fps");
        var entries = new HashMap<>(Map.of(fps, DebugScreenEntryStatus.ALWAYS_ON));
        ProxyDebugEntry.restoreVisibility(entries, ProxyDebugEntry.ID, ProxyDebugEntry.OLD_ID);
        assertEquals(DebugScreenEntryStatus.IN_OVERLAY, entries.get(ProxyDebugEntry.ID));
        assertEquals(DebugScreenEntryStatus.ALWAYS_ON, entries.get(fps));

        for (var choice : DebugScreenEntryStatus.values()) {
            entries.put(ProxyDebugEntry.ID, choice);
            ProxyDebugEntry.restoreVisibility(entries, ProxyDebugEntry.ID, ProxyDebugEntry.OLD_ID);
            assertEquals(choice, entries.get(ProxyDebugEntry.ID));
        }
    }

    @Test
    void migratesVisibilityToActiveWithoutOverwritingANewerChoice() {
        var old = Identifier.fromNamespaceAndPath("proxy-router", "proxy-router");
        var active = Identifier.fromNamespaceAndPath("proxy-router", "active");
        var entries = new HashMap<>(Map.of(old, DebugScreenEntryStatus.NEVER));
        ProxyDebugEntry.restoreVisibility(entries, ProxyDebugEntry.ID, ProxyDebugEntry.OLD_ID);
        assertEquals(Map.of(active, DebugScreenEntryStatus.NEVER), entries);

        entries.put(old, DebugScreenEntryStatus.ALWAYS_ON);
        ProxyDebugEntry.restoreVisibility(entries, ProxyDebugEntry.ID, ProxyDebugEntry.OLD_ID);
        assertEquals(Map.of(active, DebugScreenEntryStatus.NEVER), entries);
    }

    @Test
    void addsProxyToBothProfilesWithoutChangingExistingEntries() {
        var fps = Identifier.withDefaultNamespace("fps");
        var other = Identifier.fromNamespaceAndPath("other", "stats");
        var original = Map.of(
                DebugScreenProfile.DEFAULT, Map.of(other, DebugScreenEntryStatus.NEVER),
                DebugScreenProfile.PERFORMANCE, Map.of(fps, DebugScreenEntryStatus.ALWAYS_ON));

        var profiles = ProxyDebugEntry.withDefaults(original, ProxyDebugEntry.ID);

        assertEquals(original.keySet(), profiles.keySet());
        original.forEach((profile, entries) -> {
            var updated = profiles.get(profile);
            assertEquals(DebugScreenEntryStatus.IN_OVERLAY, updated.get(ProxyDebugEntry.ID));
            assertEquals(entries.size() + 1, updated.size());
            assertTrue(updated.entrySet().containsAll(entries.entrySet()));
        });
    }
}
