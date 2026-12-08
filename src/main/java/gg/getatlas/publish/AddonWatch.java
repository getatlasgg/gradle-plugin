package gg.getatlas.publish;

import gg.getatlas.publish.addon.PanelFiles;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.gradle.api.GradleException;
import org.gradle.api.logging.Logger;

final class AddonWatch {

    private static final long SETTLE_MILLIS = 200;

    private final Releases releases;
    private final String host;
    private final String id;
    private final Path source;
    private final Logger logger;

    AddonWatch(Releases releases, String host, String id, Path source, Logger logger) {
        this.releases = releases;
        this.host = host;
        this.id = id;
        this.source = source;
        this.logger = logger;
    }

    void run(Path shown, boolean installed) {
        try (WatchService watcher = FileSystems.getDefault().newWatchService()) {
            this.register(watcher);
            this.logger.lifecycle("Watching {} for changes", shown);

            if (!installed) {
                this.send(PanelFiles.MAIN);
            }

            while (!Thread.currentThread().isInterrupted()) {
                WatchKey key = watcher.take();

                TimeUnit.MILLISECONDS.sleep(AddonWatch.SETTLE_MILLIS);

                String changed = this.changed(key);

                key.reset();
                this.register(watcher);

                if (changed != null) {
                    this.send(changed);
                }
            }
        } catch (IOException exception) {
            throw new GradleException("watching " + this.source, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void send(String changed) {
        Map<String, Path> files = PanelFiles.in(this.source);

        if (!files.containsKey(PanelFiles.MAIN)) {
            this.logger.lifecycle("{} is missing, so nothing was sent", PanelFiles.MAIN);

            return;
        }

        try {
            String failed = this.releases.reloadAddon(this.id, files, changed);

            this.logger.lifecycle(failed == null ? "Sent " + changed + " to " + this.host + ", reloaded" : "Sent " + changed + " to " + this.host + ", which kept the running version: " + failed);
        } catch (GradleException refused) {
            this.logger.lifecycle(refused.getMessage());
        }
    }

    private String changed(WatchKey key) {
        Path folder = (Path) key.watchable();
        String changed = null;

        for (WatchEvent<?> event : key.pollEvents()) {
            if (event.context() instanceof Path name) {
                String relative = this.source.relativize(folder.resolve(name)).toString().replace('\\', '/');

                if (PanelFiles.holds(relative)) {
                    changed = relative;
                }
            }
        }

        return changed;
    }

    private void register(WatchService watcher) throws IOException {
        if (!Files.isDirectory(this.source)) {
            return;
        }

        try (Stream<Path> folders = Files.walk(this.source)) {
            for (Path folder : folders.filter(Files::isDirectory).toList()) {
                folder.register(watcher, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_DELETE);
            }
        }
    }
}
