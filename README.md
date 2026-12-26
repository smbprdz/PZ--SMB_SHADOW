<p align="center">
  <img src=".github/logo.png" width="180" alt="SIMBAproduz">
</p>

<h1 align="center">SMB SHADOW</h1>

<p align="center">
  Sun, moon and light shadows in the isometric view of Project Zomboid Build 42.
</p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/badge/version-0.4.5-ff1b8d">
  <img alt="Game" src="https://img.shields.io/badge/Project%20Zomboid-42.22.2%20%7C%2042.23-3a3a3a">
  <img alt="Requires" src="https://img.shields.io/badge/requires-ZombieBuddy%202.3.4%2B-6a5acd">
  <img alt="License" src="https://img.shields.io/badge/license-GPL--3.0-2fb4ff">
  <a href="https://steamcommunity.com/sharedfiles/filedetails/?id=3850957615"><img alt="Steam Workshop" src="https://img.shields.io/badge/Steam%20Workshop-3850957615-1b2838"></a>
</p>

---

## What it does

Houses, roofs, street lamps, fences, cars, players and zombies cast shadows that follow the sun through the day.
Tree canopies sway and their shadows move with them. Sunlight comes through windows and doors and moves across the
floor. At night the moon, street lamps, campfires, headlights and flashlights cast shadows too.

It also adds a **Photography** panel (exposure, contrast, temperature, wheels, curves, HSL, vignette, grain, `.cube`
LUTs and saved profiles) and two optional camera effects: **Smooth follow** and **Camera breathing**. Both start off.

Everything happens on your own PC. The server does not draw anything for you.

## Install

