package gg.getatlas.publish.addon;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.gradle.api.GradleException;

final class JobImages {

    private static final Pattern CHALLENGE = Pattern.compile("(\\w+)=\"([^\"]*)\"");
    private static final String ACCEPT = String.join(",",
            "application/vnd.oci.image.index.v1+json",
            "application/vnd.oci.image.manifest.v1+json",
            "application/vnd.docker.distribution.manifest.list.v2+json",
            "application/vnd.docker.distribution.manifest.v2+json");

    private JobImages() {
    }

    static String pinned(String repository, Path folder) {
        if (!Files.isRegularFile(folder.resolve("Dockerfile"))) {
            throw new GradleException("The job folder " + folder + " has no Dockerfile.");
        }

        String tag = JobImages.hash(folder);
        int slash = repository.indexOf('/');
        URI manifest = URI.create("https://" + repository.substring(0, slash) + "/v2/" + repository.substring(slash + 1) + "/manifests/" + tag);

        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<Void> anonymous = JobImages.head(client, manifest, "");
            HttpResponse<Void> answered = anonymous.statusCode() == 401
                    ? JobImages.head(client, manifest, JobImages.token(client, anonymous.headers().firstValue("www-authenticate").orElse("")))
                    : anonymous;

            return answered.headers().firstValue("docker-content-digest")
                    .filter(digest -> answered.statusCode() == 200)
                    .map(digest -> repository + "@" + digest)
                    .orElseThrow(() -> new GradleException(repository + ":" + tag + " is not in the registry yet. CI pushes it once the job folder reaches master; until then pass -PatlasJobImage.<job>=<image>@sha256:<digest>."));
        } catch (IOException exception) {
            throw new UncheckedIOException("reading the digest of " + repository + ":" + tag, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new GradleException("reading the digest of " + repository + ":" + tag, exception);
        }
    }

    static String hash(Path folder) {
        try (Stream<Path> walked = Files.walk(folder)) {
            MessageDigest listing = MessageDigest.getInstance("SHA-256");

            for (Path file : walked.filter(Files::isRegularFile).sorted((a, b) -> JobImages.relative(folder, a).compareTo(JobImages.relative(folder, b))).toList()) {
                String sum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
                listing.update((JobImages.relative(folder, file) + "\n" + sum + "\n").getBytes(StandardCharsets.UTF_8));
            }

            return HexFormat.of().formatHex(listing.digest()).substring(0, 20);
        } catch (IOException exception) {
            throw new UncheckedIOException("hashing the job folder " + folder, exception);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String relative(Path folder, Path file) {
        return folder.relativize(file).toString().replace('\\', '/');
    }

    private static HttpResponse<Void> head(HttpClient client, URI manifest, String token) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(manifest).method("HEAD", HttpRequest.BodyPublishers.noBody()).header("Accept", JobImages.ACCEPT);

        if (!token.isEmpty()) {
            request.header("Authorization", "Bearer " + token);
        }

        return client.send(request.build(), HttpResponse.BodyHandlers.discarding());
    }

    private static String token(HttpClient client, String challenge) throws IOException, InterruptedException {
        Map<String, String> parts = JobImages.CHALLENGE.matcher(challenge).results()
                .collect(Collectors.toMap(match -> match.group(1), match -> match.group(2), (first, second) -> first));
        String query = Stream.of("service", "scope").filter(parts::containsKey)
                .map(key -> key + "=" + URLEncoder.encode(parts.get(key), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        HttpResponse<String> answered = client.send(HttpRequest.newBuilder(URI.create(parts.getOrDefault("realm", "") + "?" + query)).build(), HttpResponse.BodyHandlers.ofString());

        return JsonParser.parseString(answered.body()).getAsJsonObject().get("token").getAsString();
    }
}
