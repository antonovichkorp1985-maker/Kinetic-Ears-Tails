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

*Автор: **ChemistryCat** · Актуальный релиз GitHub: **[v2.4.1](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/tag/v2.4.1)***

</div>

---

## Поддерживаемые версии Minecraft

| Minecraft | Загрузчик | Ветка | Java |
|---|---|---|---|
| **1.21.1** | NeoForge 21.1.x | `1.21.1-neoforge` | 21 |
| **1.20.1** | Forge 47.x | `1.20.1-forge` | 17 |
| **1.19.2** | Forge 43.4.0+ | `main` | 17 |

---

> Уши и хвост могут получать поддерживаемые попадания; обычные непробивающие стрелы могут визуально застревать в хвосте. В сетевой игре необходима версия 2.4.1 и на сервере, и у игроков.

## Возможности

- **3D-ушки (5 форм):** с кисточками, кошачьи, лисьи, заячьи и медвежьи — с независимой физикой (ушки пригибаются в низких помещениях и от стен). Обновлённые ушки покрыты шерстью, включая внутренний пушок и короткие кисточки по краям. Они также пригибаются от урона и экспериментально реагируют на некоторые звуки поблизости, но распознаются не все звуки.
- **Физический хвост (Verlet + PBD):** от 1 до 9 хвостов веером + ★ супер-объёмный плюшевый хвост и ✨ девятихвостая Кицунэ.
  - **2 режима физики** (вкладка «Хвост»): **Классика** (свободная Verlet/PBD-цепь, стелющаяся по земле) и **Реалистичная** (продолжение позвоночника с угловыми пределами позвонков, распределённой массой тканей и ограниченными мышечными моментами).
  - Реальная гравитация и коллизии с блоками (видны через `F3+B`).
- **Процедурная 3D-шерсть:** изогнутые волоски покрывают хвост и его кончик. У супер-объёмного хвоста несколько наборов волос растут с общей поверхности. Лисий пресет выбирает объёмный хвост со светлым кончиком.
- **Локальные настройки шерсти:** в меню **3D Fur settings** можно выключить шерсть и изменить её густоту. Детализация зависит от расстояния; уменьшение густоты снижает нагрузку, но FPS зависит от системы. Поздний проход и запись глубины можно переключать для экспериментов с совместимостью.
- **GUI кастомизации по клавише `V`:** живой 3D-предпросмотр (`ЛКМ` вращение, `ПКМ` наклон/зум, `СКМ` сдвиг), настройка размеров, наклона и пресетов.
- **Кастомные текстуры 64×64 *(экспериментально / в переработке)*:** редактор и UV-развёртка ещё дорабатываются. На Forge 1.19.2/1.20.1 сохранённая текстура пока не применяется к рендеру хвоста. На NeoForge 1.21.1 своя текстура может включить старые уши и скрыть новую шерсть хвоста.
- **Мультиплеер:** настройки синхронизируются между всеми игроками и сохраняются после смерти.

> **Рендер и производительность:** облака, вода, прозрачные объекты и шейдеры всё ещё могут вызывать артефакты. При необходимости попробуйте настройки позднего прохода и записи глубины: они не являются универсальным исправлением. Высокая густота шерсти может сильно нагружать систему. Рендер нового меха через мод FirstPerson экспериментален на 1.21.1; отдельной интеграции для Forge нет.
>
> Версия 2.4.1 собрана из текущих исходников. Серверные области ушей и хвоста приблизительны; подробности и ограничения — в [списке изменений](CHANGELOG.md).

---

## Установка

1. Скачай `.jar` под свою версию Minecraft **и загрузчик** с [GitHub Releases](https://github.com/antonovichkorp1985-maker/Kinetic-Ears-Tails/releases/latest) или из [раздела файлов CurseForge](https://www.curseforge.com/minecraft/mc-mods/kinetic-ears-tails/files). Проверь номер файла; доступность на CurseForge зависит от публикации.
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

**Все права защищены (All Rights Reserved)** для текущей разработки и релизов после 2.4.0, включая 2.4.1 — см. [LICENSE](LICENSE). На ранее опубликованные по MIT версии, включая 2.4.0, по-прежнему распространяются [условия MIT](LICENSE-MIT-previous-versions.txt).
