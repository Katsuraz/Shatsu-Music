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

Pure allowlist tests cover all documented additions and the transient exclusions. Exact-head Java 25 check-only CI [47527137618](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47527137618) passed at `38eec88a078879b40d2e2d530630caac7b6d8a98`. Fabric callback ordering, actual visuals, GUI-scale behavior and compatibility remain runtime NOT RUN until the consolidated test JAR is authorized.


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

## Existing options pages — coverage and regression pass

The following concrete classes were already in the strict allowlist. This pass adds explicit positive self-test coverage and records their Minecraft 26.3 source evidence:

| Screen | Exact class | 26.3 source evidence | Safety notes |
|---|---|---|---|
| Accessibility | `net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/accessibilityoptionsscreen/) declares a concrete `OptionsSubScreen`. | Narrator and high-contrast semantics remain vanilla; only the shared decorative background and supported widget outlines apply. |
| Chat Options | `net.minecraft.client.gui.screens.options.ChatOptionsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/chatoptionsscreen/) declares a concrete `OptionsSubScreen` with chat visibility, color, link, opacity, scale and layout options. | This settings page is distinct from live `ChatScreen`; chat messages and overlay rendering remain untouched. |
| Language Selection | `net.minecraft.client.gui.screens.options.LanguageSelectScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/languageselectscreen/) declares a concrete `OptionsSubScreen` with a language list and search `EditBox`. | Language selection, warning text and search input remain vanilla; edit boxes are excluded from widget outlining. |
| Mouse Settings | `net.minecraft.client.gui.screens.options.MouseSettingsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/mousesettingsscreen/) declares a concrete `OptionsSubScreen`. | Sensitivity, wheel, inversion and cursor options retain vanilla behavior. |
| Sound Options | `net.minecraft.client.gui.screens.options.SoundOptionsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/soundoptionsscreen/) declares a concrete `OptionsSubScreen` with master/category volume, device, subtitles and directional audio options. | Audio controls and subtitle semantics remain vanilla. |
| Video Settings | `net.minecraft.client.gui.screens.options.VideoSettingsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/videosettingsscreen/) declares a concrete `OptionsSubScreen`; it opens a separate `UnsupportedGraphicsWarningScreen` for GPU warnings. | Video controls remain vanilla. The warning screen stays outside the allowlist; its confirmation flow is not themed. |
| Controls | `net.minecraft.client.gui.screens.options.controls.ControlsScreen` | [26.3 class hierarchy and constructors](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/screens/class-use/Screen.html) list the concrete Controls screen in the controls package. | Control settings remain vanilla; only known generic widget outlines are eligible. |
| Key Bindings | `net.minecraft.client.gui.screens.options.controls.KeyBindsScreen` | [26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/options/controls/keybindsscreen/) declares a concrete `OptionsSubScreen` and custom key-capture handling. | Key capture/list entries remain vanilla; custom list entries are not in the widget allowlist. Only recognized generic buttons receive the existing outline. |

All eight screens are exact concrete allowlist entries. `OptionsSubScreen` remains excluded as a shared abstract base; unknown and modded screens remain vanilla.