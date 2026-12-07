# Atlas Gradle plugin

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/gg.getatlas.publish)](https://plugins.gradle.org/plugin/gg.getatlas.publish)

[Atlas](https://getatlas.gg) is a control panel and autoscaler for Minecraft
networks. You run the panel on your own server, and it starts game servers and
proxies from templates.

This plugin sends the files your build makes, such as a Paper plugin jar, into
templates on your Atlas panel. It works with any Atlas panel of the same minor
version or the one after.

## Setup

```kotlin
plugins {
    id("gg.getatlas.publish") version "<version>"
}

atlas {
    tag = providers.environmentVariable("GITHUB_REF_NAME")
    publish("games/duels", "plugins/Duels.jar", tasks.jar)
}
```

Each `publish` line names a template on the panel, the path the file gets in
that template, and the task that builds it. Add one line per file.

The plugin reads the panel's address from `ATLAS_PANEL` and the token from
`ATLAS_TOKEN`, and without those from the `atlasPanel` and `atlasToken` Gradle
properties that `atlas addon init` saves in `~/.gradle/gradle.properties`.
You can also set `panel` and `token` in the `atlas` block.

## Tasks

`./gradlew atlasPublish` builds the files and releases them under `tag`. Each
template gets a draft with the files, which someone publishes from the panel.
Set `link` to the commit the release came from.

`./gradlew atlasDev` sends the build into your own draft while you work on it.
Add `dev { server = true }` to also start or restart the draft's dev server,
and `dev { id = version.toString() }` to pick what fills `{id}` in its name.
It needs a personal token from **Profile**, **Tokens** in the panel. In an
addon project it also installs a dev build of the addon, with a version such
as `1.0.1-dev.20261207101500`, and reloads its Lua part on every save.

## Documentation

The [releasing guide](https://getatlas.gg/docs/releasing) covers tokens, CI
setup and dev servers in full.

## Source

This repository mirrors the plugin from the Atlas repository on each release.

## Licence

MIT. See [LICENSE](LICENSE).
