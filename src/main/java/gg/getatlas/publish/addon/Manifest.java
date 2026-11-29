package gg.getatlas.publish.addon;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

record Manifest(String id, String name, String version, String atlas, List<String> capabilities, String main, List<String> platforms, List<String> libraries,
        Map<String, String> depends) {

    Manifest {
        capabilities = List.copyOf(capabilities);
        platforms = List.copyOf(platforms);
        libraries = List.copyOf(libraries);
        depends = Map.copyOf(depends);
    }

    String toml() {
        StringBuilder toml = new StringBuilder();

        toml.append("id = ").append(Manifest.quoted(this.id)).append('\n');
        toml.append("name = ").append(Manifest.quoted(this.name)).append('\n');
        toml.append("version = ").append(Manifest.quoted(this.version)).append('\n');
        toml.append("atlas = ").append(Manifest.quoted(this.atlas)).append('\n');
        toml.append("capabilities = ").append(Manifest.array(this.capabilities)).append("\n\n");
        toml.append("[game]\n");
        toml.append("main = ").append(Manifest.quoted(this.main)).append('\n');
        toml.append("platforms = ").append(Manifest.array(this.platforms)).append('\n');

        for (String library : this.libraries) {
            String[] parts = library.split(" ", 2);

            toml.append("\n[[game.libraries]]\n");
            toml.append("coordinates = ").append(Manifest.quoted(parts[0])).append('\n');
            toml.append("sha256 = ").append(Manifest.quoted(parts[1])).append('\n');
        }

        this.depends.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(dependency -> {
            toml.append("\n[[depends]]\n");
            toml.append("id = ").append(Manifest.quoted(dependency.getKey())).append('\n');
            toml.append("version = ").append(Manifest.quoted(dependency.getValue())).append('\n');
        });

        return toml.toString();
    }

    private static String array(List<String> values) {
        return values.stream().map(Manifest::quoted).collect(Collectors.joining(", ", "[", "]"));
    }

    private static String quoted(String value) {
        StringBuilder quoted = new StringBuilder("\"");

        value.codePoints().forEach(point -> {
            switch (point) {
                case '"' -> quoted.append("\\\"");
                case '\\' -> quoted.append("\\\\");
                case '\n' -> quoted.append("\\n");
                case '\t' -> quoted.append("\\t");
                default -> {
                    if (point < 0x20 || point == 0x7f) {
                        quoted.append(String.format("\\u%04X", point));
                    } else {
                        quoted.appendCodePoint(point);
                    }
                }
            }
        });

        return quoted.append('"').toString();
    }
}
