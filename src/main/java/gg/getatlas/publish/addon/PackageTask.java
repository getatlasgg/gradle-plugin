package gg.getatlas.publish.addon;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Builds the {@code .atlasaddon} package: its {@code addon.toml} and a jar per platform under {@code game/}.
 */
@DisableCachingByDefault(because = "copying the jars into a zip is faster than fetching it from a cache")
public abstract class PackageTask extends DefaultTask {

    private static final long FIXED_TIME = 315_532_800_000L;

    /**
     * The addon's id.
     *
     * @return the id
     */
    @Input
    public abstract Property<String> getAddonId();

    /**
     * The addon's name.
     *
     * @return the name
     */
    @Input
    public abstract Property<String> getAddonName();

    /**
     * The addon's version.
     *
     * @return the version
     */
    @Input
    public abstract Property<String> getAddonVersion();

    /**
     * The oldest Atlas panel the addon runs on.
     *
     * @return the Atlas version
     */
    @Input
    public abstract Property<String> getAtlas();

    /**
     * The class that implements {@code AtlasAddon}.
     *
     * @return the main class
     */
    @Input
    public abstract Property<String> getMain();

    /**
     * What the addon may do.
     *
     * @return the capabilities
     */
    @Input
    public abstract ListProperty<String> getCapabilities();

    /**
     * The addons this one needs.
     *
     * @return the dependencies
     */
    @Input
    public abstract MapProperty<String, String> getDepends();

    /**
     * Each library as its Maven coordinates and sha256, separated by a space.
     *
     * @return the libraries
     */
    @Input
    public abstract ListProperty<String> getLibraries();

    /**
     * The jar for each platform.
     *
     * @return the jars
     */
    @Nested
    public abstract ListProperty<AddonJar> getJars();

    /**
     * The package this task writes.
     *
     * @return the package file
     */
    @OutputFile
    public abstract RegularFileProperty getPackage();

    /**
     * Writes the package.
     */
    @TaskAction
    public void build() {
        Map<String, Path> jars = new LinkedHashMap<>();

        for (AddonJar jar : this.getJars().get()) {
            String platform = jar.getPlatform().get();

            if (jars.put(platform, jar.getFile().getSingleFile().toPath()) != null) {
                throw new GradleException("atlas.addon runs two jars on " + platform);
            }
        }

        if (jars.isEmpty()) {
            throw new GradleException("atlas.addon names no jar; add one with jar(tasks.jar, \"paper\")");
        }

        Manifest manifest = new Manifest(this.getAddonId().get(), this.getAddonName().get(), this.getAddonVersion().get(), this.getAtlas().get(), this.getCapabilities().get(),
                this.getMain().get(), new ArrayList<>(jars.keySet()), this.getLibraries().get(), this.getDepends().get());

        this.write(this.getPackage().get().getAsFile().toPath(), manifest, jars);
    }

    private void write(Path target, Manifest manifest, Map<String, Path> jars) {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(Files.createDirectories(target.getParent()).resolve(target.getFileName())))) {
            PackageTask.entry(zip, "addon.toml", out -> out.write(manifest.toml().getBytes(StandardCharsets.UTF_8)));

            for (Map.Entry<String, Path> jar : jars.entrySet()) {
                PackageTask.entry(zip, "game/" + jar.getKey() + ".jar", out -> Files.copy(jar.getValue(), out));
            }
        } catch (IOException exception) {
            throw new GradleException("writing " + target, exception);
        }

        this.getLogger().lifecycle("{} {}  {}", manifest.id(), manifest.version(), target);
    }

    private static void entry(ZipOutputStream zip, String name, Content content) throws IOException {
        ZipEntry entry = new ZipEntry(name);

        entry.setTime(PackageTask.FIXED_TIME);
        zip.putNextEntry(entry);
        content.writeTo(zip);
        zip.closeEntry();
    }

    private interface Content {

        void writeTo(OutputStream out) throws IOException;
    }
}
