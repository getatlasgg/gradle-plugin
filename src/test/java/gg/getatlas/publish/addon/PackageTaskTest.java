package gg.getatlas.publish.addon;

import gg.getatlas.publish.AtlasExtension;
import gg.getatlas.publish.AtlasPublishPlugin;
import gg.getatlas.publish.PublishTask;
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
    void aLuaAddonCarriesItsLuaMessagesWebFilesPagesAndSlotsWithoutAGamePart() throws IOException {
        Project project = this.project();
        Path lua = Files.createDirectories(this.folder.resolve("src/addon/lua"));
        Path messages = Files.createDirectories(this.folder.resolve("src/addon/messages"));
        AddonSettings addon = project.getExtensions().getByType(AtlasExtension.class).getAddon();

        Files.writeString(lua.resolve("main.lua"), "atlas.log.info(\"hi\")");
        Files.writeString(lua.resolve("checks.lua"), "return {}");
        Files.writeString(lua.resolve("notes.txt"), "left out");
        Files.writeString(messages.resolve("en.toml"), "down = \"Down\"");
        Files.writeString(Files.createDirectories(this.folder.resolve("src/addon/web")).resolve("map.html"), "<p>map</p>");
        addon.getId().set("acme/uptime");
        addon.getName().set("Uptime");
        addon.getAtlas().set("1.2.0");
        addon.getCapabilities().addAll("network.read", "http.out");
        addon.getMemory().set(32);
        addon.getHosts().add("discord.com");
        addon.getPanelPermissions().addAll("server.power", "template.edit");
        addon.getUploadPermission().set("silence");
        addon.getUploadLargest().set(500);
        addon.permission("silence", permission -> {
            permission.getEnglish().set("Silence alerts");
            permission.getDutch().set("Meldingen stilzetten");
        });
        addon.page("uptime", page -> {
            page.getEnglish().set("Uptime");
            page.getDutch().set("Uptime");
            page.getPlace().set("sidebar");
            page.getIcon().set("pulse");
            page.getPermission().set("server_view");
            page.ui("server.tabs", ui -> {
                ui.getEnglish().set("Uptime");
                ui.getDutch().set("Uptime");
            });
            page.ui("server.header", ui -> {
                ui.getEnglish().set("Check now");
                ui.getDutch().set("Nu controleren");
                ui.getIcon().set("refresh");
                ui.getAction().set("check");
            });
        });
        addon.page("map", page -> {
            page.getEnglish().set("Map");
            page.getDutch().set("Kaart");
            page.getPermission().set("server_view");
            page.ui("server.overview");
        });

        PackageTask task = (PackageTask) project.getTasks().getByName("atlasAddon");

        task.build();

        try (ZipFile zip = new ZipFile(task.getPackage().get().getAsFile())) {
            Assertions.assertEquals(List.of("addon.toml", "lua/checks.lua", "lua/main.lua", "messages/en.toml", "web/map.html"), zip.stream().map(ZipEntry::getName).toList());
            Assertions.assertEquals("""
                    id = "acme/uptime"
                    name = "Uptime"
                    version = "1.4.0"
                    atlas = "1.2.0"
                    capabilities = ["network.read", "http.out"]

                    [panel]
                    memory = 32
                    hosts = ["discord.com"]
                    permissions = ["server.power", "template.edit"]

                    [uploads]
                    permission = "silence"
                    largest = 500

                    [[permissions]]
                    key = "silence"
                    label = { english = "Silence alerts", dutch = "Meldingen stilzetten" }

                    [[pages]]
                    name = "uptime"
                    title = { english = "Uptime", dutch = "Uptime" }
                    place = "sidebar"
                    icon = "pulse"
                    permission = "server_view"

                    [[pages]]
                    name = "map"
                    title = { english = "Map", dutch = "Kaart" }
                    permission = "server_view"

                    [[ui]]
                    slot = "server.tabs"
                    page = "uptime"
                    label = { english = "Uptime", dutch = "Uptime" }

                    [[ui]]
                    slot = "server.header"
                    page = "uptime"
                    label = { english = "Check now", dutch = "Nu controleren" }
                    icon = "refresh"
                    action = "check"

                    [[ui]]
                    slot = "server.overview"
                    page = "map"
                    """, new String(zip.getInputStream(zip.getEntry("addon.toml")).readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void anAddonWithDataCarriesItsMigrationsAndJobs() throws IOException {
        Project project = this.project();
        Path lua = Files.createDirectories(this.folder.resolve("src/addon/lua"));
        Path migrations = Files.createDirectories(this.folder.resolve("src/addon/migrations"));
        AddonSettings addon = project.getExtensions().getByType(AtlasExtension.class).getAddon();

        Files.writeString(lua.resolve("main.lua"), "atlas.log.info(\"hi\")");
        Files.writeString(migrations.resolve("0001_sales.sql"), "create table sales (id bigint primary key)");
        Files.writeString(migrations.resolve("notes.md"), "left out");
        addon.getId().set("acme/regions");
        addon.getName().set("Region tools");
        addon.getAtlas().set("1.2.0");
        addon.getCapabilities().addAll("database", "jobs.run");
        addon.getDatabaseExtensions().add("pg_trgm");
        addon.job("render", job -> {
            job.getTitle().set("Render the map");
            job.getImage().set("ghcr.io/acme/render@sha256:" + "a".repeat(64));
            job.getMemory().set("1g");
            job.getCpus().set(2.0);
            job.getMinutes().set(20);
        });
        addon.job("tidy", job -> job.getImage().set("ghcr.io/acme/tidy@sha256:" + "b".repeat(64)));

        PackageTask task = (PackageTask) project.getTasks().getByName("atlasAddon");

        task.build();

        try (ZipFile zip = new ZipFile(task.getPackage().get().getAsFile())) {
            Assertions.assertEquals(List.of("addon.toml", "lua/main.lua", "migrations/0001_sales.sql"), zip.stream().map(ZipEntry::getName).toList());
            Assertions.assertEquals("""
                    id = "acme/regions"
                    name = "Region tools"
                    version = "1.4.0"
                    atlas = "1.2.0"
                    capabilities = ["database", "jobs.run"]

                    [panel]
                    database_extensions = ["pg_trgm"]

                    [[jobs]]
                    name = "render"
                    title = "Render the map"
                    image = "ghcr.io/acme/render@sha256:%s"
                    memory = "1g"
                    cpus = 2.0
                    minutes = 20

                    [[jobs]]
                    name = "tidy"
                    image = "ghcr.io/acme/tidy@sha256:%s"
                    """.formatted("a".repeat(64), "b".repeat(64)), new String(zip.getInputStream(zip.getEntry("addon.toml")).readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void anAddonCarriesWhatItOffersWhoItTalksToAndTheDatabasesAndPortsItAsksFor() throws IOException {
        Project project = this.project();
        Path jar = Files.writeString(this.folder.resolve("bans.jar"), "classes");
        AddonSettings addon = project.getExtensions().getByType(AtlasExtension.class).getAddon();

        addon.getId().set("acme/bans");
        addon.getName().set("Bans");
        addon.getAtlas().set("0.2.13");
        addon.getMain().set("com.acme.bans.BansAddon");
        addon.jar(jar.toFile(), "velocity", "geyser");
        addon.reach(reach -> {
            reach.offer("ban", offer -> {
                offer.getEnglish().set("Ban a player");
                offer.getDutch().set("Een speler verbannen");
                offer.getIcon().set("gavel");
            });
            reach.talksTo("acme/reports", talk -> {
                talk.getName().set("Reports");
                talk.getEnglish().set("Opens an incident for each ban");
                talk.getDutch().set("Opent een melding per ban");
                talk.getCalls().add("open");
            });
            reach.database("bans", "postgres");
            reach.port("query", "udp", "velocity");
        });

        PackageTask task = (PackageTask) project.getTasks().getByName("atlasAddon");

        task.build();

        try (ZipFile zip = new ZipFile(task.getPackage().get().getAsFile())) {
            Assertions.assertEquals("""
                    id = "acme/bans"
                    name = "Bans"
                    version = "1.4.0"
                    atlas = "0.2.13"
                    capabilities = []

                    [game]
                    main = "com.acme.bans.BansAddon"
                    platforms = ["velocity", "geyser"]

                    [[offers]]
                    name = "ban"
                    title = { english = "Ban a player", dutch = "Een speler verbannen" }
                    icon = "gavel"

                    [[talks]]
                    addon = "acme/reports"
                    name = "Reports"
                    title = { english = "Opens an incident for each ban", dutch = "Opent een melding per ban" }
                    calls = ["open"]
                    events = []

                    [[databases]]
                    name = "bans"
                    engine = "postgres"

                    [[ports]]
                    name = "query"
                    protocol = "udp"
                    platform = "velocity"
                    """, new String(zip.getInputStream(zip.getEntry("addon.toml")).readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void anAddonNeedsAJarOrLua() {
        Project project = this.project();
        AddonSettings addon = project.getExtensions().getByType(AtlasExtension.class).getAddon();

        addon.getId().set("acme/shop");
        addon.getName().set("Shop");
        addon.getAtlas().set("1.2.0");
        addon.getMain().set("com.acme.shop.ShopAddon");

        Assertions.assertThrows(GradleException.class, () -> ((PackageTask) project.getTasks().getByName("atlasAddon")).build());
    }

    @Test
    void aDevBuildOfSettingsCarriesTheMarkedFileAndANewerVersion() throws IOException {
        Project project = this.project();
        Path marked = Files.createDirectories(this.folder.resolve("src/addon/settings/Scoreboard"));
        AddonSettings addon = project.getExtensions().getByType(AtlasExtension.class).getAddon();

        Files.writeString(marked.resolve("config.yml"), "title: \"{atlas:setting.title}\"");
        Files.writeString(this.folder.resolve("src/addon/settings.toml"), "[[settings]]\nplugin = \"Scoreboard\"\n");
        addon.getId().set("acme/board");
        addon.getName().set("Board");
        addon.getAtlas().set("1.2.0");

        PackageTask task = (PackageTask) project.getTasks().getByName("atlasDevAddon");

        task.build();

        Assertions.assertEquals("acme-board-dev.atlasaddon", task.getPackage().get().getAsFile().getName());
        Assertions.assertTrue(((PublishTask) project.getTasks().getByName("atlasDev")).getAddonPackage().isPresent());

        try (ZipFile zip = new ZipFile(task.getPackage().get().getAsFile())) {
            String manifest = new String(zip.getInputStream(zip.getEntry("addon.toml")).readAllBytes(), StandardCharsets.UTF_8);

            Assertions.assertEquals(List.of("addon.toml", "settings/Scoreboard/config.yml"), zip.stream().map(ZipEntry::getName).toList());
            Assertions.assertTrue(manifest.matches("(?s)id = \"acme/board\"\nname = \"Board\"\nversion = \"1\\.4\\.1-dev\\.\\d{14}\".*\n\n\\[\\[settings]]\nplugin = \"Scoreboard\"\n"), manifest);
        }
    }

    @Test
    void atlasDevInstallsNoPackageOutsideAnAddon() {
        Project project = this.project();

        Assertions.assertFalse(((PublishTask) project.getTasks().getByName("atlasDev")).getAddonPackage().isPresent());
    }

    private Project project() {
        Project project = ProjectBuilder.builder().withProjectDir(this.folder.toFile()).build();

        project.setVersion("1.4.0");
        project.getPlugins().apply("java");
        project.getPlugins().apply(AtlasPublishPlugin.class);

        return project;
    }
}
