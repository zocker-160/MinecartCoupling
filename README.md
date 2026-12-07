# Minecart Coupling

This mod allows you to tie minecarts together with leads, so that they move together as a train.

If [Future MC](https://www.curseforge.com/minecraft/mc-mods/future-mc) is installed, couplings instead require its metal chain item; the lead is only used as a fallback when Future MC is not installed (or its chain block is disabled in Future MC's config).

Demo: https://youtu.be/mSGwBlwE4MA

# Why this mod?

Unlike vanilla "merged minecarts" (https://minecraft.gamepedia.com/Minecart), this mod makes minecart coupling:

- Easy - simply use a lead (or Future MC's chain)!
- Reliable - couplings don't break when going up- or down-hill, or when going around corners!
- Pretty - you can see the chain between coupled minecarts!


The physics of minecart coupling are taken from Railcraft (https://github.com/Railcraft/Railcraft). So all credit to those guys!

However, unlike Railcraft, this mod is is intentionally small. It does not add any items, blocks, or recipes.
All it does is change (some might say fix) minecart physics, so that they can be coupled together reliably.

# How to couple minecarts:

1. Ensure the minecarts are close enough together. Trying to tie 2 Minecarts together will fail if they are too far away from eachother.
2. Hold a lead (or Future MC's chain when that mod is installed).
3. Right click on the first minecart.
4. Right click on the second minecart.
5. ???
6. Profit. Your 2 minecarts will now be coupled. The coupling item will be consumed, and the minecarts will move to be at coupled distance from eachother. A chain is drawn between them.

# How to uncouple minecarts:

Whenever a coupling is destroyed, it will drop the item used in the coupling. Use one of the following options:

1. Punching a minecart once will destroy all its couplings.
2. Tying 2 minecarts together which are already coupled will instead remove the existing coupling.
3. Destroying a minecart will also destroy all its couplings.

# Furnace minecart engine

A furnace minecart can drive a whole coupled train:

- Right click the furnace cart with fuel to load it and switch the engine on.
- Right click it with an empty hand (or a non-fuel item) to toggle the engine on or off.
- Sneak-right-click it to open the fuel GUI while on foot, or press `U` while riding.
- A small sight-glass tube on top of the cart shows the remaining fuel as a coloured column, like a chimney gauge.
- A running engine puffs dark grey chimney smoke while it burns fuel.
- A running engine moves every cart of the train at a constant speed, including through turns.

The speed is configured in `config/minecartcoupling.cfg`:

```
general {
    # blocks per second, default 8.0
    S:engineSpeed=8.0
}
```

Vanilla rails clamp minecart speed to 8 blocks per second, so higher values have no effect.

# Requirements

Requires Minecraft 1.12.2.

Requires Minecraft Forge 14.23.5.2847 or newer.
