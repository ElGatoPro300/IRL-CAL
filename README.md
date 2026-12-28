# IRL CAL

**IRL CAL** is a lighting engine and light editor for Minecraft (Fabric), made for animation. It has the IRL lights of **[BBS CML 3.0](https://github.com/ElGatoPro300/BBS-CML-3.0)** (formerly the IRLights addon): point lights, spotlights and area lights with shadows and volumetric light. It also works without BBS CML, with its own editor.

Its lights are only seen with [Iris](https://modrinth.com/mod/iris) and a shader pack that supports them: the vanilla one that is included, or another one patched with IRL CAL.

## Required mods

The client needs [Fabric API](https://modrinth.com/mod/fabric-api), [Sodium](https://modrinth.com/mod/sodium) and [Iris](https://modrinth.com/mod/iris): without Sodium or Iris the game does not open and says which one is missing. Any version of them made for your Minecraft version is accepted. A dedicated server only needs Fabric API.

## Compatibility

All the versions are built from the **`master`** branch.

| Minecraft Version | BBS CML | Java |
|-------------------|---------|------|
| 1.20.1 | 3.1 or later | 17 |
| 1.20.4 | 3.1 or later | 17 |
| **1.21.1** (base version) | 3.1 or later | 21 |
| 1.21.4 | 3.1 or later | 21 |
| 1.21.11 | 3.1 or later | 21 |
| 26.1.2 | 3.1 or later | 25 |
| 26.2 | 3.1 or later | 25 |
| 26.3 | 3.1 or later | 25 |
| 26.4.1 | 3.1 or later | 25 |

BBS CML is optional, but IRL CAL does not start with a version of it older than 3.1. On 26.4.1 the lights need OpenGL: with Vulkan they stay off.

## Building

The Java that builds the project is set in `gradle/gradle-daemon-jvm.properties`: **Java 25**. Gradle finds it on your PC or downloads it, so it is the same for everyone. The mod itself is compiled for the Java of each Minecraft version (see the table above). To start Gradle you only need any Java 17 or later.

```bash
./gradlew build
```

Without options it builds Minecraft 1.21.1. Add `-Pmc=<version>` for another one, or use `./gradlew buildAll` for all of them.

## License

See `LICENSE.md` for information about the license.

## Acknowledgements

- **[VFX LIGHTS](https://github.com/xavineditor/VFXLIGHTS)** (MIT License, © 2026 Xavin) — its rectangular area lights with a volumetric beam and barn doors informed the design of IRL CAL's area light. No source code was copied; IRL CAL renders area lights as a spot seen from a virtual apex behind the rectangle, reusing its own shadow and volumetric pipeline.
