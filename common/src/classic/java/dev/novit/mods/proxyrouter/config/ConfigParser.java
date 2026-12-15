package dev.novit.mods.proxyrouter.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;

final class ConfigParser {
    static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigParser() {}

    static JsonObject parse(String json) {
        // Gson 2.10.1 temporarily enables lenient mode in fromJson().
        try (var reader = JSON.newJsonReader(new StringReader(json))) {
            var root = JSON.getAdapter(JsonObject.class).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IllegalArgumentException("Trailing data after configuration");
            }
            return root;
        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid proxy configuration", e);
        }
    }
}
