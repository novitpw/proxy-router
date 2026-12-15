package dev.novit.mods.proxyrouter.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;

final class ConfigParser {
    static final Gson JSON = new GsonBuilder().setPrettyPrinting().setStrictness(Strictness.STRICT).create();

    private ConfigParser() {}

    static JsonObject parse(String json) {
        return JSON.fromJson(json, JsonObject.class);
    }
}
