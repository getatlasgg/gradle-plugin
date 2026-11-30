package gg.getatlas.publish.addon;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;

/**
 * A permission the addon adds, which the role editor offers under the addon's name on network access.
 */
public abstract class AddonPermission {

    /**
     * The key a page or an action names, such as {@code refund}.
     *
     * @return the key
     */
    @Input
    public abstract Property<String> getKey();

    /**
     * The label in English, such as {@code Refund orders}.
     *
     * @return the English label
     */
    @Input
    public abstract Property<String> getEnglish();

    /**
     * The label in Dutch, such as {@code Bestellingen terugbetalen}.
     *
     * @return the Dutch label
     */
    @Input
    public abstract Property<String> getDutch();
}
