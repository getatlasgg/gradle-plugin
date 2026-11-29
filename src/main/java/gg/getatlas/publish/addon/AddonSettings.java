package gg.getatlas.publish.addon;

import javax.inject.Inject;
import org.gradle.api.DomainObjectSet;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

/**
 * The addon package {@code atlasAddon} builds: what goes into its {@code addon.toml} and which jar runs on each
 * platform. Libraries come from the {@code addonLibrary} configuration.
 */
public abstract class AddonSettings {

    private final ObjectFactory objects;
    private final DomainObjectSet<AddonJar> jars;

    @Inject
    public AddonSettings(ObjectFactory objects) {
        this.objects = objects;
        this.jars = objects.domainObjectSet(AddonJar.class);
    }

    /**
     * The author and the addon's name joined by a slash, such as {@code acme/shop}.
     *
     * @return the id
     */
    public abstract Property<String> getId();

    /**
     * The name the panel shows, such as {@code Shop}.
     *
     * @return the name
     */
    public abstract Property<String> getName();

    /**
     * The addon's version, such as {@code 1.4.0}; the project's version when unset.
     *
     * @return the version
     */
    public abstract Property<String> getVersion();

    /**
     * The oldest Atlas panel the addon runs on, such as {@code 1.2.0}.
     *
     * @return the Atlas version
     */
    public abstract Property<String> getAtlas();

    /**
     * The class that implements {@code AtlasAddon}.
     *
     * @return the main class
     */
    public abstract Property<String> getMain();

    /**
     * What the addon may do, such as {@code players.move}; the panel asks for approval before a version adds one.
     *
     * @return the capabilities
     */
    public abstract ListProperty<String> getCapabilities();

    /**
     * The addons this one needs, by id, with a version such as {@code ^2.0.0} or {@code 2.1.0}.
     *
     * @return the dependencies
     */
    public abstract MapProperty<String, String> getDepends();

    /**
     * The jar for each platform.
     *
     * @return the jars
     */
    public DomainObjectSet<AddonJar> getJars() {
        return this.jars;
    }

    /**
     * Runs a jar on one or more platforms.
     *
     * @param jar anything {@code files()} accepts that holds one file, such as a jar task
     * @param platforms {@code paper}, {@code velocity}, {@code bungeecord} or {@code minestom}
     */
    public void jar(Object jar, String... platforms) {
        for (String platform : platforms) {
            AddonJar entry = this.objects.newInstance(AddonJar.class);

            entry.getPlatform().set(platform);
            entry.getFile().from(jar);
            this.jars.add(entry);
        }
    }

    /**
     * Needs another addon at a version such as {@code ^2.0.0}, which allows any later 2.x, or an exact
     * {@code 2.1.0}.
     *
     * @param id the other addon's id
     * @param version the versions it allows
     */
    public void dependsOn(String id, String version) {
        this.getDepends().put(id, version);
    }
}
