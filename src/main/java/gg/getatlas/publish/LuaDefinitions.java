package gg.getatlas.publish;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.api.GradleException;

final class LuaDefinitions {

    static final String FOLDER = "build/atlas/lua";

    private static final String ROUTE = "/addons/atlas.lua";
    private static final String SETTINGS = """
            {
              "runtime.version": "Lua 5.1",
              "workspace.library": ["%s"],
              "diagnostics.globals": ["atlas"]
            }
            """;

    private LuaDefinitions() {
    }

    static void write(HttpClient client, Panel panel, Path project) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(panel.address() + LuaDefinitions.ROUTE)).GET().build();

        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new GradleException("the panel at " + panel.address() + " has no Lua definitions; it runs an Atlas without Lua addons");
            }

            Path folder = Files.createDirectories(project.resolve(LuaDefinitions.FOLDER));

            Files.writeString(folder.resolve("atlas.lua"), response.body(), StandardCharsets.UTF_8);
            Files.writeString(project.resolve(".luarc.json"), LuaDefinitions.SETTINGS.formatted(LuaDefinitions.FOLDER), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new GradleException("fetching the Lua definitions from " + panel.address(), exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new GradleException("fetching the Lua definitions from " + panel.address(), exception);
        }
    }
}
