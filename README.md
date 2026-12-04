# Lumen Visuals 3.4

Визуальный клиентский мод для Minecraft **1.21.4 (Fabric)**. Меню — **Right Shift**.

## Что внутри (66 модулей)

**Визуал:** Hit Effects (искры, волна, осколки, молнии, звёзды), True Sight, Hit Flash, Hit Color, Hit Bubble, Hit Particles, Hit Sound, Hit Marker, Damage Numbers, Kill Effect,
Damage Vignette, Totem Pop, Block Overlay, Break Progress, Hitbox Customizer, Target ESP, Health Bars,
Armor Durability, Projectile Trails, Custom Hand, Animations, Zoom, Freelook, Render Tweaks, Fluid,
Fullbright, Time Changer, World Customizer, World Particles, Aurora, Speed Lines, Aspect Ratio, Self Nametag.

**Косметика:** Wings (5 форм, 5 стилей), Hats (шляпа, корона, ушки, рожки, венок), Nimbus, Trails,
Jump Circles, Aura, Cape, Pet (питомец рядом с вами).

**HUD:** Watermark, Armor HUD, Effects HUD, Cooldowns HUD, Target HUD, Hot Keys, Info HUD, Inventory HUD,
Pickup Log, Combo Counter, Item Counter, Custom Hotbar, Crosshair (с редактором по пикселям), Notifications.
У каждого элемента HUD — свой размер, цвета и прозрачность фона.

**ПвП:** Item Highlighter, Totem Tracker, Predictions, ElytraSwap, Lock Slot, PvP Save, Aim Info (инфо об игроке при наведении).

**Клиент:** Inventory Style (свой инвентарь/сундуки или ванильный), Interface (палитры, шрифт, размытие, масштаб меню), Stream Mode, Sound Controller.

## Меню

- ЛКМ по карточке — включить/выключить, ПКМ или «⋯» — настройки, СКМ — клавиша
- «Редактор HUD»: тащите элементы мышью, колёсико — размер, ПКМ — цвета и фон
- Прицел: Crosshair → «Свой рисунок» → «Нарисовать»

## Сборка

GitHub Actions (`.github/workflows/build.yml`) или вручную: Java 21 + Gradle 8.14, `gradle build`.
Готовый мод — `build/libs/lumen-visuals-3.0.0.jar`. Нужен **Fabric API** для 1.21.4.

Шрифт Inter распространяется по лицензии SIL OFL 1.1 (файл OFL.txt в папке шрифта).
