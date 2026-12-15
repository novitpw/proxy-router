package dev.novit.mods.proxyrouter.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class ProxyText {
    private static final Map<String, String> ENGLISH = load("en_us");
    private static final Map<String, String> RUSSIAN = load("ru_ru");

    private ProxyText() {}

    public static MutableComponent get(String key, Object... args) {
        // Some loaders do not register mod resources with the game's language manager.
        var language = Minecraft.getInstance().getLanguageManager().getSelected();
        var fallback = ENGLISH.getOrDefault(key, key);
        if ("ru_ru".equals(language)) {
            fallback = RUSSIAN.getOrDefault(key, fallback);
        }
        return Component.translatableWithFallback(key, fallback, args);
    }

    static MutableComponent error(String name) {
        var key = "proxy-router.error." + name;
        return switch (name) {
            case "read" -> get(key, get("proxy-router.reload"));
            case "proxy" -> get(key, get("proxy-router.proxy.example"));
            default -> get(key);
        };
    }

    static Map<String, String> load(String locale) {
        var translations = new HashMap<String, String>();
        try (var input = ProxyText.class.getResourceAsStream("/assets/proxy-router/lang/" + locale + ".json")) {
            if (input != null) {
                Language.loadFromJson(input, translations::put);
            }
        } catch (IOException e) {
            LoggerFactory.getLogger(ProxyText.class).warn("Could not read the bundled proxy translations for {}", locale);
        }
        return Map.copyOf(translations);
    }
}
