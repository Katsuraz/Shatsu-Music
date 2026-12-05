## Scoreboard and chat glass-material pass — 2026-12-05

- Scoreboard sidebar: neutral black background fills retain their vanilla alpha and receive the shared rounded translucent glass body, upper sheen and lower rim. Team-colored rows, text, scores and semantic indicators remain unchanged.
- Chat: neutral black background rectangles receive the same glass overlay; message text, timestamps, indicators, selection and chat input are not recolored by this hook.
- Existing independent Scoreboard and Chat Album Sync toggles gate the treatment. No settings/schema/dependency changes.
- Injection targets use the existing verified fill call sites; exact mixin application and screen-specific geometry still require Java 25 CI plus runtime testing with chat focused/unfocused and scoreboard visible.
- No JAR built.

---

## HUD glass-material refinement — 2026-12-05

- Player-list neutral black background fills now retain their vanilla alpha/tint behavior and receive the shared low-alpha rounded glass body, upper sheen and lower rim. Team colors, names, scores, hearts, ping icons and other non-black semantic fills remain unchanged.
- Boss-bar background sprites now receive the same shared glass-surface treatment after the original background draw. The boss-colored progress fill remains untouched.
- Both remain independently gated by existing Player List and Boss Bar settings. No new preferences or migration.
- The shared renderer rejects zero tint and undersized rectangles. This is still a decorative background-only enhancement, not a reskin of player rows, boss progress or other HUD indicators.
- Static implementation only; actual injection application, pixel appearance, overlapping fills, shader compatibility and GUI scaling require the consolidated Minecraft 26.3 runtime pass.

## Remaining planned HUD surfaces — explicit gap, not complete

The original Album Sync proposal also named an optional XP-bar surround and a status-bar frame. They are **not implemented** in the current adapter set.

- Current HUD styling covers hotbar background/selection, chat background, scoreboard sidebar, player-list background and boss-bar background.
- XP progress, health/armor/food/air/mount indicators, crosshair and item-use/cooldown indicators remain vanilla and semantically intact.
- Minecraft 26.3 exposes `ExperienceBar.extractBackground(GuiGraphicsExtractor, DeltaTracker)` as a separate callback ([26.3 API reference](https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/contextualbar/experiencebar.html)), but the exact background blit invocation from the configured Loom source has not been confirmed. No mixin is added from a guessed descriptor.
- The status row moves with health rows, mounts and air bubbles; no fixed background rectangle is assumed safe without exact geometry and runtime inspection.
- Treat these as known optional-scope gaps. Do not call Album Sync a universal Minecraft UI replacement. Revisit only with exact 26.3 source evidence and a design that leaves all semantic indicators unchanged.

# Album Sync coverage audit — Beta 2.0

**Branch:** `beta-1.6.9`  
**Source head audited:** `9a5110827c24ebc7bd8658cf952e1854d14271c8`  
**Audit roles applied:** Minecraft UI & Rendering; Minecraft Runtime QA; Fabric Mixin Compatibility (static review of the existing optional mixin configuration).  
**Method:** source, registration, preference and self-test review. No Minecraft client was launched; all runtime scenarios below remain NOT RUN.

## Executive result

Album Sync is safely opt-in by default and already preserves important vanilla semantics, but its current coverage is a set of selected surfaces, not a complete Minecraft-wide skin. After this follow-up implementation, the material remaining limits are:

1. The scoreboard, player-list and boss-bar backgrounds now have independent settings. Existing settings files that lack the two new fields retain the old scoreboard value while the new player-list and boss-bar toggles default OFF.
2. Container styling remains a deliberately selected subset of vanilla screens and exact textures. The earlier audit described a class-allowlist mismatch too broadly; the 26.3 hierarchy cross-check below confirms the supported furnace subclasses are all named, while Smithing is intentionally excluded by the texture allowlist.
3. Automated tests cover preference isolation and old-settings migration, but do not prove Fabric callbacks register on intended live screens or that any mixin injection actually applies.
4. The menu callback allowlist covers common title/world/multiplayer/pause screens, the concrete accessibility/chat/language/mouse/sound/video/controls/key-bindings options pages, Online and Font Options, world-edit/rules pages, Credits & Attribution and the Realms landing screen. It is not a blanket all-screen or all-overlay theme. Unknown, modded, abstract-base and semantic warning/confirmation screens intentionally remain vanilla.

