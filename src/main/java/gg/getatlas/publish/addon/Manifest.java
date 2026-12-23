package gg.getatlas.publish.addon;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

record Manifest(String id, String name, String version, String atlas, List<String> capabilities, Optional<Game> game, Optional<Panel> panel, Map<String, String> depends, List<Permission> permissions, List<Page> pages, List<Job> jobs, Reach reach) {

    Manifest {
        capabilities = List.copyOf(capabilities);
        depends = Map.copyOf(depends);
        permissions = List.copyOf(permissions);
        pages = List.copyOf(pages);
        jobs = List.copyOf(jobs);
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
            Manifest.optional(toml, "place", page.place());
            Manifest.optional(toml, "icon", page.icon());
            toml.append("permission = ").append(Manifest.quoted(page.permission())).append('\n');
        }

        for (Page page : this.pages) {
            for (Ui ui : page.uses()) {
                toml.append("\n[[ui]]\n");
                toml.append("slot = ").append(Manifest.quoted(ui.slot())).append('\n');
                toml.append("page = ").append(Manifest.quoted(page.name())).append('\n');

                if (!ui.english().isEmpty() || !ui.dutch().isEmpty()) {
                    toml.append("label = ").append(Manifest.label(ui.english(), ui.dutch())).append('\n');
                }

                Manifest.optional(toml, "icon", ui.icon());
                Manifest.optional(toml, "action", ui.action());
            }
        }

        for (Job job : this.jobs) {
            job.append(toml);
        }

        this.reach.append(toml);

        return toml.toString();
    }

    static void optional(StringBuilder toml, String key, String value) {
        if (!value.isEmpty()) {
            toml.append(key).append(" = ").append(Manifest.quoted(value)).append('\n');
        }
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

    record Job(String name, String title, String image, String memory, Optional<Double> cpus, Optional<Integer> minutes) {

        void append(StringBuilder toml) {
            toml.append("\n[[jobs]]\n");
            toml.append("name = ").append(Manifest.quoted(this.name)).append('\n');
            Manifest.optional(toml, "title", this.title);
            toml.append("image = ").append(Manifest.quoted(this.image)).append('\n');
            Manifest.optional(toml, "memory", this.memory);
            this.cpus.ifPresent(cpus -> toml.append("cpus = ").append(cpus).append('\n'));
            this.minutes.ifPresent(minutes -> toml.append("minutes = ").append(minutes).append('\n'));
        }
    }

    record Page(String name, String english, String dutch, String place, String icon, String permission, List<Ui> uses) {

        Page {
            uses = List.copyOf(uses);
        }
    }

    record Ui(String slot, String english, String dutch, String icon, String action) {
    }

    record Uploads(String permission, int largest) {
    }

    record Panel(Optional<Integer> memory, List<String> hosts, List<String> permissions, List<String> extensions, Optional<Uploads> uploads) {

        Panel {
            hosts = List.copyOf(hosts);
            permissions = List.copyOf(permissions);
            extensions = List.copyOf(extensions);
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

            if (!this.extensions.isEmpty()) {
                toml.append("database_extensions = ").append(Manifest.array(this.extensions)).append('\n');
            }

            this.uploads.ifPresent(uploads -> {
                toml.append("\n[uploads]\n");
                toml.append("permission = ").append(Manifest.quoted(uploads.permission())).append('\n');
                toml.append("largest = ").append(uploads.largest()).append('\n');
            });
        }
    }

    record Reach(List<Offer> offers, List<Talk> talks, List<Database> databases, List<Port> ports) {

        Reach {
            offers = List.copyOf(offers);
            talks = List.copyOf(talks);
            databases = List.copyOf(databases);
            ports = List.copyOf(ports);
        }

        void append(StringBuilder toml) {
            for (Offer offer : this.offers) {
                toml.append("\n[[offers]]\n");
                toml.append("name = ").append(Manifest.quoted(offer.name())).append('\n');
                toml.append("title = ").append(Manifest.label(offer.english(), offer.dutch())).append('\n');
                Manifest.optional(toml, "icon", offer.icon());
            }

            for (Talk talk : this.talks) {
                toml.append("\n[[talks]]\n");
                toml.append("addon = ").append(Manifest.quoted(talk.addon())).append('\n');
                toml.append("name = ").append(Manifest.quoted(talk.name())).append('\n');
                toml.append("title = ").append(Manifest.label(talk.english(), talk.dutch())).append('\n');
                toml.append("calls = ").append(Manifest.array(talk.calls())).append('\n');
                toml.append("events = ").append(Manifest.array(talk.events())).append('\n');
            }

            for (Database database : this.databases) {
                toml.append("\n[[databases]]\n");
                toml.append("name = ").append(Manifest.quoted(database.name())).append('\n');
                toml.append("engine = ").append(Manifest.quoted(database.engine())).append('\n');
            }

            for (Port port : this.ports) {
                toml.append("\n[[ports]]\n");
                toml.append("name = ").append(Manifest.quoted(port.name())).append('\n');
                toml.append("protocol = ").append(Manifest.quoted(port.protocol())).append('\n');
                toml.append("platform = ").append(Manifest.quoted(port.platform())).append('\n');
            }
        }
    }

    record Offer(String name, String english, String dutch, String icon) {
    }

    record Talk(String addon, String name, String english, String dutch, List<String> calls, List<String> events) {

        Talk {
            calls = List.copyOf(calls);
            events = List.copyOf(events);
        }
    }

    record Database(String name, String engine) {
    }

    record Port(String name, String protocol, String platform) {
    }
}
