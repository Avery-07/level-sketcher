# LevelSketcher

A small tool for sketching out 2D game levels. You draw with freehand strokes, shapes, text and symbols, and shuffle everything around on movable sheets. It's honestly a bit hard to describe, so the best way to get it is to just open it and mess around for a few minutes.

I made it to rough out level layouts quickly before building them for real in a proper engine or 3D editor. It's a hobby project, so expect a few rough edges here and there.

## Getting it

Grab the latest build from the [Releases](https://github.com/Avery-07/level-sketcher/releases) page. You don't need Java installed, just pick the bundle for your OS, unzip it and run:

- Windows: `LevelSketcher-windows.zip` → `LevelSketcher/LevelSketcher.exe`
- macOS: `LevelSketcher-macos.zip` → open `LevelSketcher.app`
- Linux: `LevelSketcher-linux.zip` → `LevelSketcher/bin/LevelSketcher`

The builds aren't signed, so your OS will probably whine about an unknown developer the first time you open it. On Windows that's SmartScreen (click *More info → Run anyway*); on macOS, right-click the app and pick *Open*.

Already have Java 21? There's a plain jar on the Releases page too:

```bash
java -jar LevelSketcher-<os>.jar
```

## Running from source

You'll need JDK 21+ and Maven.

```bash
mvn javafx:run      # just run it
mvn clean package   # build target/LevelSketcher.jar
```

## License

MIT, so do pretty much whatever you like with it. See [LICENSE](LICENSE).

## Cutting a release (note to self)

Push a version tag and the CI builds the three OS bundles and publishes a Release on its own:

```bash
git tag v1.1.0
git push origin v1.1.0
```
