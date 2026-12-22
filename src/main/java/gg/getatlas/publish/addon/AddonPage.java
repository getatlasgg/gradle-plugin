package gg.getatlas.publish.addon;

import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.Optional;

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
     * Where the page shows: {@code sidebar}, {@code rail}, {@code group}, {@code server} or {@code player}; unset
     * when only its slots place it.
     *
     * @return the place
     */
    @Input
    @Optional
    public abstract Property<String> getPlace();

    /**
     * The icon beside its title, such as {@code cart}, which a page with a place needs.
     *
     * @return the icon
     */
    @Input
    @Optional
    public abstract Property<String> getIcon();

    /**
     * Who sees the page: an Atlas permission such as {@code server_view}, or a key the addon adds.
     *
     * @return the permission
     */
    @Input
    public abstract Property<String> getPermission();

    /**
     * The slots on Atlas screens the page fills.
     *
     * @return the slots
     */
    @Nested
    public abstract ListProperty<AddonUi> getUi();

    /**
     * Fills a slot that needs no label, such as a section or a part the page replaces.
     *
     * @param slot the slot, such as {@code template.file.view}
     */
    public void ui(String slot) {
        this.ui(slot, ui -> {
        });
    }

    /**
     * Fills a slot on an Atlas screen.
     *
     * @param slot the slot, such as {@code server.tabs}
     * @param configure sets its labels, icon and action
     */
    public void ui(String slot, Action<? super AddonUi> configure) {
        AddonUi ui = this.getObjects().newInstance(AddonUi.class);

        ui.getSlot().set(slot);
        configure.execute(ui);
        this.getUi().add(ui);
    }

    @Inject
    protected abstract ObjectFactory getObjects();
}
