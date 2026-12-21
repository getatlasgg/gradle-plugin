package gg.getatlas.publish.addon;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

record Manifest(String id, String name, String version, String atlas, List<String> capabilities, Optional<Game> game, Optional<Panel> panel, Map<String, String> depends, List<Permission> permissions, List<Page> pages) {

    Manifest {
        capabilities = List.copyOf(capabilities);
        depends = Map.copyOf(depends);
        permissions = List.copyOf(permissions);
        pages = List.copyOf(pages);
    }

    String toml() {
        StringBuilder toml = new StringBuilder();

        toml.append("id = ").append(Manifest.quoted(this.id)).append('\n');
        toml.append("name = ").append(Manifest.quoted(this.name)).append('\n');
        toml.append("version = ").append(Manifest.quoted(this.version)).append('\n');
        toml.append("atlas = ").append(Manifest.quoted(this.atlas)).append('\n');
        toml.append("capabilities = ").append(Manifest.array(this.capabilities)).append('\n');
        this.game.ifPresent(game -> game.append(toml));
        this.panel.ifPresent(panel -> panel.append(toml));

        this.depends.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(dependency -> {
            toml.append("\n[[depends]]\n");
            toml.append("id = ").append(Manifest.quoted(dependency.getKey())).append('\n');
            toml.append("version = ").append(Manifest.quoted(dependency.getValue())).append('\n');
        });

        for (Permission permission : this.permissions) {
            toml.append("\n[[permissions]]\n");
            toml.append("key = ").append(Manifest.quoted(permission.key())).append('\n');
            toml.append("label = ").append(Manifest.label(permission.english(), permission.dutch())).append('\n');
        }

        for (Page page : this.pages) {
            toml.append("\n[[pages]]\n");
            toml.append("name = ").append(Manifest.quoted(page.name())).append('\n');
            toml.append("title = ").append(Manifest.label(page.english(), page.dutch())).append('\n');
            toml.append("place = ").append(Manifest.quoted(page.place())).append('\n');
            toml.append("icon = ").append(Manifest.quoted(page.icon())).append('\n');
            toml.append("permission = ").append(Manifest.quoted(page.permission())).append('\n');
        }

        return toml.toString();
    }

    static String label(String english, String dutch) {
        return "{ english = " + Manifest.quoted(english) + ", dutch = " + Manifest.quoted(dutch) + " }";
    }

    static String array(List<String> values) {
        return values.stream().map(Manifest::quoted).collect(Collectors.joining(", ", "[", "]"));
    }

    static String quoted(String value) {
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

    record Game(String main, List<String> platforms, List<String> libraries) {

        Game {
            platforms = List.copyOf(platforms);
            libraries = List.copyOf(libraries);
        }

        void append(StringBuilder toml) {
            toml.append("\n[game]\n");
            toml.append("main = ").append(Manifest.quoted(this.main)).append('\n');
            toml.append("platforms = ").append(Manifest.array(this.platforms)).append('\n');

            for (String library : this.libraries) {
                String[] parts = library.split(" ", 2);

                toml.append("\n[[game.libraries]]\n");
                toml.append("coordinates = ").append(Manifest.quoted(parts[0])).append('\n');
                toml.append("sha256 = ").append(Manifest.quoted(parts[1])).append('\n');
            }
        }
    }

    record Permission(String key, String english, String dutch) {
    }

    record Page(String name, String english, String dutch, String place, String icon, String permission) {
    }

    record Panel(Optional<Integer> memory, List<String> hosts, List<String> permissions) {

        Panel {
            hosts = List.copyOf(hosts);
            permissions = List.copyOf(permissions);
        }

        void append(StringBuilder toml) {
            toml.append("\n[panel]\n");
            this.memory.ifPresent(memory -> toml.append("memory = ").append(memory).append('\n'));

            if (!this.hosts.isEmpty()) {
                toml.append("hosts = ").append(Manifest.array(this.hosts)).append('\n');
            }

            if (!this.permissions.isEmpty()) {
                toml.append("permissions = ").append(Manifest.array(this.permissions)).append('\n');
            }
        }
    }
}
