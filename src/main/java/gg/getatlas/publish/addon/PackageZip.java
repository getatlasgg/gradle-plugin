package gg.getatlas.publish.addon;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.gradle.api.GradleException;

final class PackageZip {

    private static final long FIXED_TIME = 315_532_800_000L;

    private PackageZip() {
    }

    static void write(Path target, String manifest, Map<String, Path> jars, Map<String, Path> panelFiles) {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(Files.createDirectories(target.getParent()).resolve(target.getFileName())))) {
            PackageZip.entry(zip, "addon.toml", out -> out.write(manifest.getBytes(StandardCharsets.UTF_8)));

            for (Map.Entry<String, Path> jar : jars.entrySet()) {
                PackageZip.entry(zip, "game/" + jar.getKey() + ".jar", out -> Files.copy(jar.getValue(), out));
            }

            for (Map.Entry<String, Path> file : panelFiles.entrySet()) {
                PackageZip.entry(zip, file.getKey(), out -> Files.copy(file.getValue(), out));
            }
        } catch (IOException exception) {
            throw new GradleException("writing " + target, exception);
        }
    }

    private static void entry(ZipOutputStream zip, String name, Content content) throws IOException {
        ZipEntry entry = new ZipEntry(name);

        entry.setTime(PackageZip.FIXED_TIME);
        zip.putNextEntry(entry);
        content.writeTo(zip);
        zip.closeEntry();
    }

    private interface Content {

        void writeTo(OutputStream out) throws IOException;
    }
}
