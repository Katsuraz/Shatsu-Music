# Album Sync — Minecraft 26.3 container candidates

Verified base backgrounds matching the wrapped `GuiGraphicsExtractor.blit(RenderPipeline, Identifier, int, int, float, float, int, int, int, int)` call:

| Screen | Texture | Separate draws preserved |
|---|---|---|
| CrafterScreen | crafter.png | Disabled-slot and redstone indicator sprites |
| BeaconScreen | beacon.png | Item icons and button sprites |
| BrewingStandScreen | brewing_stand.png | Fuel, brew progress and bubbles |
| CartographyTableScreen | cartography_table.png | Map and error overlays |
| DispenserScreen | dispenser.png | Single base background |
| GrindstoneScreen | grindstone.png | Error sprite |
| HopperScreen | hopper.png | Single base background |
| LoomScreen | loom.png | Slot placeholders, scroller, banner preview |
| ShulkerBoxScreen | shulker_box.png | Single base background |
| StonecutterScreen | stonecutter.png | Recipe icons and scroller |

Minecraft 26.3 sources:
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/crafterscreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/beaconscreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/brewingstandscreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/cartographytablescreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/dispenserscreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/grindstonescreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/hopperscreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/loomscreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/shulkerboxscreen/
- https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/stonecutterscreen/

Crafter source confirms one base texture blit in `extractBackground`; disabled-slot and powered/unpowered redstone sprites are separate draws and are not tinted. Smithing uses a sprite-based background; Horse and Nautilus remain deferred. Modded screens remain excluded. Both concrete class and exact texture allowlists are required. Runtime Mixin application and visuals remain NOT RUN.
