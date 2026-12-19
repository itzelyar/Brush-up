# Brushed Up

A Forge mod for **Minecraft 26.2** (Forge 65.1.10) that upgrades the archaeology brush.

## Features

### New brushes
| Brush | Speed | Durability | Lucky Find | Sense range | Extra |
|---|---|---|---|---|---|
| Brush (vanilla) | 1x | 64 | – | 6 | – |
| Iron Brush | 2x | 160 | 5% | 8 | – |
| Golden Brush | 3x | 48 | 30% | 8 | – |
| Diamond Brush | 3x | 512 | 10% | 10 | – |
| Netherite Brush | 4x | 1024 | 15% | 12 | Brushes a 3x3 area, fireproof |

### New things every brush can do (the vanilla brush too)
- **Sifting:** brush plain gravel, sand or red sand. After about 2 seconds the block is used up and you get a small find: flint, iron or gold nuggets, clay, bone meal, string. Rare finds are emeralds, raw gold, or even a nautilus shell.
- **Moss cleaning:** brush mossy stone bricks or mossy cobblestone (blocks, stairs, slabs, walls) and they turn back into clean blocks. Sometimes you get a moss carpet back.
- **Pet grooming:** right-click your own tamed wolf, cat, parrot or horse with a brush. It shows hearts and heals the pet. Better brushes heal more.
- **Chicken feathers:** brush a chicken and you might get a feather.
- **Archaeologist's Sense:** sneak while holding a brush. A sparkle trail points toward the nearest suspicious sand or gravel. The sparkles change and pulse faster when you're within 4 blocks.

### Upgrades from the better brushes
- **Faster brushing:** suspicious blocks, sifting and moss cleaning all go faster.
- **Lucky Find:** a chance to get a second copy of what you dug up or sifted.
- **Area brushing:** the netherite brush also brushes the 8 suspicious blocks around the one you aim at.
- **Unbreaking and Mending** can go on every new brush.

## Recipes

Iron, golden and diamond brushes use the same shape as the vanilla brush, with the copper ingot replaced:

```
 Feather
 Iron ingot / Gold ingot / Diamond
 Stick
```

**Netherite Brush:** in a smithing table, combine a Netherite Upgrade template, a Diamond Brush and a Netherite Ingot.

## Getting the .jar (GitHub builds it for you)

1. Create a new repository on GitHub and upload **all** files from this folder, including the hidden `.github` folder.
2. Open the **Actions** tab. The "Build mod jar" workflow starts by itself after every upload (or press **Run workflow**).
3. When it shows a green check, open the run and download **brushedup-jar** at the bottom. Unzip it to get the `.jar` and put it in your `mods` folder.

If the build has a red X, open the run, click **Build**, and copy the error lines. Those are what to fix.

## Building on your own PC

You need JDK 25 and Gradle 9.5. Then run `gradle build`. The jar ends up in `build/libs/`.
