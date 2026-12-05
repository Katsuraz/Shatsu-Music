# Album Sync container candidates — Minecraft 26.3

**Audited branch:** `beta-1.6.9`  
**Source head:** `938fdb1b18ca631797951800230e9a3556a93665`  
**Purpose:** identify vanilla container screens worth adding without broadening Album Sync to every `AbstractContainerScreen`.

## Current integration boundary

`AlbumContainerMixin` wraps the texture-based `GuiGraphicsExtractor.blit(RenderPipeline, Identifier, int, int, float, float, int, int, int, int)` call inside `extractBackground`. It then checks both the concrete screen class name and a strict `minecraft:textures/gui/container/...` allowlist before drawing a small inset tint. The original draw is always invoked first. Item slots, labels, item icons, recipe controls, and semantic sprites are not the target.

## Candidate inventory

The 26.3 Javadocs confirm the listed classes are vanilla `AbstractContainerScreen` implementations and expose an `extractBackground(GuiGraphicsExtractor, int, int, float)` override. They also list a dedicated base-background Identifier field for each screen. This makes them candidates, not yet approval to add them: the actual 26.3 method body and its invocation descriptor still need to be checked against the exact Fabric/Loom runtime artifact.

| Screen | 26.3 background field | Candidate texture path | Other visual content to preserve |
|---|---|---|---|
| BeaconScreen | `BEACON_LOCATION` | `beacon.png` | Effect selection, confirm/cancel and button-state sprites |
| BrewingStandScreen | `BREWING_STAND_LOCATION` | `brewing_stand.png` | Fuel, brew progress and bubble sprites |
| CartographyTableScreen | `BG_LOCATION` | `cartography_table.png` | Map rendering, scaled/duplicated/locked map sprites and error state |
| CrafterScreen | `CONTAINER_LOCATION` | `crafter.png` | Disabled-slot, powered/unpowered redstone indicators |
| DispenserScreen | `CONTAINER_LOCATION` | `dispenser.png` | Keep item and slot content untouched |
| GrindstoneScreen | `GRINDSTONE_LOCATION` | `grindstone.png` | Error sprite |
| HopperScreen | `HOPPER_LOCATION` | `hopper.png` | Keep item and slot content untouched |
| LoomScreen | `BG_LOCATION` | `loom.png` | Banner preview/art, pattern/dye/banner slot sprites, recipe list and scroller |
| ShulkerBoxScreen | `CONTAINER_TEXTURE` | `shulker_box.png` | Keep item and slot content untouched |
| StonecutterScreen | `BG_LOCATION` | `stonecutter.png` | Recipe choices, selected/highlighted states and scroller |

26.3 Javadoc references:
- [BeaconScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/BeaconScreen.html), [BrewingStandScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/BrewingStandScreen.html), [CartographyTableScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/CartographyTableScreen.html)
- [CrafterScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/CrafterScreen.html), [DispenserScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/DispenserScreen.html), [GrindstoneScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/GrindstoneScreen.html)
- [HopperScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/HopperScreen.html), [LoomScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/LoomScreen.html), [ShulkerBoxScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/ShulkerBoxScreen.html), [StonecutterScreen](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/StonecutterScreen.html).

## Important source-version boundary

A separate public decompiled-source repository was inspected and contains the same class names, fields and texture blit pattern, but its README declares Minecraft **26.2**, not 26.3. It is useful as a cross-check only and is not accepted as the target-version proof for a 26.3 Mixin change. The project's rule is to verify exact target-version method bodies and descriptors rather than infer them from 26.2.

The 26.3 Javadocs establish class existence, inheritance, method signature and background-field names; they do not expose the full method bodies or exact invocation sequence. Therefore **no new container class or texture was added in this audit batch**. This is intentional: do not rely on the 26.2 source as proof of 26.3 invocation compatibility.

## Explicit exclusions / special cases

- `SmithingScreen`: remains excluded. It inherits `ItemCombinerScreen`, but its background path is not in the current supported texture allowlist; do not enable it merely because the base class is already a mixin target.
- `HorseInventoryScreen` and `NautilusInventoryScreen`: defer. Their mount-specific background and slot-sprite paths need separate inspection; they are not ordinary static container panels.
- Modded container screens: remain excluded even if they extend `AbstractContainerScreen` or reuse a vanilla texture. The exact class allowlist is intentional.
- `AbstractRecipeBookScreen` and other abstract/base types: do not add broad base-class matching as a shortcut.

## Next implementation gate

1. Obtain the exact vanilla 26.3 source/decompiled artifact generated for the project's configured Minecraft dependency (or inspect the exact class bytecode/mappings produced by the current Loom build).
2. For each candidate, verify the `extractBackground` body invokes the precise wrapped `GuiGraphicsExtractor.blit` descriptor with the expected Identifier and dimensions. Record any multiple base-texture draws separately.
3. Start with the simplest candidates (Dispenser, Hopper, Shulker Box, Brewing Stand, Beacon) and add only those whose exact 26.3 draw site is confirmed.
4. Add class-positive, texture-positive, and negative tests (Smithing, Horse, Nautilus, unknown modded class, non-container texture) alongside the implementation.
5. Keep the runtime matrix NOT RUN until a real Minecraft 26.3 client is available. Check-only CI is not mixin-application or visual proof.

No Java source, Mixin target, texture allowlist, preference, user setting, JAR, release or runtime state was changed in this audit.
