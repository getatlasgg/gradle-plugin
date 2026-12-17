package gg.getatlas.publish;

import java.net.http.HttpClient;
import java.time.Duration;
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
 * approval on the panel while the current one keeps running. With {@code -Pmarketplace} it sends the package to
 * getatlas.gg for review instead, with a marketplace token.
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
     * Whether the package goes to the marketplace instead of the panel.
     *
     * @return true for the marketplace
     */
    @Input
    public abstract Property<Boolean> getMarketplace();

    /**
     * The marketplace's address.
     *
     * @return the marketplace address
     */
    @Input
    public abstract Property<String> getMarketplaceAddress();

    /**
     * A marketplace token, kept out of the task's inputs.
     *
     * @return the token
     */
    @Internal
    public abstract Property<String> getMarketplaceToken();

    /**
     * The package {@code atlasAddon} built.
     *
     * @return the package file
     */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getPackage();

    /**
     * Sends the package to the marketplace, or uploads it if the panel lacks it and installs it.
     */
    @TaskAction
    public void publish() {
        MeasuredFile file = MeasuredFile.of(this.getPackage().get().getAsFile().toPath());
        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

        if (this.getMarketplace().getOrElse(false)) {
            Marketplace marketplace = Marketplace.of(this.getMarketplaceAddress().getOrElse(Marketplace.ADDRESS), this.getMarketplaceToken().getOrElse(""));

            this.getLogger().lifecycle(marketplace.send(file, client));

            return;
        }

        Panel panel = Panel.of(this.getPanel().getOrElse(""), this.getToken().getOrElse(""));

        this.getLogger().lifecycle(new Releases(panel, client).installAddon(file, this.getLogger()));
    }
}
