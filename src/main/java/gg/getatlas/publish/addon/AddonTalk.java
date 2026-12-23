package gg.getatlas.publish.addon;

import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;

/**
 * Another addon this one calls with {@code addons.call} or hears with {@code addons.on}.
 */
public abstract class AddonTalk {

    /**
     * The other addon's id, such as {@code acme/bans}.
     *
     * @return the id
     */
    @Input
    public abstract Property<String> getAddon();

    /**
     * The other addon's name, which the install sheet shows while it is not installed.
     *
     * @return the name
     */
    @Input
    public abstract Property<String> getName();

    /**
     * Why this addon talks to it in English, such as {@code Bans cheaters it catches}.
     *
     * @return the English title
     */
    @Input
    public abstract Property<String> getEnglish();

    /**
     * Why this addon talks to it in Dutch.
     *
     * @return the Dutch title
     */
    @Input
    public abstract Property<String> getDutch();

    /**
     * The calls this addon makes, such as {@code ban}.
     *
     * @return the call names
     */
    @Input
    public abstract ListProperty<String> getCalls();

    /**
     * The events this addon hears, such as {@code banned}.
     *
     * @return the event names
     */
    @Input
    public abstract ListProperty<String> getEvents();

    Manifest.Talk manifest() {
        return new Manifest.Talk(this.getAddon().get(), this.getName().get(), this.getEnglish().get(), this.getDutch().get(), this.getCalls().get(), this.getEvents().get());
    }
}
