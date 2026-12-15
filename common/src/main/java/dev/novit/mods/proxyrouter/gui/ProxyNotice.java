package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.Minecraft;

public final class ProxyNotice extends TimedToast {
    private final Kind kind;

    private ProxyNotice(Minecraft minecraft, Kind kind) {
        super(minecraft, ProxyText.get(kind.title), ProxyText.get(kind.message), kind.duration);
        this.kind = kind;
    }

    static void showSaved(Minecraft minecraft) {
        show(minecraft, Kind.SAVED);
    }

    public static void showTimeout(Minecraft minecraft) {
        show(minecraft, Kind.TIMEOUT);
    }

    @Override
    public Object getToken() {
        return kind;
    }

    private static void show(Minecraft minecraft, Kind kind) {
        var toasts = ScreenNavigation.toasts(minecraft);
        if (toasts.getToast(ProxyNotice.class, kind) == null) {
            toasts.addToast(new ProxyNotice(minecraft, kind));
        }
    }

    private enum Kind {
        SAVED("proxy-router.saved.title", "proxy-router.saved", 2500),
        TIMEOUT("proxy-router.timeout.title", "proxy-router.timeout.message", 4000);

        private final String title;
        private final String message;
        private final int duration;

        Kind(String title, String message, int duration) {
            this.title = title;
            this.message = message;
            this.duration = duration;
        }
    }
}
