package gg.getatlas.publish;

import com.google.gson.JsonObject;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.gradle.api.GradleException;

record Marketplace(URI address, String token) {

    static final String ADDRESS = "https://licensing.getatlas.gg";

    private static final String UNSET = "set atlasMarketplaceToken to a marketplace token from getatlas.gg under Developer › Overview";
    private static final String NOT_HTTPS = "set ATLAS_MARKETPLACE or atlasMarketplace to an https address";
    private static final Map<String, String> EXPLANATIONS = Map.of(
        "unauthenticated", "getatlas.gg does not know this marketplace token; make a new one under Developer › Overview",
        "license_closed", "your account has no developer access on getatlas.gg",
        "addon_not_newer", "this version was already sent; raise the addon's version",
        "addon_not_yours", "the addon id must start with your author name",
        "addon_taken", "another developer owns this addon id",
        "addon_signed", "send the unsigned package; Atlas signs it once it is approved",
        "addon_too_large", "the package is larger than 32 MiB",
        "addon_package", "getatlas.gg could not read the package",
        "busy", "getatlas.gg is busy with other addons; try again in a minute"
    );

    Marketplace {
        if (token.isBlank()) {
            throw new GradleException(Marketplace.UNSET);
        }

        if (!Panel.reachable(address)) {
            throw new GradleException(Marketplace.NOT_HTTPS);
        }
    }

    static Marketplace of(String address, String token) {
        try {
            return new Marketplace(new URI(address.strip().replaceAll("/+$", "")), token.strip());
        } catch (URISyntaxException exception) {
            throw new GradleException(Marketplace.NOT_HTTPS, exception);
        }
    }

    String send(MeasuredFile file, HttpClient client) {
        HttpResponse<String> response;

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(this.address + "/v1/market/versions"))
                .header("Authorization", "Bearer " + this.token)
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofFile(file.path()))
                .build();

            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (FileNotFoundException exception) {
            throw new GradleException("reading " + file.path(), exception);
        } catch (IOException exception) {
            throw new GradleException("reaching the marketplace at " + this.address, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new GradleException("reaching the marketplace at " + this.address, exception);
        }

        JsonObject body = Releases.parse(response.body());

        if (response.statusCode() != 200) {
            throw new GradleException(Marketplace.explain(body, response.statusCode()));
        }

        return body.get("addon_id").getAsString() + " " + body.get("pending").getAsString() + " waits for review on getatlas.gg";
    }

    static String explain(JsonObject body, int status) {
        String reason = body.has("reason") ? body.get("reason").getAsString() : "HTTP " + status;

        if (Marketplace.EXPLANATIONS.containsKey(reason)) {
            return Marketplace.EXPLANATIONS.get(reason);
        }

        return "getatlas.gg refused the version: " + (body.has("detail") ? body.get("detail").getAsString() : reason);
    }
}
