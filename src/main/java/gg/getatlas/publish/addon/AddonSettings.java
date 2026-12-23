package gg.getatlas.publish.addon;

import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.DomainObjectSet;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

/**
 * The addon package {@code atlasAddon} builds: what goes into its {@code addon.toml}, which jar runs on each
 * platform, and the Lua that runs on the panel. Libraries come from the {@code addonLibrary} configuration.
 */
public abstract class AddonSettings {

    private final ObjectFactory objects;
    private final DomainObjectSet<AddonJar> jars;
    private final DomainObjectSet<AddonPermission> permissions;
    private final DomainObjectSet<AddonPage> pages;
    private final DomainObjectSet<AddonJob> jobs;
    private final AddonReach reach;

    @Inject
    public AddonSettings(ObjectFactory objects) {
        this.objects = objects;
        this.jars = objects.domainObjectSet(AddonJar.class);
        this.permissions = objects.domainObjectSet(AddonPermission.class);
        this.pages = objects.domainObjectSet(AddonPage.class);
        this.jobs = objects.domainObjectSet(AddonJob.class);
        this.reach = objects.newInstance(AddonReach.class);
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
     * The folder that holds {@code lua/main.lua} and the {@code messages/} files, {@code src/addon} when unset. The
     * addon runs on the panel when {@code lua/main.lua} is there.
     *
     * @return the folder
     */
    public abstract DirectoryProperty getSource();

    /**
     * The memory the addon may use on the panel in MB, 64 when unset and at most 512.
     *
     * @return the memory in MB
     */
    public abstract Property<Integer> getMemory();

    /**
     * The sites the addon reaches with {@code atlas.http}, such as {@code discord.com}; needs {@code http.out}.
     *
     * @return the host names
     */
    public abstract ListProperty<String> getHosts();

    /**
     * The Atlas permissions the addon holds for {@code atlas.panel.call}, such as {@code template.edit}.
     *
     * @return the permission names
     */
    public abstract ListProperty<String> getPanelPermissions();

    /**
     * The trusted Postgres extensions the addon's own database gets, such as {@code pg_trgm}; needs {@code database}.
     *
     * @return the extension names
     */
    public abstract ListProperty<String> getDatabaseExtensions();

    /**
     * The permission a person needs to upload files into the addon's own files, such as {@code addon_manage} or one of
     * the addon's own permission keys; uploads stay closed when unset.
     *
     * @return the permission
     */
    public abstract Property<String> getUploadPermission();

    /**
     * The largest file a person may upload in MB, at most 512.
     *
     * @return the size in MB
     */
    public abstract Property<Integer> getUploadLargest();

    /**
     * The jar for each platform.
     *
     * @return the jars
     */
    public DomainObjectSet<AddonJar> getJars() {
        return this.jars;
    }

    /**
     * The permissions the addon adds.
     *
     * @return the permissions
     */
    public DomainObjectSet<AddonPermission> getPermissions() {
        return this.permissions;
    }

    /**
     * The pages the addon draws on the panel.
     *
     * @return the pages
     */
    public DomainObjectSet<AddonPage> getPages() {
        return this.pages;
    }

    /**
     * The container jobs the addon runs on nodes.
     *
     * @return the jobs
     */
    public DomainObjectSet<AddonJob> getJobs() {
        return this.jobs;
    }

    /**
     * What the addon offers other addons, the addons it talks to, and the network databases and ports it asks for.
     *
     * @return the reach
     */
    public AddonReach getReach() {
        return this.reach;
    }

    /**
     * Configures what the addon offers, the addons it talks to, and the network databases and ports it asks for.
     *
     * @param action the configuration
     */
    public void reach(Action<? super AddonReach> action) {
        action.execute(this.reach);
    }

    /**
     * Adds a permission that the addon's pages and actions can require.
     *
     * @param key the key, such as {@code refund}
     * @param configure sets its English and Dutch label
     */
    public void permission(String key, Action<? super AddonPermission> configure) {
        AddonPermission permission = this.objects.newInstance(AddonPermission.class);

        permission.getKey().set(key);
        configure.execute(permission);
        this.permissions.add(permission);
    }

    /**
     * Adds a page that {@code lua/main.lua} draws with {@code atlas.pages.draw}.
     *
     * @param name the page's name, such as {@code orders}
     * @param configure sets its titles, place, icon and permission
     */
    public void page(String name, Action<? super AddonPage> configure) {
        AddonPage page = this.objects.newInstance(AddonPage.class);

        page.getName().set(name);
        configure.execute(page);
        this.pages.add(page);
    }

    /**
     * Adds a container job that {@code lua/main.lua} starts with {@code atlas.jobs.run}.
     *
     * @param name the job's name, such as {@code render}
     * @param configure sets its image, title, memory, cpus and minutes
     */
    public void job(String name, Action<? super AddonJob> configure) {
        AddonJob job = this.objects.newInstance(AddonJob.class);

        job.getName().set(name);
        configure.execute(job);
        this.jobs.add(job);
    }

    /**
     * Runs a jar on one or more platforms.
     *
     * @param jar anything {@code files()} accepts that holds one file, such as a jar task
     * @param platforms {@code paper}, {@code velocity}, {@code bungeecord}, {@code minestom} or {@code geyser}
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
