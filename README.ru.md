<div align="center">

# 🦊 Kinetic Ears & Tails

**Независимый косметический мод для Minecraft — 3D-ушки, физические хвосты с биомеханикой, 3D-редактор и синхронизация в мультиплеере**

[![Language: English](https://img.shields.io/badge/Language-English-0969da?style=for-the-badge)](README.md)
[![Язык: Русский](https://img.shields.io/badge/Язык-Русский-2ea44f?style=for-the-badge)](README.ru.md)

[![CurseForge](https://img.shields.io/badge/CurseForge-Kinetic%20Ears%20%26%20Tails-f16436?style=flat-square&logo=curseforge)](https://www.curseforge.com/minecraft/mc-mods/kinetic-ears-tails)
[![GitHub Release](https://img.shields.io/github/v/release/antonovichkorp1985-maker/Kinetic-Ears-Tails?style=flat-square&color=blue)](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.20.1%20%7C%201.19.2-orange?style=flat-square)](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest)
[![Discord](https://img.shields.io/badge/Discord-Сообщество-5865F2?style=flat-square&logo=discord&logoColor=white)](https://discord.gg/8aaGuc8gt8)
[![X](https://img.shields.io/badge/X-@leonid__vol32981-000000?style=flat-square&logo=x&logoColor=white)](https://x.com/leonid_vol32981)
[![YouTube](https://img.shields.io/badge/YouTube-ChemistryCat-FF0000?style=flat-square&logo=youtube&logoColor=white)](https://www.youtube.com/@chemistrycat08414)

*Автор: **ChemistryCat** · Актуальный релиз: **v2.2.1** (`v2.3` с многослойным 3D-мехом и реакцией ушек на звуки в разработке)*

</div>

---

## Поддерживаемые версии Minecraft

| Minecraft | Загрузчик | Ветка | Java |
|---|---|---|---|
| **1.21.1** | NeoForge 21.1.x | `1.21.1-neoforge` | 21 |
| **1.20.1** | Forge 47.x | `1.20.1-forge` | 17 |
| **1.19.2** | Forge 43.4.0+ | `main` | 17 |

---

## Возможности

- **3D-ушки (5 форм):** с кисточками, кошачьи, лисьи, заячьи и медвежьи — с независимой физикой (ушки пригибаются в низких помещениях и от стен).
- **Физический хвост (Verlet + PBD):** от 1 до 9 хвостов веером + ★ супер-объёмный плюшевый хвост и ✨ девятихвостая Кицунэ.
  - **2 режима физики** (вкладка «Хвост»): **Классика** (свободная Verlet/PBD-цепь, стелющаяся по земле) и **Реалистичная** (продолжение позвоночника с угловыми пределами позвонков, распределённой массой тканей и ограниченными мышечными моментами).
  - Реальная гравитация и коллизии с блоками (видны через `F3+B`).
- **GUI кастомизации по клавише `V`:** живой 3D-предпросмотр (`ЛКМ` вращение, `ПКМ` наклон/зум, `СКМ` сдвиг), настройка размеров, наклона и пресетов.
- **Кастомные текстуры 64×64 *(Экспериментально / в переработке)*:** встроенный редактор текстур и UV-развёртка сейчас **находятся в активной доработке** (изменение текстур пока работает нестабильно и переделывается вместе с новой шерстью в `v2.3`).
- **Мультиплеер:** настройки синхронизируются между всеми игроками и сохраняются после смерти.

> **В разработке (`v2.3`):** переход от гладких хвостов к многослойным объёмным оболочкам меха + реакция ушек на звуки поблизости.

---

## Установка

1. Скачай `.jar` под свою версию Minecraft с [CurseForge](https://www.curseforge.com/minecraft/mc-mods/kinetic-ears-tails) или [GitHub Releases](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest).
2. Положи `.jar` в папку `mods/`.
3. Запусти игру и нажми **V** для открытия 3D-редактора.

---

## Сборка из исходников

```bash
# Windows
.\gradlew.bat build

# Linux / macOS
./gradlew build
```

---

## Лицензия

**MIT License** — см. [LICENSE](LICENSE).
