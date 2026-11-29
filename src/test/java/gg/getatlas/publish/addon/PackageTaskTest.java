package gg.getatlas.publish.addon;

import gg.getatlas.publish.AtlasExtension;
import gg.getatlas.publish.AtlasPublishPlugin;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class PackageTaskTest {

    private static final String MANIFEST = """
            id = "acme/shop"
            name = "Shop \\"deluxe\\""
            version = "1.4.0"
            atlas = "1.2.0"
            capabilities = ["players.move", "services.use"]

            [game]
            main = "com.acme.shop.ShopAddon"
            platforms = ["paper", "velocity"]

            [[depends]]
            id = "acme/economy"
            version = "^2.0.0"
            """;

    @TempDir
    private Path folder;

    @Test
    void thePackageHoldsTheManifestAndAJarPerPlatform() throws IOException {
        Project project = this.project();
        Path jar = Files.writeString(this.folder.resolve("shop.jar"), "classes");
        AddonSettings addon = project.getExtensions().getByType(AtlasExtension.class).getAddon();

        addon.getId().set("acme/shop");
        addon.getName().set("Shop \"deluxe\"");
        addon.getAtlas().set("1.2.0");
        addon.getMain().set("com.acme.shop.ShopAddon");
        addon.getCapabilities().addAll("players.move", "services.use");
        addon.jar(jar.toFile(), "paper", "velocity");
        addon.dependsOn("acme/economy", "^2.0.0");

        PackageTask task = (PackageTask) project.getTasks().getByName("atlasAddon");

        task.build();

        Path built = task.getPackage().get().getAsFile().toPath();

        Assertions.assertEquals("acme-shop-1.4.0.atlasaddon", built.getFileName().toString());

        try (ZipFile zip = new ZipFile(built.toFile())) {
            Assertions.assertEquals(List.of("addon.toml", "game/paper.jar", "game/velocity.jar"), zip.stream().map(ZipEntry::getName).toList());
            Assertions.assertEquals(PackageTaskTest.MANIFEST, new String(zip.getInputStream(zip.getEntry("addon.toml")).readAllBytes(), StandardCharsets.UTF_8));
            Assertions.assertEquals("classes", new String(zip.getInputStream(zip.getEntry("game/paper.jar")).readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void anAddonNeedsAJar() {
        Project project = this.project();
        AddonSettings addon = project.getExtensions().getByType(AtlasExtension.class).getAddon();

        addon.getId().set("acme/shop");
        addon.getName().set("Shop");
        addon.getAtlas().set("1.2.0");
        addon.getMain().set("com.acme.shop.ShopAddon");

        Assertions.assertThrows(GradleException.class, () -> ((PackageTask) project.getTasks().getByName("atlasAddon")).build());
    }

    private Project project() {
        Project project = ProjectBuilder.builder().withProjectDir(this.folder.toFile()).build();

        project.setVersion("1.4.0");
        project.getPlugins().apply("java");
        project.getPlugins().apply(AtlasPublishPlugin.class);

        return project;
    }
}
