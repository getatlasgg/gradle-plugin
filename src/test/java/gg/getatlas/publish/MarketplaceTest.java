package gg.getatlas.publish;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import org.gradle.api.GradleException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class MarketplaceTest {

    @TempDir
    private Path folder;

    @Test
    void needsAToken() {
        Assertions.assertThrows(GradleException.class, () -> Marketplace.of(Marketplace.ADDRESS, " "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://licensing.example.gg", "licensing.example.gg"})
    void refusesAnAddressThatSendsTheTokenInTheClear(String address) {
        Assertions.assertThrows(GradleException.class, () -> Marketplace.of(address, "atm_secret"));
    }

    @Test
    void sendsThePackageWithTheToken() throws IOException {
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> sent = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);

        server.createContext("/v1/market/versions", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            sent.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

            byte[] body = "{\"addon_id\":\"acme/arena-stats\",\"pending\":\"1.2.0\"}".getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(200, body.length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();

        try {
            Path file = Files.writeString(this.folder.resolve("arena-stats.atlasaddon"), "package bytes");
            Marketplace marketplace = Marketplace.of("http://127.0.0.1:" + server.getAddress().getPort(), "atm_secret");

            Assertions.assertEquals("acme/arena-stats 1.2.0 waits for review on getatlas.gg", marketplace.send(MeasuredFile.of(file), HttpClient.newHttpClient()));
            Assertions.assertEquals("Bearer atm_secret", authorization.get());
            Assertions.assertEquals("package bytes", sent.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void explainsARefusal() {
        JsonObject refusal = new JsonObject();

        refusal.addProperty("reason", "addon_not_newer");

        Assertions.assertEquals("this version was already sent; raise the addon's version", Marketplace.explain(refusal, 400));
        Assertions.assertEquals("getatlas.gg refused the version: HTTP 502", Marketplace.explain(new JsonObject(), 502));
    }
}
