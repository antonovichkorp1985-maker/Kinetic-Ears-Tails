<div align="center">

# 🦊 Kinetic Ears & Tails

**Independent cosmetic mod for Minecraft — customizable 3D fox/cat ears, spine/muscle physics-driven tails, live 3D editor & multiplayer sync**

[![Language: English](https://img.shields.io/badge/Language-English-2ea44f?style=for-the-badge)](README.md)
[![Язык: Русский](https://img.shields.io/badge/Язык-Русский-0969da?style=for-the-badge)](README.ru.md)

[![CurseForge](https://img.shields.io/badge/CurseForge-Kinetic%20Ears%20%26%20Tails-f16436?style=flat-square&logo=curseforge)](https://www.curseforge.com/minecraft/mc-mods/kinetic-ears-tails)
[![GitHub Release](https://img.shields.io/github/v/release/antonovichkorp1985-maker/Kinetic-Ears-Tails?style=flat-square&color=blue)](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.20.1%20%7C%201.19.2-orange?style=flat-square)](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest)
[![Discord](https://img.shields.io/badge/Discord-Join%20Community-5865F2?style=flat-square&logo=discord&logoColor=white)](https://discord.gg/8aaGuc8gt8)
[![X](https://img.shields.io/badge/X-@leonid__vol32981-000000?style=flat-square&logo=x&logoColor=white)](https://x.com/leonid_vol32981)
[![YouTube](https://img.shields.io/badge/YouTube-ChemistryCat-FF0000?style=flat-square&logo=youtube&logoColor=white)](https://www.youtube.com/@chemistrycat08414)

*Author: **ChemistryCat** · Latest Release: **v2.2.1** (`v2.3` layered fur & sound-reactive ears in development)*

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

- **3D Ears (5 shapes):** Tufted, Cat, Fox, Rabbit, and Bear — with independent physical ear folding against low ceilings and walls.
- **Physics-Driven Tail (Verlet + PBD):** 1–9 fan-arranged tails, including ★ Super-Volumetric Plush and ✨ Nine-Tailed Kitsune modes.
  - **2 Physics Modes** (toggleable in the Tail tab): **Classic** (free Verlet/PBD chain resting on the ground) and **Realistic** (biomechanical spine continuation with vertebral angular limits, distributed tissue mass, and bounded muscle torques).
  - Real gravity and block collisions (visible with `F3+B` hitboxes).
- **Live 3D Customization GUI (`V` key):** interactive 3D preview (`LMB` rotate, `RMB` tilt/zoom, `MMB` pan) with sliders for scale, tilt, span, and presets.
- **Custom 64×64 Textures *(Experimental / WIP)*:** early in-game pixel editor & `kinetic_custom.png` / `kinetic_template.png` support are currently **under active rework** (UV layout and texture editing do not work reliably yet and are being rebuilt alongside the `v2.3` fur overhaul).
- **Multiplayer Sync:** player settings automatically synchronize across all players and persist through death.

> **In active `v2.3` development:** moving from smooth tails to layered 3D fur shells + ears that react to nearby sounds.

---

## Installation

1. Download the `.jar` matching your Minecraft version from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/kinetic-ears-tails) or [GitHub Releases](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest).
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

**MIT License** — see [LICENSE](LICENSE).
