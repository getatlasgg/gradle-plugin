package gg.getatlas.publish.addon;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import org.gradle.api.GradleException;
import org.gradle.api.artifacts.component.ModuleComponentIdentifier;
import org.gradle.api.artifacts.result.ResolvedArtifactResult;

/**
 * Lists the {@code addonLibrary} jars the way {@code addon.toml} names them, so the panel fetches each one from
 * Maven Central and checks it.
 */
public final class Libraries {

    private Libraries() {
    }

    /**
     * Names each resolved library by its coordinates and sha256.
     *
     * @param resolved the resolved {@code addonLibrary} artifacts
     * @return each library as coordinates, a space and a sha256, sorted
     */
    public static List<String> listed(Collection<ResolvedArtifactResult> resolved) {
        return resolved.stream().map(Libraries::listed).distinct().sorted().toList();
    }

    private static String listed(ResolvedArtifactResult artifact) {
        if (!(artifact.getId().getComponentIdentifier() instanceof ModuleComponentIdentifier module)) {
            throw new GradleException("addonLibrary holds Maven Central libraries only, not " + artifact.getId().getDisplayName());
        }

        return module.getGroup() + ":" + module.getModule() + ":" + module.getVersion() + " " + Libraries.sha256(artifact);
    }

    private static String sha256(ResolvedArtifactResult artifact) {
        try (DigestInputStream content = new DigestInputStream(Files.newInputStream(artifact.getFile().toPath()), MessageDigest.getInstance("SHA-256"))) {
            content.transferTo(OutputStream.nullOutputStream());

            return HexFormat.of().formatHex(content.getMessageDigest().digest());
        } catch (IOException | NoSuchAlgorithmException exception) {
            throw new GradleException("reading " + artifact.getFile(), exception);
        }
    }
}
