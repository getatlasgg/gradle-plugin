package gg.getatlas.publish.addon;

import java.nio.file.Path;
import javax.inject.Inject;
import org.gradle.api.file.ProjectLayout;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/**
 * A container image the addon runs on a node with {@code atlas.jobs.run}; needs {@code jobs.run}.
 */
public abstract class AddonJob {

    /**
     * The name {@code atlas.jobs.run} takes, such as {@code render}.
     *
     * @return the name
     */
    @Input
    public abstract Property<String> getName();

    /**
     * The title the addon's sheet shows, such as {@code Render the map}.
     *
     * @return the title
     */
    @Input
    @Optional
    public abstract Property<String> getTitle();

    /**
     * The image pinned by digest, such as {@code ghcr.io/acme/render@sha256:...}.
     *
     * @return the image
     */
    @Input
    public abstract Property<String> getImage();

    /**
     * The memory the job may use, such as {@code 512m} or {@code 2g}, 512 MB when unset.
     *
     * @return the memory
     */
    @Input
    @Optional
    public abstract Property<String> getMemory();

    /**
     * The cores the job may use, such as {@code 2} or {@code 0.5}, one when unset.
     *
     * @return the cores
     */
    @Input
    @Optional
    public abstract Property<Double> getCpus();

    /**
     * How long the job may run in minutes, 30 when unset and at most a day.
     *
     * @return the minutes
     */
    @Input
    @Optional
    public abstract Property<Integer> getMinutes();

    /**
     * Takes the image from {@code jobs/<name>/Dockerfile} beside the build file. CI pushes it to
     * {@code <registry>/addon-<folder>-<name>} tagged with a hash of that job folder, and the package pins the
     * digest the registry holds for that tag. A Gradle property {@code atlasJobImage.<name>} names the image instead.
     *
     * @param registry where CI pushes the image, such as {@code ghcr.io/acme}
     */
    public void fromFolder(String registry) {
        String name = this.getName().get();
        Path addon = this.getLayout().getProjectDirectory().getAsFile().toPath();
        String repository = registry + "/addon-" + addon.getFileName() + "-" + name;

        this.getImage().set(this.getProviders().gradleProperty("atlasJobImage." + name)
                .orElse(this.getProviders().provider(() -> JobImages.pinned(repository, addon.resolve("jobs").resolve(name)))));
    }

    @Inject
    protected abstract ProjectLayout getLayout();

    @Inject
    protected abstract ProviderFactory getProviders();

    Manifest.Job manifest() {
        return new Manifest.Job(this.getName().get(), this.getTitle().getOrElse(""), this.getImage().get(), this.getMemory().getOrElse(""),
                java.util.Optional.ofNullable(this.getCpus().getOrNull()), java.util.Optional.ofNullable(this.getMinutes().getOrNull()));
    }
}