## 1. Current surface coverage

| Surface | Integration | Preference gate | Current behavior / limit |
|---|---|---|---|
| Title, death, select/create world, multiplayer, pause, options and selected options pages | Fabric `ScreenEvents.AFTER_INIT`, background and foreground callbacks | Master + Menus / Widgets | Exact class-name allowlist. Background tint and supported widget outlines only. |
| Resource/data-pack selection and skin customization | Same Fabric callbacks | Master + Menus / Widgets | Explicitly added to allowlist and self-test. |
| Credits & Attribution and Realms landing screen | Same Fabric callbacks | Master + Menus / Widgets | Exact concrete classes only. Credits roll, external-link confirmations and Realms sub-screens remain vanilla; Realms custom status/content rendering is untouched. |
| Other vanilla and modded screens | None unless exact class is allowlisted | None | Deliberately vanilla. No generic all-screen tint. |
| Buttons, cycle buttons, option sliders, option-list widgets and checkboxes | Foreground widget outline | Master + Widgets | Exact widget-class allowlist; only visible, active, in-bounds widgets are drawn. Edit boxes and unknown widgets are not outlined. |
| Inventory, creative inventory, generic container, crafting, furnace-family, merchant, item-combiner and enchantment screen background textures | Optional `AlbumContainerMixin` wrapping selected background blits | Master + Containers | Also gated by exact runtime class name and exact supported texture identifier. The class gate is narrower than the mixin target list. |
| Hotbar background and selection frame | Optional `AlbumHudMixin` | Master + Hotbar | Background fill and selection outline only. Item icons, counts, durability and other status sprites are not tinted. |
| Chat background | Optional `AlbumChatMixin` | Master + Chat | Only neutral black fills are tinted; original alpha is retained. |
| Scoreboard sidebar background | Optional `AlbumHudMixin` | Master + Scoreboard | Neutral black fill only. |
| Player-list background | Optional `AlbumPlayerListMixin` | Master + Player List | Neutral black fill only; independently selectable. |
| Boss-bar background | Optional `AlbumBossBarMixin` | Master + Boss Bar | Background sprite only; boss progress remains vanilla; independently selectable. |
| Settings Studio live preview | Native preview in `SearchScreen.drawAlbumSyncPreview` | Current Album Sync preferences | Shows menu plus Containers, Hotbar, Chat, Scoreboard, Player List and Boss Bar samples together; each sample uses its own derived style channel. Decorative mock only, not a live Minecraft screen or proof of mixin behavior. |
| Unknown/custom GUI, social overlay and chat screen | No integration | None | Explicit exclusions; remain vanilla. |

## 1.1 Settings Studio live-preview coverage — 2026-12-05

The previous Album Sync preview showed a pause-menu mock and a hotbar sample only. It did not visually expose whether the other independently configurable surfaces were enabled. The preview now presents seven compact samples: menu background, container background, hotbar, chat panel, scoreboard, player-list panel and boss-bar background. Each sample consumes its corresponding AlbumSync.Style channel; the boss-bar progress indicator and hotbar slot outlines remain neutral/semantic. The source label still distinguishes the selected source from Vanilla/off.

This is a static settings illustration. It does not render actual Minecraft screens, load mixins, or establish runtime correctness. Existing AlbumSyncSelfTest assertions cover independent style channels; visual layout, clipping and tint appearance remain pending the consolidated in-game test.

## 2. Confirmed issues and decisions

### A. Scoreboard, player-list and boss-bar controls are now independent

Implementation follow-up:
- The existing `scoreboard` preference continues to gate only the scoreboard sidebar.
- New `playerList` and `bossBar` preferences independently gate their respective neutral background fills.
- Settings now expose “Scoreboard sidebar”, “Player list background” and “Boss bar background”.
- UI audit found the last two rows were omitted from the shared switch-render predicate even though click handling and values were wired. The predicate now includes all six surface toggles (containers, hotbar, chat, scoreboard, player list, boss bar), with regression assertions; reset and RGB rows remain non-switch controls.
- Older serialized Album Sync preferences omit the new fields; the boxed fields normalize to `false`, preserving the old scoreboard setting and keeping the newly independent surfaces safely OFF.
- `AlbumSyncSelfTest` now checks style isolation, preference edits preserving sibling settings, persistence round-trip and old-record migration.

