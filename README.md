<div align="center">

# 🦊 Kinetic Ears & Tails

**Independent Minecraft mod — customizable 3D ears and tails, fur, physics, gameplay interactions and multiplayer sync**

[![Language: English](https://img.shields.io/badge/Language-English-2ea44f?style=for-the-badge)](README.md)
[![Язык: Русский](https://img.shields.io/badge/Язык-Русский-0969da?style=for-the-badge)](README.ru.md)

[![CurseForge](https://img.shields.io/badge/CurseForge-Kinetic%20Ears%20%26%20Tails-f16436?style=flat-square&logo=curseforge)](https://www.curseforge.com/minecraft/mc-mods/kinetic-ears-tails)
[![GitHub Release](https://img.shields.io/github/v/release/antonovichkorp1985-maker/Kinetic-Ears-Tails?style=flat-square&color=blue)](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.20.1%20%7C%201.19.2-orange?style=flat-square)](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest)
[![Discord](https://img.shields.io/badge/Discord-Join%20Community-5865F2?style=flat-square&logo=discord&logoColor=white)](https://discord.gg/8aaGuc8gt8)
[![X](https://img.shields.io/badge/X-@leonid__vol32981-000000?style=flat-square&logo=x&logoColor=white)](https://x.com/leonid_vol32981)
[![YouTube](https://img.shields.io/badge/YouTube-ChemistryCat-FF0000?style=flat-square&logo=youtube&logoColor=white)](https://www.youtube.com/@chemistrycat08414)

*Author: **ChemistryCat** · Latest GitHub release: **[v2.4.2](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/tag/v2.4.2)***

</div>

---

## Supported Minecraft Versions

| Minecraft | Mod Loader | Branch | Java |
|---|---|---|---|
| **1.21.1** | NeoForge 21.1.x | `1.21.1-neoforge` | 21 |
| **1.20.1** | Forge 47.x | `1.20.1-forge` | 17 |
| **1.19.2** | Forge 43.4.0+ | `main` | 17 |

---

## Features

- **3D Ears:** Tufted, Cat, Fox, Rabbit, and Bear — with independent physical ear folding against low ceilings and walls. Redesigned ears have soft fur, including inner down and short edge tufts. Ears can also fold on damage and react experimentally to certain nearby sounds; not all sounds are detected.
- **Physics-Driven Tail (Verlet + PBD):** 1–9 fan-arranged tails, including ★ Super-Volumetric Plush and ✨ Nine-Tailed Kitsune modes.
  - **2 Physics Modes** (toggleable in the Tail tab): **Classic** (free Verlet/PBD chain resting on the ground) and **Realistic** (biomechanical spine continuation with vertebral angular limits, distributed tissue mass, and bounded muscle torques).
  - Real gravity and block collisions (visible with `F3+B` hitboxes).
- **Procedural 3D Fur:** Curved visual hairs cover the tail and its tip. Super-volumetric tails use multiple sets of hairs over a shared surface. The Fox preset selects a volumetric tail with a light-coloured tip.
- **Local Fur Settings:** Turn fur on or off and adjust density in **3D Fur settings**. Distance-based detail and lower density can reduce rendering cost; actual performance varies. Late rendering and depth-write switches are available for experimenting with compatibility.
- **Live 3D Customization GUI (`V` key):** interactive 3D preview (`LMB` rotate, `RMB` tilt/zoom, `MMB` pan) with sliders for scale, tilt, span, and presets.
- **Custom 64×64 Textures *(Experimental / WIP)*:** The unfinished texture-painting tab is hidden; saved texture data is retained. On Forge 1.19.2/1.20.1, saved custom textures are not yet applied to tail rendering. On NeoForge 1.21.1, using a custom texture may show the older ears and hide the new tail fur.
- **Multiplayer Sync:** player settings automatically synchronize across all players and persist through death.
- **Gameplay interaction:** supported player/mob attacks, projectiles and fire/lava contact with physical tail areas can damage the player. Ears also register player/mob melee and projectile hits. Regular non-piercing arrows can stick visually to the tail. Both client and server must use 2.4.2.

> **Rendering and performance:** Clouds, water, transparent objects and shader packs may still cause artifacts. Try the late-rendering and depth-write settings if needed; neither is a universal fix. High fur density can be demanding. FirstPerson body-mod rendering of the new tail fur is experimental on 1.21.1; no dedicated Forge integration is included.
>
> Version 2.4.2 is built from the current source. Ear hitboxes and server tail positions are approximate; see the [2.4.2 changelog](CHANGELOG.md) for gameplay details and limitations.

---

## Installation

1. Download the `.jar` matching your Minecraft version **and loader** from [GitHub Releases](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest) or the [CurseForge Files tab](https://www.curseforge.com/minecraft/mc-mods/kinetic-ears-tails/files). Check the file version; CurseForge availability depends on publication.
2. Place the `.jar` into your `mods/` folder.
3. Launch Minecraft and press **V** in-game to open the 3D customization screen.

---

## Building from Source

```bash
# Windows
.\gradlew.bat build

# Linux / macOS
./gradlew build
```

---

## License

**All Rights Reserved** for current development and releases after 2.4.0, including 2.4.2 — see [LICENSE](LICENSE). Previously published versions, including 2.4.0, retain their [MIT terms](LICENSE-MIT-previous-versions.txt).
