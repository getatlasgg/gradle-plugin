package gg.getatlas.publish.addon;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Builds the {@code .atlasaddon} package: its {@code addon.toml}, a jar per platform under {@code game/}, and the
 * {@code lua/} and {@code messages/} files of the source folder.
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
    @Optional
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
     * The folder that holds {@code lua/} and {@code messages/}.
     *
     * @return the folder
     */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getSource();

    /**
     * The memory the addon may use on the panel in MB.
     *
     * @return the memory
     */
    @Input
    @Optional
    public abstract Property<Integer> getMemory();

    /**
     * The sites the addon reaches from the panel.
     *
     * @return the host names
     */
    @Input
    public abstract ListProperty<String> getHosts();

    /**
     * The jar for each platform.
     *
     * @return the jars
     */
    @Nested
    public abstract ListProperty<AddonJar> getJars();

    /**
     * The permissions the addon adds.
     *
     * @return the permissions
     */
    @Nested
    public abstract ListProperty<AddonPermission> getPermissions();

    /**
     * The pages the addon draws on the panel.
     *
     * @return the pages
     */
    @Nested
    public abstract ListProperty<AddonPage> getPages();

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

        Map<String, Path> panelFiles = PanelFiles.in(this.getSource().get().getAsFile().toPath());
        boolean panel = panelFiles.containsKey(PanelFiles.MAIN);

        if (jars.isEmpty() && !panel) {
            throw new GradleException("atlas.addon names no jar and has no lua/main.lua; add one with jar(tasks.jar, \"paper\") or write src/addon/lua/main.lua");
        }

        if (!jars.isEmpty() && !this.getMain().isPresent()) {
            throw new GradleException("atlas.addon runs jars, so it names its main class");
        }

        java.util.Optional<Manifest.Game> game = java.util.Optional.of(jars).filter(present -> !present.isEmpty())
                .map(present -> new Manifest.Game(this.getMain().get(), new ArrayList<>(present.keySet()), this.getLibraries().get()));
        java.util.Optional<Manifest.Panel> runs = java.util.Optional.of(panel).filter(Boolean::booleanValue)
                .map(present -> new Manifest.Panel(java.util.Optional.ofNullable(this.getMemory().getOrNull()), this.getHosts().get()));
        List<Manifest.Permission> permissions = this.getPermissions().get().stream()
                .map(permission -> new Manifest.Permission(permission.getKey().get(), permission.getEnglish().get(), permission.getDutch().get())).toList();
        List<Manifest.Page> pages = this.getPages().get().stream()
                .map(page -> new Manifest.Page(page.getName().get(), page.getEnglish().get(), page.getDutch().get(), page.getPlace().get(), page.getIcon().get(), page.getPermission().get())).toList();
        Manifest manifest = new Manifest(this.getAddonId().get(), this.getAddonName().get(), this.getAddonVersion().get(), this.getAtlas().get(), this.getCapabilities().get(), game, runs,
                this.getDepends().get(), permissions, pages);

        this.write(this.getPackage().get().getAsFile().toPath(), manifest, jars, panelFiles);
    }

    private void write(Path target, Manifest manifest, Map<String, Path> jars, Map<String, Path> panelFiles) {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(Files.createDirectories(target.getParent()).resolve(target.getFileName())))) {
            PackageTask.entry(zip, "addon.toml", out -> out.write(manifest.toml().getBytes(StandardCharsets.UTF_8)));

            for (Map.Entry<String, Path> jar : jars.entrySet()) {
                PackageTask.entry(zip, "game/" + jar.getKey() + ".jar", out -> Files.copy(jar.getValue(), out));
            }

            for (Map.Entry<String, Path> file : panelFiles.entrySet()) {
                PackageTask.entry(zip, file.getKey(), out -> Files.copy(file.getValue(), out));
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
