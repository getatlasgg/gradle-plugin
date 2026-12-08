package gg.getatlas.publish;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import gg.getatlas.publish.addon.PanelFiles;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

/**
 * Sends the release to the panel, which publishes it or puts it in drafts, or pushes the files into the token
 * owner's drafts.
 */
@UntrackedTask(because = "the panel decides whether a release changes a template")
public abstract class PublishTask extends DefaultTask {

    private static final String DEVELOPMENT = "(devel)";
    private static final String UNSTAMPED = "0.0.0";

    /**
     * The panel's address.
     *
     * @return the panel address
     */
    @Input
    public abstract Property<String> getPanel();

    /**
     * The publish token, kept out of the task's inputs.
     *
     * @return the token
     */
    @Internal
    public abstract Property<String> getToken();

    /**
     * The release's tag.
     *
     * @return the tag
     */
    @Input
    @Optional
    public abstract Property<String> getTag();

    /**
     * The link to the release's source.
     *
     * @return the link
     */
    @Input
    @Optional
    public abstract Property<String> getLink();

    /**
     * Has no effect, since every release lands in a draft per template.
     *
     * @return whether the release is a draft
     */
    @Input
    @Optional
    public abstract Property<Boolean> getDraft();

    /**
     * Whether the files go into the token owner's drafts instead of a release.
     *
     * @return whether this is a dev push
     */
    @Input
    @Optional
    public abstract Property<Boolean> getDev();

    /**
     * Whether a dev push starts or restarts the draft's dev server.
     *
     * @return whether the push runs the draft
     */
    @Input
    @Optional
    public abstract Property<Boolean> getServer();

    /**
     * A draft a dev push uses instead of the one the owner last worked in.
     *
     * @return the draft's name
     */
    @Input
    @Optional
    public abstract Property<String> getDraftName();

    /**
     * What fills {@code {id}} in the name of the dev server a push starts.
     *
     * @return the dev server's id
     */
    @Input
    @Optional
    public abstract Property<String> getServerId();

    /**
     * Whether a dev push restarts its dev servers even where a reload would swap the classes in.
     *
     * @return whether the push restarts
     */
    @Input
    @Optional
    public abstract Property<Boolean> getRestart();

    /**
     * The folder that holds the addon's {@code lua/main.lua}, which a dev push then watches and reloads on save.
     *
     * @return the folder
     */
    @Internal
    public abstract DirectoryProperty getAddonSource();

    /**
     * The id of the addon a dev push reloads.
     *
     * @return the id
     */
    @Input
    @Optional
    public abstract Property<String> getAddonId();

    /**
     * The addon package a dev push installs before it watches, so Java parts and settings reach the panel too.
     *
     * @return the package file
     */
    @InputFile
    @Optional
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getAddonPackage();

    /**
     * The project folder, to name the watched folder from.
     *
     * @return the folder
     */
    @Internal
    public abstract DirectoryProperty getProjectDirectory();

    /**
     * The files of the release.
     *
     * @return the entries
     */
    @Nested
    public abstract ListProperty<ReleaseEntry> getEntries();

    /**
     * Uploads the files the panel lacks, then publishes the release.
     */
    @TaskAction
    public void publish() {
        Panel panel = Panel.of(this.getPanel().getOrElse(""), this.getToken().getOrElse(""));
        String tag = this.getTag().getOrElse("");
        boolean dev = this.getDev().getOrElse(false);
        boolean watches = dev && this.getAddonSource().isPresent() && Files.isRegularFile(this.getAddonSource().get().getAsFile().toPath().resolve(PanelFiles.MAIN));
        boolean installs = dev && this.getAddonPackage().isPresent();

        if (!watches && !installs && (this.getEntries().get().isEmpty() || !dev && tag.isBlank())) {
            throw new GradleException("set atlas.tag and name at least one file with atlas.publish(template, path, file)");
        }

        Map<String, MeasuredFile> files = new LinkedHashMap<>();
        JsonArray entries = new JsonArray();

        for (ReleaseEntry entry : this.getEntries().get()) {
            MeasuredFile file = MeasuredFile.of(entry.getFile().getSingleFile().toPath());
            JsonObject named = new JsonObject();

            named.addProperty("template", entry.getTemplate().get());
            named.addProperty("path", entry.getPath().get());
            named.addProperty("sha256", file.hash());
            files.put(file.hash(), file);
            entries.add(named);
        }

        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

        Releases releases = new Releases(panel, client);

        if (!this.getEntries().get().isEmpty()) {
            this.release(releases, files, entries, dev, tag);
        }

        if (installs) {
            this.getLogger().lifecycle(releases.installAddon(MeasuredFile.of(this.getAddonPackage().get().getAsFile().toPath()), this.getLogger()));
        }

        if (watches) {
            Path project = this.getProjectDirectory().get().getAsFile().toPath();
            Path source = this.getAddonSource().get().getAsFile().toPath();

            LuaDefinitions.write(client, panel, project);
            new AddonWatch(releases, panel.address().getHost(), this.getAddonId().get(), source, this.getLogger()).run(project.relativize(source), installs);
        }
    }

    private void release(Releases releases, Map<String, MeasuredFile> files, JsonArray entries, boolean dev, String tag) {
        for (String hash : releases.missing(files.keySet())) {
            MeasuredFile file = files.get(hash);

            if (file != null) {
                this.getLogger().lifecycle("Uploading {}", file.path());
                releases.upload(file);
            }
        }

        JsonObject request = new JsonObject();

        request.add(dev ? "dev" : "release", dev ? this.push() : this.release(tag));
        request.add("entries", entries);
        request.addProperty("draft", this.getDraft().getOrElse(false));
        request.addProperty("cliVersion", PublishTask.clientVersion());

        for (String line : releases.publish(request, tag)) {
            this.getLogger().lifecycle(line);
        }
    }

    private JsonObject release(String tag) {
        JsonObject release = new JsonObject();

        release.addProperty("tag", tag);

        if (this.getLink().isPresent() && !this.getLink().get().isBlank()) {
            release.addProperty("link", this.getLink().get().strip());
        }

        return release;
    }

    private JsonObject push() {
        JsonObject push = new JsonObject();

        push.addProperty("server", this.getServer().getOrElse(false));
        push.addProperty("restart", this.getRestart().getOrElse(false));

        if (this.getDraftName().isPresent() && !this.getDraftName().get().isBlank()) {
            push.addProperty("draft", this.getDraftName().get().strip());
        }

        if (this.getServerId().isPresent() && !this.getServerId().get().isBlank()) {
            push.addProperty("id", this.getServerId().get().strip());
        }

        return push;
    }

    private static String clientVersion() {
        String version = PublishTask.class.getPackage().getImplementationVersion();

        if (version == null || version.equals(PublishTask.UNSTAMPED)) {
            return PublishTask.DEVELOPMENT;
        }

        return "v" + version;
    }
}
