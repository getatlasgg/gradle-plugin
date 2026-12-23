package gg.getatlas.publish;

import gg.getatlas.publish.addon.AddonSettings;
import gg.getatlas.publish.addon.Libraries;
import gg.getatlas.publish.addon.PackageTask;
import java.util.Locale;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.tasks.TaskProvider;

/**
 * Adds the {@code atlas} extension, the {@code atlasPublish} task that sends its release to the panel, the
 * {@code atlasDev} task that pushes the same files into the token owner's drafts, and the {@code atlasAddon} and
 * {@code atlasPublishAddon} tasks that build an addon package and install it on the panel. With an addon's
 * {@code lua/main.lua} in place, {@code atlasDev} also watches the addon's folder and reloads it on the panel on save.
 */
public final class AtlasPublishPlugin implements Plugin<Project> {

    private static final int ID_LENGTH = 63;

    @Override
    public void apply(Project project) {
        ProviderFactory providers = project.getProviders();
        AtlasExtension atlas = project.getExtensions().create("atlas", AtlasExtension.class);

        atlas.getPanel().convention(providers.environmentVariable("ATLAS_PANEL").orElse(providers.gradleProperty("atlasPanel")));
        atlas.getToken().convention(providers.environmentVariable("ATLAS_TOKEN").orElse(providers.gradleProperty("atlasToken")));
        atlas.getDraft().convention(false);
        atlas.getDev().getServer().convention(false);

        project.getTasks().register("atlasPublish", PublishTask.class, task -> {
            AtlasPublishPlugin.connect(task, atlas);
            task.setDescription("Publishes the release to the templates on the Atlas panel.");
            task.getTag().set(atlas.getTag());
            task.getLink().set(atlas.getLink());
            task.getDraft().set(atlas.getDraft());
        });

        project.getTasks().register("atlasDev", PublishTask.class, task -> {
            AtlasPublishPlugin.connect(task, atlas);
            task.setDescription("Pushes the files into your drafts on the Atlas panel.");
            task.getDev().set(true);
            task.getServer().set(atlas.getDev().getServer());
            task.getDraftName().set(providers.gradleProperty("atlas.draft"));
            task.getServerId().set(providers.gradleProperty("atlas.id").orElse(atlas.getDev().getId()).map(AtlasPublishPlugin::serverId));
            task.getRestart().set(providers.gradleProperty("atlas.restart").map(value -> !value.equals("false")));
            task.getAddonSource().set(atlas.getAddon().getSource());
            task.getAddonId().set(atlas.getAddon().getId());
            task.getProjectDirectory().set(project.getLayout().getProjectDirectory());
        });

        AtlasPublishPlugin.addon(project, atlas);
    }

    private static void addon(Project project, AtlasExtension atlas) {
        ProviderFactory providers = project.getProviders();
        AddonSettings addon = atlas.getAddon();
        Configuration libraries = project.getConfigurations().create("addonLibrary", configuration -> {
            configuration.setCanBeConsumed(false);
            configuration.setDescription("Libraries the panel fetches from Maven Central for the addon.");
        });

        project.getPlugins().withId("java", java -> project.getConfigurations().named("compileOnly").configure(compile -> compile.extendsFrom(libraries)));
        addon.getVersion().convention(project.provider(() -> project.getVersion().toString()));
        addon.getSource().convention(project.getLayout().getProjectDirectory().dir("src/addon"));

        TaskProvider<PackageTask> packaged = project.getTasks().register("atlasAddon", PackageTask.class, task -> {
            AtlasPublishPlugin.pack(task, addon, libraries);
            task.setGroup("build");
            task.setDescription("Builds the addon package.");
            task.getPackage().set(project.getLayout().getBuildDirectory().file(addon.getId().zip(addon.getVersion(), (id, version) -> "atlas/" + id.replace('/', '-') + "-" + version + ".atlasaddon")));
        });
        TaskProvider<PackageTask> development = project.getTasks().register("atlasDevAddon", PackageTask.class, task -> {
            AtlasPublishPlugin.pack(task, addon, libraries);
            task.setDescription("Builds the addon package that atlasDev installs.");
            task.getDevelopment().set(true);
            task.getOutputs().upToDateWhen(unused -> false);
            task.getPackage().set(project.getLayout().getBuildDirectory().file(addon.getId().map(id -> "atlas/" + id.replace('/', '-') + "-dev.atlasaddon")));
        });

        project.getTasks().named("atlasDev", PublishTask.class).configure(task -> task.getAddonPackage().set(addon.getId().flatMap(id -> development.flatMap(PackageTask::getPackage))));

        project.getTasks().register("atlasPublishAddon", PublishAddonTask.class, task -> {
            task.setGroup("publishing");
            task.setDescription("Installs the addon package on the Atlas panel, or with -Pmarketplace sends it to getatlas.gg for review.");
            task.getPanel().set(atlas.getPanel());
            task.getToken().set(atlas.getToken());
            task.getMarketplace().set(providers.gradleProperty("marketplace").map(value -> !value.equals("false")).orElse(false));
            task.getMarketplaceAddress().set(providers.environmentVariable("ATLAS_MARKETPLACE").orElse(providers.gradleProperty("atlasMarketplace")).orElse(Marketplace.ADDRESS));
            task.getMarketplaceToken().set(providers.environmentVariable("ATLAS_MARKETPLACE_TOKEN").orElse(providers.gradleProperty("atlasMarketplaceToken")));
            task.getPackage().set(packaged.flatMap(PackageTask::getPackage));
        });
    }

    private static void pack(PackageTask task, AddonSettings addon, Configuration libraries) {
        task.getAddonId().set(addon.getId());
        task.getAddonName().set(addon.getName());
        task.getAddonVersion().set(addon.getVersion());
        task.getAtlas().set(addon.getAtlas());
        task.getMain().set(addon.getMain());
        task.getCapabilities().set(addon.getCapabilities());
        task.getDepends().set(addon.getDepends());
        task.getLibraries().set(libraries.getIncoming().getArtifacts().getResolvedArtifacts().map(Libraries::listed));
        task.getJars().addAll(addon.getJars());
        task.getPermissions().addAll(addon.getPermissions());
        task.getPages().addAll(addon.getPages());
        task.getJobs().addAll(addon.getJobs());
        task.getReach().set(addon.getReach());
        task.getSource().set(addon.getSource());
        task.getMemory().set(addon.getMemory());
        task.getHosts().set(addon.getHosts());
        task.getPanelPermissions().set(addon.getPanelPermissions());
        task.getDatabaseExtensions().set(addon.getDatabaseExtensions());
        task.getUploadPermission().set(addon.getUploadPermission());
        task.getUploadLargest().set(addon.getUploadLargest());
    }

    private static void connect(PublishTask task, AtlasExtension atlas) {
        task.setGroup("publishing");
        task.getPanel().set(atlas.getPanel());
        task.getToken().set(atlas.getToken());
        task.getEntries().addAll(atlas.getEntries());
    }

    private static String serverId(String value) {
        String id = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");

        return id.substring(0, Math.min(id.length(), AtlasPublishPlugin.ID_LENGTH)).replaceAll("-+$", "");
    }
}