1. Install **[ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853)** and follow its
   [installation guide](https://github.com/zed-0xff/ZombieBuddy/blob/main/doc/Installation.md). ZombieBuddy is the
   open Java mod loader this mod runs on.
2. Subscribe to **[SMB SHADOW](https://steamcommunity.com/sharedfiles/filedetails/?id=3850957615)** and enable it.
3. Start the game. Before it loads `SMB_SHADOW.jar` for the first time, and again after every update, ZombieBuddy
   opens a window with the file's SHA-256. It should match the hash in [Verify it yourself](#verify-it-yourself).
   Click **Yes** to allow it. If you enabled the mod while the game was open, restart the game.

**Dedicated servers:** add `ZombieBuddy` and `SMB_SHADOW` to the mod list. The shadows are drawn by each player's
game; the server never draws them.

Settings are in **Options > Mods > SMB SHADOW**.

## How the Java part works

> **Java mods are not sandboxed.** A Java mod runs with the same access as the game itself. Read
> [A Note on Java Mods and Modding](https://projectzomboid.com/blog/news/2026/10/a-note-on-java-mods-and-modding/)
> from The Indie Stone before you install any Java mod, this one included. The full source is in this repository and
> you can rebuild the jar yourself.

SMB SHADOW uses only what ZombieBuddy offers to every Java mod:

- **`Main`** (`com.simbaproduz.shadow.Main`): ZombieBuddy calls it once when the game starts. It checks that the game
  methods and fields the mod needs exist. It does nothing on a server.
- **`@Patch`**: 13 small classes named `SMBShadowPatch*`. ZombieBuddy adds them at the start or end of these game
  methods:

  | Game class | Methods |
  |---|---|
  | `zombie.iso.fboRenderChunk.FBORenderCell` | `renderMovingObjects`, `renderPlayer`, `renderPlayers`, `renderWater` |
  | `zombie.iso.fboRenderChunk.FBORenderShadows` | `addShadow`, `endRender` |
  | `zombie.characters.IsoGameCharacter`, `zombie.characters.animals.IsoAnimal`, `zombie.vehicles.BaseVehicle` | `renderShadow` |
  | `zombie.iso.LightingJNI$JNILighting` | `updateFBORenderChunk` |
  | `zombie.iso.IsoChunk` | `invalidateRenderChunkLevel`, `invalidateRenderChunkLevels` |
  | `zombie.iso.PlayerCamera` | `center` |

- **`@LuaMethod`**: functions named `smbShadow...` that the mod's Lua files call for settings, the photography panel
  and status. If the game already built its Lua when the jar arrives (the mod is on only in your save, or you join a
  server without having it on in your own list), the mod hands those functions over right then (`LuaNaHora`).

What it touches outside the game's memory:

- **No network code.** It never connects to anything.
- **Reads** its shaders from its own jar, and the `.cube` LUT files you put in `Zomboid/Lua/SMB_SHADOW_Foto/tabelas`.
  It creates that empty folder if it is missing.
- **Writes** nothing else by itself. Photography profiles are saved by the mod's Lua through the game's own file
  functions. There is one debug recorder for the helicopter shadow that writes a CSV to the game's cache folder; the
  mod never turns it on.
- **Reads a few private fields** of the game (lights, characters, chunks) by Java reflection, read only.

The mod checks itself. After 600 frames with shadows on, it confirms that every patch actually ran. If one did not
(for example, another mod replaced the same game method), SMB SHADOW turns itself off and shows a message on screen
instead of failing silently.

## Known limits

- The shadows are prepared on the loading screen. The first load after an update takes longer, about 30 seconds in my
  tests, and the screen can look frozen for a while. Let it finish.
- In front of some houses you can still see a loose strip of shadow.
- Loose items on the ground cast no shadows. Shadows fade very close to a light.
- In split screen, shadows from lamps and other lights appear only for the first player.
- Fast-forwarding time can make the sun's shadows move in small jumps.
- Large hordes and many lights cost more frames. **Balanced**, fewer shadow-casting lights or shadows only for the
  nearest 40 or 80 characters help.
- Tested on Project Zomboid **42.22.2** and **42.23** with ZombieBuddy **2.3.4**.

## Verify it yourself

The jar in `Contents/` can be rebuilt from `source/` and comes out **byte-for-byte identical**:

| File | SHA-256 | Built by |
|---|---|---|
| `Contents/mods/SMB_SHADOW/42/media/java/SMB_SHADOW.jar` | `7C82CEC92397FB09952F75BDCBF7854804C4F386D8B234839403647378B18FC6` | `source/Tools/Build-SMBShadow.ps1` |

**What you need**

- Windows with PowerShell 7
- [Microsoft Build of OpenJDK](https://learn.microsoft.com/java/openjdk/download) 25.0.4
- `projectzomboid.jar` from Project Zomboid **42.22.2** (in the game folder; the jar is compiled against it and also runs on 42.23), SHA-256
  `3C4A7C5F149D784758C6FB5F8FA85F3A21D572E38BC081400E89035F8120D287`
- `ZombieBuddy.jar` **2.3.4** (`mods/ZombieBuddy/libs/ZombieBuddy.jar` in the ZombieBuddy Workshop item), SHA-256
  `EB79B9876332010733A8E0D7CE4FE0377846059A9E28859029E2A0FB449F6CF2`

The script refuses other versions of those two files, compiles the source, copies the shaders into the jar, builds
the jar twice to make sure it is reproducible, scans the classes for anything outside ZombieBuddy's own system
(Instrumentation, class transformers, ASM) and compares the result with the jar in `Contents/`.

**Command** (from the repository root)

```powershell
.\source\Tools\Build-SMBShadow.ps1 -GameJar '<game folder>\projectzomboid.jar' `
  -ZombieBuddyJar '<ZombieBuddy Workshop folder>\mods\ZombieBuddy\libs\ZombieBuddy.jar' `
  -JdkRoot '<jdk-25.0.4>'
```

It ends with `SAME_AS_CONTENTS` when the jar you built is identical to the one players download.

## What's in each folder

```
Contents/                           exactly what the Steam Workshop delivers (same bytes)
  mods/SMB_SHADOW/42/mod.info         requires ZombieBuddy, points to the jar and its package
  mods/SMB_SHADOW/42/media/java/      SMB_SHADOW.jar
  mods/SMB_SHADOW/42/media/lua/       options, photography panel, profiles and the on-screen warnings
  mods/SMB_SHADOW/42/media/shaders/   the GLSL shaders (also packed inside the jar)
source/
  Development/java/src/               the Java source of the jar
  Tools/Build-SMBShadow.ps1           the build script above
```

## License

[GPL-3.0](LICENSE).

---

<p align="center">
  Made by <a href="https://simbaproduz.com">SIMBAproduz</a>
</p>
