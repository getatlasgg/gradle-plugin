package gg.getatlas.publish.addon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.gradle.api.GradleException;

/**
 * The files of an addon's source folder that run on the panel, by their path in the package.
 */
public final class PanelFiles {

    /**
     * The file the panel runs first.
     */
    public static final String MAIN = "lua/main.lua";

    private static final String LUA = "lua";
    private static final String MESSAGES = "messages";

    private PanelFiles() {
    }

    /**
     * Lists the {@code .lua} files under {@code lua/} and the {@code .toml} files in {@code messages/}.
     *
     * @param source the source folder, which may not exist
     * @return each file by its path in the package, sorted
     */
    public static Map<String, Path> in(Path source) {
        Map<String, Path> files = new TreeMap<>();

        PanelFiles.collect(files, source, PanelFiles.LUA, ".lua");
        PanelFiles.collect(files, source, PanelFiles.MESSAGES, ".toml");

        return files;
    }

    /**
     * Whether a path in the source folder is one the package carries.
     *
     * @param relative the path from the source folder, with forward slashes
     * @return whether it is a {@code .lua} file under {@code lua/} or a {@code .toml} file in {@code messages/}
     */
    public static boolean holds(String relative) {
        return relative.startsWith(PanelFiles.LUA + "/") && relative.endsWith(".lua") || relative.startsWith(PanelFiles.MESSAGES + "/") && relative.endsWith(".toml");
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
