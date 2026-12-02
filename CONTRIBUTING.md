# Contributing

Thanks for taking a look at OnePortal. Bug reports, ideas and pull requests are welcome.

## Reporting bugs

Use the bug report template and include:

- Minecraft, Fabric Loader, Fabric API and OnePortal versions
- singleplayer or multiplayer, and whether the mod is installed on both sides
- the exact command you ran and the chat output
- `logs/latest.log` or a crash report (remove private information first)

## Development

Requirements:

- Git
- JDK 25 to run Gradle (Fabric Loom 1.19 requires it)
- JDK 21 optionally, only if your IDE/run configuration needs a Java 21 runtime
- Internet access for the first Gradle run

```bash
./gradlew build      # build build/libs/oneportal-<version>.jar
./gradlew runClient  # dev client
./gradlew runServer  # dev server; put eula=true in run/eula.txt first
```

If you need a specific JDK 21 installation, add it to `gradle.properties`:

```properties
org.gradle.java.installations.paths=/path/to/jdk-21
```

## Ground rules for this project

- Keep `where` usable as a **pure client** feature.
- Never add non-vanilla chunk loading to the check path. It may read saved POI data, but it must not
  call `ensureLoadedAndValid`, force-load chunks or create portal tickets.
- Prefer Fabric API events over Mixins. A Mixin needs a clear reason and a test in a production jar.
- Keep user-facing output short; the mod reports one recommendation, not a tutorial.
- Java code style: tabs, `final` locals where useful, no wildcard imports, Chinese user-facing text
  is acceptable (the mod's UI is currently Chinese).

## Pull requests

- Keep the change focused.
- Run `./gradlew build` before opening the PR.
- Test in a dev client and, if you touched `server/`, on a dedicated server.
- Update `CHANGELOG.md` for user-visible changes.
- Do not commit `build/`, `run/`, `.gradle/`, IDE files or local paths.

## License

By contributing you agree that your contribution is released under **GPL-3.0-only**; see `LICENSE`.
