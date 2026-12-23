package gg.getatlas.publish.addon;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;

/**
 * A network database the install makes and links to the groups where the game part runs.
 */
public abstract class AddonDatabase {

    /**
     * The name {@code database(name)} takes, such as {@code bans}.
     *
     * @return the name
     */
    @Input
    public abstract Property<String> getName();

    /**
     * The engine, {@code postgres} or {@code valkey}.
     *
     * @return the engine
     */
    @Input
    public abstract Property<String> getEngine();

    Manifest.Database manifest() {
        return new Manifest.Database(this.getName().get(), this.getEngine().get());
    }
}
