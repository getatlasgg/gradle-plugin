package gg.getatlas.publish.addon;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;

/**
 * A page the addon draws with {@code atlas.pages.draw}.
 */
public abstract class AddonPage {

    /**
     * The name {@code atlas.pages.draw} takes, such as {@code orders}.
     *
     * @return the name
     */
    @Input
    public abstract Property<String> getName();

    /**
     * The title in English.
     *
     * @return the English title
     */
    @Input
    public abstract Property<String> getEnglish();

    /**
     * The title in Dutch.
     *
     * @return the Dutch title
     */
    @Input
    public abstract Property<String> getDutch();

    /**
     * Where the page shows: {@code sidebar}, {@code group}, {@code server} or {@code player}.
     *
     * @return the place
     */
    @Input
    public abstract Property<String> getPlace();

    /**
     * The icon beside its title, such as {@code cart}.
     *
     * @return the icon
     */
    @Input
    public abstract Property<String> getIcon();

    /**
     * Who sees the page: an Atlas permission such as {@code server_view}, or a key the addon adds.
     *
     * @return the permission
     */
    @Input
    public abstract Property<String> getPermission();
}
