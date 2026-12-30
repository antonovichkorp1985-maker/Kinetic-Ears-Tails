# Changelog

## 2.4.2 — Animal presets and visual part selection

- Added animal appearance presets, including orange and white tigers, foxes, wolves, cats, raccoons and more.
- Added visual tail and ear shape catalogs with 3D thumbnails and an interactive character preview. Tail shapes and patterns/colors can be selected independently; ear shapes and colors have their own controls.
- Improved multiplayer appearance synchronization and refined interactions between nearby tails.
- Added visible tufts to the tufted ear shape. Hid the unfinished texture-painting tab; previously saved custom texture data is retained.

**Compatibility:** Minecraft 1.19.2 Forge, 1.20.1 Forge and 1.21.1 NeoForge. Clients and servers must use the matching 2.4.2 version. Existing custom textures on NeoForge can override procedural tail colors and patterns. Tail contact and visual performance depend on in-game conditions and settings.


## 2.4.1 — Changes since 2.2.0

**Changes since 2.2.0.** This is a consolidated summary: the procedural fur and redesigned ears were already introduced in earlier releases, including 2.4.0; they are not all new to 2.4.1.

## Ears, fur and tails
- Procedural 3D fur for tails, including a rounded tip, and redesigned ears with inner down, outer fur and tufts.
- Local fur options: enable/disable, density, fluffy or realistic style, plus experimental late-rendering and depth-write controls.
- Cosmetic wet fur: fur darkens and changes shape in water or rain, dries over time and can dry faster near heat.
- Tail rendering and anchoring refinements, including smoother transitions near the base, and rendering optimizations such as local-space fur caching and idle sleep. Performance depends on settings and hardware.

## Combat and gameplay
- Physical areas of visible tails can transfer supported attacks and contacts to the player: player and mob melee, projectiles, fire and lava. Normal game rules such as damage immunity, armor and PvP settings still apply.
- Visible ears can also register player melee, mob melee and projectile hits, even when the tail is hidden. Server-side selection checks obstruction and reach.
- Successful hits by ordinary, non-piercing arrows can leave an arrow visually attached to the struck tail segment instead of adding it to the body. Body hits remain separate; tail arrows sync to tracking players.

## Compatibility and notes
- Minecraft **1.19.2 Forge**, **1.20.1 Forge**, and **1.21.1 NeoForge**. Choose the matching file.
- Multiplayer requires this version on both the server and participating clients; its network protocol differs from older releases.
- Ear hitboxes and server-side tail physics are approximations and may not exactly follow the client animation. Individual fur strands are cosmetic, not hitboxes. Support for every modded attack or damage source is not guaranteed.
- Piercing arrows do not stick; tail-arrow visuals are temporary (up to 30 seconds, maximum 32 per player) and are cleared on logout or dimension change. Some special or modded arrows may use the ordinary arrow appearance.
- Custom texture editing and UVs remain work in progress. On NeoForge, custom textures can show older ears and hide the new tail fur; Forge custom textures are not yet applied to the procedural tail. Rendering with shaders and transparent objects can still vary.
- First-person body-mod integration is experimental on 1.21.1; no dedicated Forge integration is included.

## V56 (1.0.0) — Умеренная вертикальная инерция, 3D-коллизии, развязка полушарий
* Уменьшена вертикальная инерция груди и бёдер: чувствительность к прыжкам/падениям снижена более чем вдвое (`-vy * 2.4` грудь / `-vy * 2.8` бёдра вместо `5.2` / `7.5`), вертикальное затухание `0.74..0.76`, жёсткость `0.40..0.44`.
* Горизонтальная (Z) инертность сохранена: retention `0.86..0.92`, жёсткость `0.22..0.36`.
* Полная 3D-коллизия (AABB) груди, попы и поясного мешочка со стенами/блоками мира + взаимное отталкивание мешочка и груди.
* Полное разделение физики груди и бёдер: разные частоты (`chestAngle = tick * 1.15` vs `hipsAngle = tick * 0.72`), противофаза, противоположное направление turn-инерции.
* Независимая физика для каждого полушария груди (`chestLeft/chestRight`) и попы (`hipsLeft/hipsRight`) — 4 отдельных физических тела.
* Новая вкладка `[🎒 Мешочек]` в GUI: вкл/выкл, сдвиги X/Y/Z, размеры X/Y/Z (`0.10..0.50`).
* Исправлено наложение текста во вкладке `[🦊 Хвост]` (полноширинные строки).
* Мешочек центрирован относительно точки крепления на ремне — масштаб больше не сдвигает его в грудь.

## V54–V55 — 3D-коллизии и GUI
* Добавлена коллизия груди/попы/мешочка с блоками мира (V55).
* Отдельная вкладка мешочка, кнопки перехода между вкладками фигуры и мешочка (V54).

## Ранее
* Гибридный Verlet + PBD физический движок хвоста с постоянной гравитацией (`-0.070D` на земле / `-0.060D` в воздухе).
* Выход хвоста строго горизонтально из поясницы под 90° + плавный драп по рельефу без прогибов и левитации.
* 9 независимых хвостов с хитбоксами `F3 + B`, синхронное виляние бегущей волной.
* 5 анатомических форм ушек, U-образные 3D-чаши, асинхронная коллизия под потолками (3 стадии прижима).
* GUI с орбитальной камерой, пресеты «Фарадей» / «Феликс», пиксельная отрисовка текстуры.
* Синхронизация настроек между игроками по сети (мультиплеер).
