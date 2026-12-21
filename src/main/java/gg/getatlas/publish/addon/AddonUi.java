package gg.getatlas.publish.addon;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/**
 * A slot on an Atlas screen that a page fills, such as a tab, a button or a part it replaces.
 */
public abstract class AddonUi {

    /**
     * The slot, such as {@code server.tabs} or {@code template.file.view}.
     *
     * @return the slot
     */
    @Input
    public abstract Property<String> getSlot();

    /**
     * The label in English, which tabs, buttons, menu items and columns need.
     *
     * @return the English label
     */
    @Input
    @Optional
    public abstract Property<String> getEnglish();

    /**
     * The label in Dutch.
     *
     * @return the Dutch label
     */
    @Input
    @Optional
    public abstract Property<String> getDutch();

    /**
     * The icon beside the label, such as {@code cart}.
     *
     * @return the icon
     */
    @Input
    @Optional
    public abstract Property<String> getIcon();

    /**
     * The action a button or menu item runs instead of opening the page, or the one a settings section saves with.
     *
     * @return the action
     */
    @Input
    @Optional
    public abstract Property<String> getAction();
}
