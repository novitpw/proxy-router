package dev.novit.mods.proxyrouter.gui;

import dev.novit.mods.proxyrouter.config.Route;
import dev.novit.mods.proxyrouter.net.ProxyCheck;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ProxyTextTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:[0-9]+\\$)?[a-zA-Z%]");

    @Test
    void bundledTranslationsHaveMatchingKeysAndPlaceholders() {
        var english = ProxyText.load("en_us");
        var russian = ProxyText.load("ru_ru");
        assertFalse(english.isEmpty());
        assertEquals(english.keySet(), russian.keySet());
        english.forEach((key, value) -> {
            var translation = russian.get(key);
            assertFalse(value.isBlank() || translation.isBlank(), key);
            assertEquals(placeholders(value), placeholders(translation), key);
        });
    }

    @Test
    void everyCheckResultHasATranslation() {
        var keys = ProxyText.load("en_us").keySet();
        for (var status : ProxyCheck.Status.values()) {
            var key = "proxy-router.check." + status.name().toLowerCase(Locale.ROOT);
            assertTrue(keys.contains(key), key);
        }
    }

    @Test
    void everyModeAndDnsOptionHasTranslations() {
        var keys = ProxyText.load("en_us").keySet();
        for (var mode : Route.Mode.values()) {
            var key = "proxy-router.mode." + mode.name().toLowerCase(Locale.ROOT);
            assertTrue(keys.contains(key), key);
        }
        for (var dns : Route.Dns.values()) {
            var key = "proxy-router.dns." + dns.name().toLowerCase(Locale.ROOT);
            assertTrue(keys.contains(key), key);
            assertTrue(keys.contains(key + ".hint"), key + ".hint");
        }
    }

    private static List<String> placeholders(String text) {
        return PLACEHOLDER.matcher(text).results().map(MatchResult::group).sorted().toList();
    }
}
