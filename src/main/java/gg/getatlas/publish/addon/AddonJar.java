package gg.getatlas.publish.addon;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;

/**
 * The jar an addon runs on one platform.
 */
public abstract class AddonJar {

    /**
     * The platform: {@code paper}, {@code velocity}, {@code bungeecord} or {@code minestom}.
     *
     * @return the platform
     */
    @Input
    public abstract Property<String> getPlatform();

    /**
     * The jar, which must be exactly one file.
     *
     * @return the jar
     */
    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    public abstract ConfigurableFileCollection getFile();
}
