package dev.novit.mods.proxyrouter.mixin.compat;

import dev.novit.mods.proxyrouter.gui.ProxyDebugEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(DebugScreenEntries.class)
abstract class DebugScreenEntriesMapMixin {
    @Shadow @Final @Mutable
    public static Map<DebugScreenProfile, Map<Identifier, DebugScreenEntryStatus>> PROFILES;

    @Shadow
    private static Identifier register(Identifier id, DebugScreenEntry entry) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void proxyrouter$register(CallbackInfo ci) {
        ProxyDebugEntry entry = (display, label, value) -> display.addLine(label + ": " + value);
        var key = register(ProxyDebugEntry.ID, entry);
        PROFILES = ProxyDebugEntry.withDefaults(PROFILES, key);
    }
}
