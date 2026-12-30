

> **2.4.2:** Supported attacks can hit ears and tails; ordinary non-piercing arrows can visually stick to tails. Install 2.4.2 on both server and clients. See the [changelog](CHANGELOG.md) for limitations.
[🇷🇺 Русская версия](README.md) · [📜 Changelog](CHANGELOG.md) · [🚀 Publishing guide](GITHUB_SETUP.md)


> **License:** All Rights Reserved for current development and releases after 2.4.0. Earlier releases made available under MIT retain their original terms.

---

## ✨ Features

### 🐱 Ears
* Ear shapes include: ★ Ember Tuft, 🦊 Kitsune / 🐱 Cat, 🐺 Wolf, 🐰 Rabbit, 🐻 Bear.
* True 3D volume: U-shaped shells with hollow cavity and fuzzy inner fur.
* Independent left/right ear physics with **async ceiling collision** (3 stages of flattening in low corridors).
* Rotating 3D hitboxes (`F3+B`) — 6 separate AABBs that follow the head.

### 🦊 Tail
* Hybrid **Verlet + PBD** rope physics engine with constant gravity (`-0.070D` on ground / `-0.060D` in air) — no levitation, no sagging dips.
* First segment exits the lower back strictly horizontally (90° out of the spine), flush against the skin; distal segments drape smoothly onto any terrain.
* 1–6 user segments (GUI slider) over a high-resolution internal physical chain.
* Up to **9 independent tails** (Kitsune mode), each with its own `F3+B` hitbox chain.
* Live synchronized wagging as a traveling wave.

### 🎨 GUI
* **Orbit camera 3D preview:** LMB-drag rotate, RMB/scroll zoom, MMB/Shift+LMB pan.
* Animal presets include Fox, Wolf, Cat, Rabbit, orange and white Tiger, and more.
* Select ear and tail shapes in visual catalogs with 3D thumbnails; choose tail pattern and colors independently. The unfinished texture-painting tab is hidden.
* Network sync — other players see your ears and tails (multiplayer!).

---

## 🖥️ Supported versions
* Minecraft **1.19.2** — Forge 43.3.x, Java 17
* Minecraft **1.20.1** — Forge 47.4.x, Java 17
* Minecraft **1.21.1** — NeoForge 21.1.x, Java 21

Choose the JAR matching both the Minecraft version and loader.

## 📥 Installation
1. Install the matching Forge or NeoForge version listed above.
2. Copy the matching `KineticEarsTails-<minecraft>-2.4.2.jar` into your `.minecraft/mods/` folder.
3. Launch, press **V** (or **G**) in-game to open the customization GUI.

## 🛠️ Building from source
Windows:
```powershell
.\gradlew.bat build
```
Linux/macOS:
```bash
chmod +x gradlew
./gradlew build
```
The built jar appears in `build/libs/`.

## 🧩 Project structure
```
src/main/java/com/kinetic/earstails/
├── KineticEarsTails.java            # Mod entry point (FML events)
├── capability/                    # PlayerEarsTailData — persistent player settings (NBT)
├── client/
│   ├── ClientEvents.java          # Keybinds, tick hooks, network
│   ├── gui/                       # EarsTailCustomizationScreen, TextureCanvasWidget
│   ├── model/                     # KineticEarsTailsel, KineticTailModel, KineticBodyModel
│   └── render/                    # EarsAndTailLayer, ProceduralTailRenderer
├── network/                       # ModPacketHandler, SyncEarsTailPacket
└── physics/
    ├── TailPhysicsEngine.java     # Verlet+PBD rope and world collisions
    └── core/                      # PhysicsChain, PhysicsParticle, PhysicsWorldCollider
```

## 🤝 Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md).

## 🔒 Security
See [SECURITY.md](SECURITY.md).

## 📄 License
**All Rights Reserved** for current development and releases after 2.4.0, including 2.4.2 — see [LICENSE](LICENSE). Earlier releases made available under MIT, including 2.4.0, retain their [MIT terms](LICENSE-MIT-previous-versions.txt).
