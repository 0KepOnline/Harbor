# Harbor

This is an one-off CraftBukkit 1.5.2 show & tell plugin made to easily demonstrate old worlds and switch between them, while having a basic world protection that keeps worlds immutable when revisited.

<div align="center">
    <img alt="An example picture of my own old 1.5.2 world, made in the late 2014." src="README-Picture.jpg" width="400" />
</div>

## Building

The project normally uses Java 21 & Gradle 8.14, while the plugin is being built for Java 8 (1.8), as both they and Minecraft 1.5.2 work well with this exact version.

Put the original `craftbukkit-1.5.2-R1.0.jar` (CRC32: `47D810D5`) into the `libs/` directory, then run `:jar`.

## Installing

Each time players visit a world, it gets temporarily copied and removed on server stop/unload (that's how immutable world join is implemented). As a result of this, Harbor shouldn't be used for any world larger than a few dozen megabytes, nor run on anything slower than a normal consumer-grade HDD.

Copy the server .jar file into a separate (perfect if empty) directory and start the server with:

```
java -Xms128M -Xmx512M -jar "craftbukkit-1.5.2-R1.0.jar" nogui
```

(configure the memory limit to your needs, it may be less or more: if it crashes and that's concerning, allocate more; if it doesn't crash and that's concerning, allocate less).

After the first run, stop the server from the CLI (`>stop`), no need in joining it by a client. Locate the `plugins/Harbor/` directory and add the worlds you want to visit together inside the `worlds` directory there. You also must create a worlds list (normally named `worlds.json`) inside the plugin directory, and add your worlds there with id:damage pairs for the corresponding selector items:

```json
{
    "testworld1": 45,
    "testworld2": [100, 14],
    "testworld3": 137,
    "testworld4": 265
}
```

Keep in mind that worlds not declared in this list will not be present in the world selector menu. Maximum count of worlds is 54 (one per double chest GUI slot) as this plugin doesn't have pagination functionality.

Separate strings & worlds list file name may be configured by modifying `plugins/Harbor/config.yml`.

After Harbor is properly configured, you may also like to tune the server itself. First, turn off broken CraftBukkit auto-updates by setting `auto-updater.enabled` to `false` and `auto-updater.suggest-channels` to `false` in `bukkit.yml`. Then you can also edit the `server.properties`; set `snooper-enabled` to `false` to prevent the server from trying to send telemetry data to Mojang, also keep an eye on `server-ip`, `white-list`, `pvp`, `enable-command-block`, `max-players`, and `motd`, as those are the ones many would actually like to tweak for own needs.

# Notice

This plugin only works on CraftBukkit 1.5.2 and will never be ported to other versions with the current set of functionality (at least, by me).

Works best with [Agenta](https://github.com/Hanro50/Agenta) installed both client- & server-side.
