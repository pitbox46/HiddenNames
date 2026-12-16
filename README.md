# HiddenNames
Allows you to hide player nameplates

## Minecraft 26.4

Build the Fabric project with Java 25 from the `fabric` directory:

```sh
./gradlew build
./gradlew runClientGameTest
```

The mod requires Fabric Loader 0.20.1 or newer, Fabric API for 26.4, and Forge Config API Port 26.4.0 or newer. Mod Menu is optional and provides access to the configuration screen. The NeoForge sources remain in the repository but are not part of the Fabric build.

Forge Config API Port now calls server configuration "synced" configuration. The settings and `hiddennames-server.toml` filename are unchanged. When upgrading an existing world, move its `serverconfig/hiddennames-server.toml` to `syncedconfig/hiddennames-server.toml`. A global `config/hiddennames-server.toml` supplies the defaults. Player aliases and animations still use the world's `data.json`.
