package gg.getatlas.publish.addon;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/**
 * A call the addon answers with {@code atlas.offer} for addons that talk to it.
 */
public abstract class AddonOffer {

    /**
     * The call's name, such as {@code ban}.
     *
     * @return the name
     */
    @Input
    public abstract Property<String> getName();

    /**
     * The title in English, such as {@code Ban a player}.
     *
     * @return the English title
     */
    @Input
    public abstract Property<String> getEnglish();

    /**
     * The title in Dutch, such as {@code Een speler verbannen}.
     *
     * @return the Dutch title
     */
    @Input
    public abstract Property<String> getDutch();

    /**
     * The icon a schedule step shows, such as {@code gavel}.
     *
     * @return the icon
     */
    @Input
    @Optional
    public abstract Property<String> getIcon();

    Manifest.Offer manifest() {
        return new Manifest.Offer(this.getName().get(), this.getEnglish().get(), this.getDutch().get(), this.getIcon().getOrElse(""));
    }
}
