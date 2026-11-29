package gg.getatlas.publish;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

/**
 * Uploads the addon package to the panel with a personal token. A version that adds capabilities waits for
 * approval on the panel while the current one keeps running.
 */
@UntrackedTask(because = "the panel decides whether the package changes an addon")
public abstract class PublishAddonTask extends DefaultTask {

    /**
     * The panel's address.
     *
     * @return the panel address
     */
    @Input
    public abstract Property<String> getPanel();

    /**
     * A personal token, kept out of the task's inputs.
     *
     * @return the token
     */
    @Internal
    public abstract Property<String> getToken();

    /**
     * The package {@code atlasAddon} built.
     *
     * @return the package file
     */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getPackage();

    /**
     * Uploads the package if the panel lacks it, then installs it.
     */
    @TaskAction
    public void publish() {
        Panel panel = Panel.of(this.getPanel().getOrElse(""), this.getToken().getOrElse(""));
        MeasuredFile file = MeasuredFile.of(this.getPackage().get().getAsFile().toPath());
        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

        Releases releases = new Releases(panel, client);

        if (!releases.missing(List.of(file.hash())).isEmpty()) {
            this.getLogger().lifecycle("Uploading {}", file.path());
            releases.upload(file);
        }

        this.getLogger().lifecycle(releases.publishAddon(file.hash()));
    }
}
