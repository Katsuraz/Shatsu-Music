# Album Sync — Minecraft 26.3 menu-screen candidates

## Added in this batch

| Screen | Exact class | 26.3 source evidence | Safety notes |
|---|---|---|---|
| Edit World | `net.minecraft.client.gui.screens.worldselection.EditWorldScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/worldselection/editworldscreen/) declares the concrete client screen extending `Screen`; it uses a centered layout, an `EditBox`, and buttons. | Background tint runs after the screen background; text and edit-box contents remain vanilla. The widget allowlist still excludes edit boxes. |
| World Creation Game Rules | `net.minecraft.client.gui.screens.worldselection.WorldCreationGameRulesScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/worldselection/worldcreationgamerulesscreen/) declares the concrete screen extending `AbstractGameRulesScreen`. | Shared base uses ordinary Screen lifecycle; custom rule rows and input semantics are not recolored. |
| In-World Game Rules | `net.minecraft.client.gui.screens.options.InWorldGameRulesScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/inworldgamerulesscreen/) declares the concrete screen extending `AbstractGameRulesScreen`; loading state and server-provided rule flow are separate content. | Only the decorative screen background and existing allowlisted widgets can change. Server rule values, validation colors and text remain vanilla. |

Shared base evidence: [AbstractGameRulesScreen 26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/worldselection/abstractgamerulesscreen/) confirms it extends `Screen`, builds its own header/content/footer, and renders rule content separately. The current Fabric `ScreenEvents.afterBackground` adapter is retained; no mixins or geometry/input changes were added.

## Explicit exclusions

- `ChatScreen` and social interaction overlays remain excluded.
- Transient `ConfirmScreen` and `ProgressScreen` remain excluded.
- Unknown and modded screens remain vanilla.
- Abstract base classes are never allowlisted.

## Verification boundary

Pure allowlist tests cover all three additions and the transient exclusions. Java 25 check-only CI is required on the final checkpoint. Fabric callback ordering, actual visuals, GUI-scale behavior and compatibility remain runtime NOT RUN until the consolidated test JAR is authorized.


## Added in the next coverage pass

| Screen | Exact class | 26.3 source evidence | Safety notes |
|---|---|---|---|
| Online Options | `net.minecraft.client.gui.screens.options.OnlineOptionsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/onlineoptionsscreen/) declares a concrete client class extending `OptionsSubScreen`; its settings list owns ordinary controls and separate friend/privacy confirmation flows. | Only the shared decorative background and existing button/cycle-widget outlines are affected. Friend settings, account links, server/Realms controls, async results and confirmation screens remain vanilla. |
| Font Options | `net.minecraft.client.gui.screens.options.FontOptionsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/fontoptionsscreen/) declares a concrete class extending `OptionsSubScreen` and adds Unicode-font options to the shared options list. | Only background and existing allowlisted widgets change; font previews and text rendering remain vanilla. |

`OptionsSubScreen` is a shared base, not a blanket target. `UnsupportedGraphicsWarningScreen` is a warning surface and remains excluded to preserve its semantic presentation. The Online Options screen is a settings page, not the social-interaction overlay; `SocialInteractionsScreen` and `ChatScreen` remain excluded.


## Added in this coverage pass

| Screen | Exact class | 26.3 source evidence | Safety notes |
|---|---|---|---|
| Credits & Attribution | `net.minecraft.client.gui.screens.CreditsAndAttributionScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/creditsandattributionscreen/) declares a concrete `Screen` with a standard header/content/footer layout and ordinary buttons. | Only inherited decorative screen background and existing allowlisted widgets are styled. The actual credits roll (`WinScreen`) and external-link confirmation flow remain vanilla. |
| Realms main screen | `com.mojang.realmsclient.RealmsMainScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/com/mojang/realmsclient/realmsmainscreen/) declares `RealmsMainScreen extends RealmsScreen`; [RealmsScreen](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/realms/realmsscreen/) extends vanilla `Screen`. The main screen calls `super.extractRenderState` before its custom content. | Only the inherited decorative background receives the existing menu tint. Realm status lights, server names/versions, subscription states, custom controls, async results and row content remain untouched; custom Realms widgets are not added to the widget-outline allowlist. Other Realms sub-screens remain excluded. |

`WinScreen` and `DisconnectedScreen` remain excluded because their credits/error/connection semantics should retain vanilla presentation. The Realms addition is deliberately limited to the main landing screen, not a package-wide `RealmsScreen` rule.