### B. Container screen coverage is selected, not universal

The earlier wording that the mixin target list was broader than the runtime allowlist did not establish an actual skipped supported screen. A 26.3 class-hierarchy cross-check shows:
- `AbstractFurnaceScreen` has direct concrete subclasses `BlastFurnaceScreen`, `FurnaceScreen` and `SmokerScreen`; all three are in the exact class allowlist and have matching supported textures.
- `ItemCombinerScreen` has direct subclasses `AnvilScreen` and `SmithingScreen`; Anvil is allowlisted and its texture is supported. Smithing is deliberately excluded because its texture is not in the exact supported texture set.
- `ContainerScreen` is a concrete `AbstractContainerScreen` implementation and is explicitly allowlisted.
- Ten additional concrete container screens are now in the exact class/texture allowlists: Beacon, Brewing Stand, Cartography Table, Crafter, Dispenser, Grindstone, Hopper, Loom, Shulker Box and Stonecutter. Their neutral base textures are tinted only; separate item, map, banner, recipe, disabled-slot, redstone, error, progress and scroller draws remain vanilla. Smithing, Horse, Nautilus and modded screens remain excluded.

Cross-reference class hierarchy: [26.3 AbstractFurnaceScreen](https://aldak.netlify.app/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/abstractfurnacescreen), [26.3 ItemCombinerScreen](https://aldak.netlify.app/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/itemcombinerscreen), [26.3 AbstractContainerScreen subclasses](https://aldak.netlify.app/javadoc/26.3.x/net/minecraft/client/gui/screens/inventory/abstractcontainerscreen). These Javadocs are a cross-check of 26.3 class relationships; compile CI remains the project's Fabric/Mojang-mapped target check, and runtime mixin application is still NOT RUN.

**Decision:** retain the exact class and texture allowlists. Do not broaden them to every `AbstractContainerScreen`; each additional screen needs a verified neutral texture/draw path and a deliberate product-coverage decision. Expand the positive/negative allowlist assertions when new surfaces are intentionally added.

### C. Menu allowlist is intentionally incomplete

Current exact allowlist includes:
- Title and death.
- Select/Create World and Join Multiplayer.
- Pause and Options.
- Video, Sound, Accessibility, Chat, Language, Mouse, Controls and Key Binds.
- Pack Selection and Skin Customization.
- Online Options and Font Options (added after checking their concrete 26.3 classes and shared options-list rendering).

It excludes chat and social overlays, the unsupported-graphics warning screen, abstract `OptionsSubScreen`, and unknown/modded screens. Inventory/container surfaces are handled by the separate container mixin path, not this callback.

**Ongoing boundary:** the current menu allowlist is deliberately selected, not universal. New candidates require exact 26.3 class/render evidence and a semantic-safety review. Chat/social overlays, transient confirmations/progress, unknown and modded screens remain excluded.

### D. Widget styling is decorative only

The foreground callback outlines a small allowlist of visible, active, in-bounds widgets. It does not recolor labels, edit-box contents, icons, slider values, disabled controls or semantic state. This is a deliberate safety boundary. Do not replace it with a broad `AbstractWidget` tint.

## 2.1 Additional vanilla container candidates

A target-version candidate inventory is documented in [ALBUM_SYNC_CONTAINER_CANDIDATES.md](ALBUM_SYNC_CONTAINER_CANDIDATES.md). The ten listed concrete screens were subsequently source-verified against Minecraft 26.3 and added with exact class/texture allowlists and regression assertions. The 26.3 source evidence, including the Crafter base blit, is recorded in the candidate file. Smithing remains excluded because it uses a sprite-based background; Horse, Nautilus and modded screens remain deferred. Runtime Mixin application and visuals remain NOT RUN.

## 3. Settings and migration assessment

- Master Album Sync defaults OFF.
- Menu, widget, container, hotbar, chat and scoreboard toggles retain their existing defaults. The new player-list and boss-bar boxed preferences normalize missing/null legacy values to false.
- Source, intensity, opacity, custom color and album fallback are clamped/derived centrally.
- `AlbumSyncSelfTest` covers default-off behavior, opacity/intensity, source/fallback, preference persistence, legacy JSON without Album Sync, migration from old grouped scoreboard settings, selected screen/widget allowlist entries, independent container/hotbar/chat/scoreboard/player-list/boss-bar styles, and semantic black-background tinting.
- The two added preference fields are backward-compatible: old records keep `scoreboard` unchanged and default `playerList` / `bossBar` to false. No existing user settings file was modified by this work.

## 4. Test coverage gap

| Check | Current evidence | Result |
|---|---|---|
| Default-off, palette math, opacity/intensity and source fallback | `AlbumSyncSelfTest` | Automated source-level checks exist |
| Settings persistence and legacy migration | `AlbumSyncSelfTest` | Automated source-level checks exist |
| Known menu/widget/container/texture allowlist decisions | `AlbumSyncSelfTest` | Partial assertions; not exhaustive |
| Surface preference isolation | `AlbumSyncSelfTest` | Container, hotbar, chat, scoreboard, player list and boss bar tested |
| Fabric callback registration and draw order | Static source inspection only | Runtime NOT RUN |
| Each optional mixin target/injection applies on Fabric 26.3 | Static source/config inspection only | Runtime NOT RUN |
| Every vanilla container subclass is tinted exactly once | Not covered | NOT RUN |
| Player-list and boss-bar independent preferences | Separate preferences and derived style fields; per-surface self-tests | Automated source-level checks exist |
| Resource pack/shader/GUI-mod interactions | No runtime evidence | NOT RUN |
| GUI scales, resize, world/screen transitions and visual contrast | Existing global runtime checklist only | NOT RUN |
| Settings Studio Album Sync preview at narrow/wide GUI scales; all seven samples and OFF/source states | Source inspection + independent style tests | Runtime appearance NOT RUN |

## 5. Runtime acceptance matrix

Run only on the owner-authorized consolidated test JAR after planned work is complete. Until then these remain NOT RUN.

| Scenario | Setup / action | Expected result |
|---|---|---|
| Default state | Fresh settings; open title, pause and inventory | Vanilla visuals; no surface is tinted |
| Menu source matrix | Enable Album Sync; test Album Colors with artwork, missing-art fallback, Shatsu Theme, Custom Color and Vanilla | Only enabled menu/widget surfaces change; Vanilla restores original visuals |
| Menu coverage | Open each allowlisted screen; resize and change GUI scale | Background and supported widget outlines stay in bounds, legible and behind labels |
| Excluded screens | Open Chat, Social Interactions and an unrecognized mod screen | No Album Sync overlay |
| Container family | Open inventory, creative inventory, crafting, furnace variants, merchant, anvil, enchantment and other verified vanilla containers | Only supported neutral background texture regions tint; item pixels, slots, text and player model remain unchanged |
| Hotbar | Toggle hotbar only; inspect normal/offhand/selection and all item/status indicators | Background/selection change; item icons, counts, durability, health, hunger, XP and attack indicators stay vanilla |
| Chat | Toggle chat only; inspect normal/focused chat and fade | Neutral background tint retains original fade/alpha; message colors and indicators unchanged |
| HUD panels | Toggle scoreboard sidebar, player list and boss bar settings independently | Only selected panels tint; team colors, names, ping, hearts, scores and boss progress remain unchanged |
| Lifecycle | Reopen screens, change tracks, reload resources and disable Album Sync while visible | No stale style, stuck overlay, duplicate draw or crash |
| Compatibility | Test selected resource pack, shader and common inventory/HUD mods | No missing mixin crash, z-fighting, duplicate tint or semantic recoloring |

## 6. Recommended implementation order

Completed source work: independent surface settings/migration, ten exact container class/texture pairs, concrete menu-screen allowlist additions, positive/negative regression assertions, and the seven-surface Settings Studio preview. Latest exact-head Java 25 check-only CI [47527137618](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47527137618) passed at `38eec88a078879b40d2e2d530630caac7b6d8a98`. The remaining gate is real Minecraft runtime validation; mixin application, rendering, GUI scales and shader/mod compatibility remain NOT RUN.

The initial audit commit changed documentation only. The follow-up implementation now changes the Album Sync preference record, derived style, three HUD mixin consumers, settings UI and self-tests; no JAR, release state or user settings were modified. Runtime validation remains NOT RUN.


## 6. Verified additional 26.3 container backgrounds

Added nine source-verified class/texture pairs: Beacon, Brewing Stand, Cartography Table, Dispenser, Grindstone, Hopper, Loom, Shulker Box and Stonecutter. Semantic item/map/banner/recipe/error/progress overlays are separate draws and remain untouched. Crafter deferred; Smithing, Horse and Nautilus remain excluded. Evidence: [docs/ALBUM_SYNC_CONTAINER_CANDIDATES.md](ALBUM_SYNC_CONTAINER_CANDIDATES.md). Runtime remains NOT RUN.


## Crafter coverage added

Minecraft 26.3 source confirms `CrafterScreen.extractBackground` calls the exact wrapped blit once with `textures/gui/container/crafter.png`. Disabled-slot and redstone indicators use separate `blitSprite` calls, so they remain unchanged. Added the concrete mixin target, exact class/texture allowlist pair and regression assertions. Evidence: [CrafterScreen 26.3 source](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/screens/inventory/crafterscreen/) and [candidate matrix](ALBUM_SYNC_CONTAINER_CANDIDATES.md). Runtime remains NOT RUN.


## Verified additional 26.3 menu screens

Added three concrete menu screens to the strict Album Sync screen allowlist:

- `EditWorldScreen` — dedicated world edit form. Its edit box remains outside the widget outline allowlist.
- `WorldCreationGameRulesScreen` — concrete subclass of `AbstractGameRulesScreen`.
- `InWorldGameRulesScreen` — concrete in-world game-rule editor; server-provided values, loading state and validation remain untouched.

Source and safety evidence: [docs/ALBUM_SYNC_MENU_CANDIDATES.md](ALBUM_SYNC_MENU_CANDIDATES.md). The shared game-rule base extends `Screen` and renders rule content separately. The existing Fabric after-background/after-foreground callbacks are reused; no mixins, new preferences or input/geometry changes.

Explicit exclusions remain: Chat, social overlays, transient confirmation/progress screens, unknown and modded screens. Regression tests assert all three new positives and transient negatives. Runtime callback ordering and visual behavior remain NOT RUN.


### E. Additional ordinary settings screens — 2026-12-05

Added `OnlineOptionsScreen` and `FontOptionsScreen` to the exact menu allowlist. The 26.3 source confirms both are concrete `OptionsSubScreen` subclasses. Online Options uses its own options-list controls and has asynchronous friend-setting/confirmation flows; the tint adapter only styles the decorative screen background and already-allowlisted button widgets, leaving account/privacy links, values, confirmation screens and social overlays untouched. Font Options contributes Unicode-font settings; actual text/font rendering remains vanilla. `OptionsSubScreen` itself and `UnsupportedGraphicsWarningScreen` are explicitly tested as exclusions. Evidence is recorded in `ALBUM_SYNC_MENU_CANDIDATES.md`.


### F. Settings control rendering follow-up — 2026-12-05

`SearchScreen` previously drew Album Sync switch controls only for setting IDs 231–234, while IDs 235 (Player List) and 236 (Boss Bar) already had correct click handlers and ON/OFF values. Those last two controls therefore appeared as plain value buttons instead of the animated switches used by sibling surfaces. Centralized the settings-row switch classification in `SettingsStudio.toggleSetting`, extended the Album Sync range through 236, and added source-level assertions for all six surface switches plus negative checks for reset/RGB rows. This changes presentation only; persistence, defaults and click behavior are unchanged. In-game visual validation remains NOT RUN.


## 2.2 Additional ordinary menu coverage — 2026-12-05

Added two exact 26.3 concrete screens to the menu allowlist after source review:

- `CreditsAndAttributionScreen`: a normal `Screen` with a standard header/content/footer layout. The inherited decorative background is eligible; the credits roll (`WinScreen`) and link-confirmation flow are excluded.
- `com.mojang.realmsclient.RealmsMainScreen`: extends `RealmsScreen`, which extends vanilla `Screen`; its `extractRenderState` calls `super` before drawing custom content. Only the inherited screen background is tinted. Realm state lights, subscription/status colors, server metadata, custom controls and async content remain unchanged. We intentionally do not allowlist the Realms package or base class.

Regression assertions cover both positive targets and negative `WinScreen` / `DisconnectedScreen` exclusions. Evidence and exact class names are recorded in `docs/ALBUM_SYNC_MENU_CANDIDATES.md`. This remains source-level coverage only; Fabric callback behavior and visual appearance are NOT RUN in Minecraft.


## 2.3 Existing options-page allowlist audit — 2026-12-05

The eight concrete options pages below were already allowlisted; this pass added positive regression assertions for each and linked exact 26.3 source/hierarchy evidence in `docs/ALBUM_SYNC_MENU_CANDIDATES.md`:

- Accessibility, Chat Options, Language Selection, Mouse Settings, Sound Options and Video Settings.
- Controls and Key Bindings under the exact `net.minecraft.client.gui.screens.options.controls` package.

Only the existing shared decorative background and generic supported widget-outline behavior is reused. Language search/edit fields, keybinding capture list entries, audio/video settings, narrator/high-contrast controls and all underlying semantics remain vanilla. `ChatOptionsScreen` is distinct from excluded live `ChatScreen`; `VideoSettingsScreen` may open the excluded `UnsupportedGraphicsWarningScreen`. No broad `OptionsSubScreen` allowlist was added.

Automated pure allowlist tests now cover these eight entries. This does not prove the live Fabric callback or actual screen rendering; runtime remains NOT RUN.


## 5. Remaining vanilla HUD overlay boundary audit — 2026-12-05

Static review of the current 26.3 Album Sync ownership and mixin scope found no additional HUD surface that is both clearly decorative and safe to tint with the existing background-only policy. The current supported HUD surfaces remain hotbar background/selection, neutral chat fills, scoreboard sidebar fill, player-list neutral panel fill and boss-bar background sprites.

The following HUD/overlay elements are intentionally excluded from Album Sync rather than treated as missing decorative coverage:

| Surface family | Decision | Reason |
|---|---|---|
| Health, armor, food, air, mount health, experience and mount jump indicators | Exclude | Icons, fill levels and thresholds communicate gameplay state; recoloring can reduce recognition or imply altered values. |
| Crosshair, attack indicator, item-use/charge indicators and held-item overlays | Exclude | Aim, cooldown, use state and item feedback are functional indicators, not neutral panels. |
| Action bar, titles/subtitles, subtitles, overlay messages and tooltips | Exclude | Text and icons carry dynamic gameplay, accessibility or contextual meaning; no neutral background-only contract is established for the whole family. |
| Vignette, portal, pumpkin, spyglass and other camera/post effects | Exclude | These are world/camera effects rather than UI chrome; tinting risks changing visual meaning and shader compatibility. |
| Scoreboard/player-list/boss-bar semantic content | Preserve vanilla | Only the neutral panel/background is tinted; team/player colors, names, scores, boss progress and status remain unchanged. |

This is a conservative product boundary, not a claim that every listed renderer was individually traced to a 26.3 method descriptor. No new injection point, mixin target, preference or texture was added. Reopen a candidate only with exact 26.3 source evidence for a distinct neutral decorative layer and a regression test that proves semantic content is untouched.

Runtime QA remains NOT RUN: verify HUD toggles independently in a real 26.3 client, including GUI scales 1–4, resize, shader on/off, boss changes, tab-list team colors, chat fades and rapid world/screen transitions. Compilation and pure tests do not establish mixin application or visual parity.


## 6. Settings Studio narrow navigation audit — 2026-12-05

- Static geometry review found five full category labels and long nested labels competing for narrow tab widths. The existing tab geometry and hitboxes were already shared; the usability issue was label truncation, not input bounds.
- Added compact category labels and `MC UI` / `Profile` subtab labels below 320 logical pixels. Hover tips continue to expose the full names; wider panels keep the original labels.
- Automated regression checks cover compact and full label mapping. This does not establish actual font fit, tooltip placement or visual quality in Minecraft; those remain part of the GUI-scale runtime matrix.


## 7. Settings Studio row density and short-screen scrolling — 2026-12-05

- Existing settings content used a fixed 22/26 px row step. On short nested pages, a positive content strip smaller than one row produced `styleSlots() == 0`; `ScrollList.wheel()` intentionally ignores zero-visible lists, leaving the partial row unreachable by scrolling.
- Added height-adaptive 20/23/26 px row steps and a shared visible-row calculation that exposes one scrollable row for any positive content strip while retaining zero for an empty strip. Rendering, scroll bounds, and pointer hit-testing consume the same `styleSlots()` result and existing shared row/control rectangles.
- Regression coverage checks row density thresholds, nested content bounds, control containment, one-row scrolling and empty-content behavior. Actual visual readability and pointer/scroll feel still require Minecraft runtime validation.
