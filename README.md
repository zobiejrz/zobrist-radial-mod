

<div align="center">

# zobrist-radial

A client-only Fabric mod that gives several mods' menus one shared key and a radial menu.

[![Version](https://img.shields.io/badge/version-1.0.0-orange)](https://github.com/zobiejrz/zobrist-radial-mod/releases)
[![License](https://img.shields.io/badge/license-Unlicense-blue)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-green)](https://www.minecraft.net/)

[Download](https://github.com/zobiejrz/zobrist-radial-mod/releases) · [Issues](https://github.com/zobiejrz/zobrist-radial-mod/issues)

</div>

---

## About

A client-only Fabric mod for Minecraft Java 26.3. Mods that opt in turn off their own menu key while it's installed, and open from one shared key instead.

Needs [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3.

## Controls

The key is `J` (rebind under Controls → Zobrist Radial).

| Menus installed | What the key does |
|---|---|
| One | Opens it |
| Two or more | Hold for the wheel and let go over a menu to open it. Tap to reopen the last one |

## Opting in

No dependency is needed. In your mod's `fabric.mod.json`, name a `public static void` method with no arguments that opens your menu, and an item to show on the wheel:

```json
"entrypoints": {
  "zobrist-radial": ["com.example.MyModClient::openMenu"]
},
"suggests": {
  "zobrist-radial": "*"
},
"custom": {
  "zobrist-radial": { "icon": "minecraft:lectern" }
}
```

Don't register your own menu key when `FabricLoader.getInstance().isModLoaded("zobrist-radial")` is true. To name the key in a text, use `Component.keybind("key.zobrist-radial.open")`.

Each mod gets one slice, labelled with the mod's name.

## Building from source

Needs JDK 25.

```bash
./gradlew build               # jar in build/libs
./gradlew runClientGameTest   # works the key and the wheel in a real client
```

To run that test with real mods on the wheel, add their jars: `JAVA_TOOL_OPTIONS="-Dfabric.addMods=a.jar:b.jar" ./gradlew runClientGameTest`
