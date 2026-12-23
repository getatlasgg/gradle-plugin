package gg.getatlas.publish.addon;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;

/**
 * A port the game part listens on, which the owner numbers on the install sheet.
 */
public abstract class AddonPort {

    /**
     * The name {@code port(name)} takes, such as {@code query}.
     *
     * @return the name
     */
    @Input
    public abstract Property<String> getName();

    /**
     * The protocol, {@code tcp} or {@code udp}.
     *
     * @return the protocol
     */
    @Input
    public abstract Property<String> getProtocol();

    /**
     * The platform whose servers listen, such as {@code velocity}.
     *
     * @return the platform
     */
    @Input
    public abstract Property<String> getPlatform();

    Manifest.Port manifest() {
        return new Manifest.Port(this.getName().get(), this.getProtocol().get(), this.getPlatform().get());
    }
}
