package gg.getatlas.publish;

import org.gradle.api.provider.Property;

/**
 * How {@code atlasDev} treats the draft it pushes into.
 */
public abstract class DevSettings {

    /**
     * Whether a push starts the draft's dev server, or restarts it when one runs; off by default.
     *
     * @return whether the push runs the draft
     */
    public abstract Property<Boolean> getServer();

    /**
     * What fills {@code {id}} in the dev server's name, such as the commit; a dev server named otherwise is replaced.
     * {@code -Patlas.id} wins for one push.
     *
     * @return the dev server's id
     */
    public abstract Property<String> getId();
}
