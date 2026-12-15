package dev.novit.mods.proxyrouter.config;

import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ProxyConfigStore implements ProxySettings {
    private final Path path;
    private volatile State state = new State(ProxyConfig.DEFAULT, true);

    public ProxyConfigStore(Path configDirectory) {
        this.path = configDirectory.resolve("proxy-router.json");
    }

    @Override
    public State state() {
        return state;
    }

    @Override
    public synchronized void reload() {
        try {
            state = new State(ProxyConfigJson.decode(Files.readString(path)), true);
        } catch (NoSuchFileException e) {
            state = new State(ProxyConfig.DEFAULT, true);
        } catch (IOException | RuntimeException e) {
            // Parsing exceptions can contain fragments of the file, including credentials.
            LoggerFactory.getLogger(ProxyConfigStore.class).warn("Could not read proxy settings at {}", path);
            state = new State(state.config(), false);
        }
    }

    @Override
    public synchronized void save(ProxyConfig config) throws IOException {
        if (!state.available()) {
            throw new IOException("Reload the configuration before saving");
        }
        var json = ProxyConfigJson.encode(config);
        Files.createDirectories(path.getParent());
        var temporary = Files.createTempFile(path.getParent(), "proxy-router-", ".tmp");
        try {
            Files.writeString(temporary, json);
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            state = new State(config, true);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
