package gg.getatlas.publish.addon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.gradle.api.GradleException;

/**
 * The files of an addon's source folder that the package carries besides its jars, by their path in the package.
 */
public final class PanelFiles {

    /**
     * The file the panel runs first.
     */
    public static final String MAIN = "lua/main.lua";

    private static final String LUA = "lua";
    private static final String MESSAGES = "messages";
    private static final String WEB = "web";
    private static final String MIGRATIONS = "migrations";
    private static final String SETTINGS = "settings";
    private static final String SETTINGS_TABLES = "settings.toml";

    private PanelFiles() {
    }

    /**
     * Lists the {@code .lua} files under {@code lua/}, the {@code .toml} files in {@code messages/}, the {@code .sql}
     * files in {@code migrations/} that build the addon's database and every file under {@code web/}, which an addon's
     * frames load.
     *
     * @param source the source folder, which may not exist
     * @return each file by its path in the package, sorted
     */
    public static Map<String, Path> in(Path source) {
        Map<String, Path> files = new TreeMap<>();

        PanelFiles.collect(files, source, PanelFiles.LUA, ".lua");
        PanelFiles.collect(files, source, PanelFiles.MESSAGES, ".toml");
        PanelFiles.collect(files, source, PanelFiles.MIGRATIONS, ".sql");
        PanelFiles.collect(files, source, PanelFiles.WEB, "");

        return files;
    }

    /**
     * Lists the marked config files under {@code settings/} that settings for another plugin fill in.
     *
     * @param source the source folder, which may not exist
     * @return each file by its path in the package, sorted
     */
    public static Map<String, Path> settings(Path source) {
        Map<String, Path> files = new TreeMap<>();

        PanelFiles.collect(files, source, PanelFiles.SETTINGS, "");

        return files;
    }

    /**
     * Reads the {@code [[settings]]} tables that {@code settings.toml} adds to {@code addon.toml}.
     *
     * @param source the source folder, which may not exist
     * @return the tables, or nothing when the folder has no {@code settings.toml}
     */
    public static String settingsTables(Path source) {
        Path tables = source.resolve(PanelFiles.SETTINGS_TABLES);

        if (!Files.isRegularFile(tables)) {
            return "";
        }

        try {
            return Files.readString(tables);
        } catch (IOException exception) {
            throw new GradleException("reading " + tables, exception);
        }
    }

    /**
     * Whether a path in the source folder is one the package carries.
     *
     * @param relative the path from the source folder, with forward slashes
     * @return whether it is a {@code .lua} file under {@code lua/}, a {@code .toml} file in {@code messages/} or a file
     *     under {@code web/}
     */
    public static boolean holds(String relative) {
        return relative.startsWith(PanelFiles.LUA + "/") && relative.endsWith(".lua") || relative.startsWith(PanelFiles.MESSAGES + "/") && relative.endsWith(".toml") || relative.startsWith(PanelFiles.WEB + "/");
    }

    private static void collect(Map<String, Path> files, Path source, String folder, String extension) {
        Path root = source.resolve(folder);

        if (!Files.isDirectory(root)) {
            return;
        }

        try (Stream<Path> walked = Files.walk(root)) {
            walked.filter(Files::isRegularFile).filter(file -> file.getFileName().toString().endsWith(extension))
                    .forEach(file -> files.put(source.relativize(file).toString().replace('\\', '/'), file));
        } catch (IOException exception) {
            throw new GradleException("reading " + root, exception);
        }
    }
}
