package gg.getatlas.publish.addon;

import org.gradle.api.provider.Property;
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
}
