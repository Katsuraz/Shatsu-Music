# Album Sync coverage audit — Beta 2.0

**Branch:** `beta-1.6.9`  
**Source head audited:** `9a5110827c24ebc7bd8658cf952e1854d14271c8`  
**Audit roles applied:** Minecraft UI & Rendering; Minecraft Runtime QA; Fabric Mixin Compatibility (static review of the existing optional mixin configuration).  
**Method:** source, registration, preference and self-test review. No Minecraft client was launched; all runtime scenarios below remain NOT RUN.

## Executive result

Album Sync is safely opt-in by default and already preserves important vanilla semantics, but its current coverage is a set of selected surfaces, not a complete Minecraft-wide skin. The most material gaps are:

1. The `scoreboard` preference is also used by player-list and boss-bar backgrounds. The UI exposes only “Scoreboard backgrounds”, so the user cannot independently select these three surfaces.
2. The container mixin targets several abstract/base vanilla screen classes, but the runtime class-name allowlist in `AlbumSync.container(String)` includes only ten exact class names. Vanilla subclasses not in that set are skipped even if their texture is on the supported texture list.
3. Automated tests exercise palette math, settings persistence, allowlist examples, and helper classification, but do not prove Fabric callbacks register on the intended live screens or that any mixin injection actually applies.
4. The menu callback allowlist covers common title/world/multiplayer/pause/options screens, not every vanilla screen or overlay. Unknown and modded screens intentionally remain vanilla.

## 1. Current surface coverage

| Surface | Integration | Preference gate | Current behavior / limit |
|---|---|---|---|
| Title, death, select/create world, multiplayer, pause, options and selected options pages | Fabric `ScreenEvents.AFTER_INIT`, background and foreground callbacks | Master + Menus / Widgets | Exact class-name allowlist. Background tint and supported widget outlines only. |
| Resource/data-pack selection and skin customization | Same Fabric callbacks | Master + Menus / Widgets | Explicitly added to allowlist and self-test. |
| Other vanilla and modded screens | None unless exact class is allowlisted | None | Deliberately vanilla. No generic all-screen tint. |
| Buttons, cycle buttons, option sliders, option-list widgets and checkboxes | Foreground widget outline | Master + Widgets | Exact widget-class allowlist; only visible, active, in-bounds widgets are drawn. Edit boxes and unknown widgets are not outlined. |
| Inventory, creative inventory, generic container, crafting, furnace-family, merchant, item-combiner and enchantment screen background textures | Optional `AlbumContainerMixin` wrapping selected background blits | Master + Containers | Also gated by exact runtime class name and exact supported texture identifier. The class gate is narrower than the mixin target list. |
| Hotbar background and selection frame | Optional `AlbumHudMixin` | Master + Hotbar | Background fill and selection outline only. Item icons, counts, durability and other status sprites are not tinted. |
| Chat background | Optional `AlbumChatMixin` | Master + Chat | Only neutral black fills are tinted; original alpha is retained. |
| Scoreboard sidebar background | Optional `AlbumHudMixin` | Master + Scoreboard | Neutral black fill only. |
| Player-list background | Optional `AlbumPlayerListMixin` | Master + Scoreboard (shared) | Neutral black fill only; no independent player-list toggle. |
| Boss-bar background | Optional `AlbumBossBarMixin` | Master + Scoreboard (shared) | Background sprite only; boss progress remains vanilla. No independent boss-bar toggle. |
| Unknown/custom GUI, social overlay and chat screen | No integration | None | Explicit exclusions; remain vanilla. |

## 2. Confirmed issues and decisions

### A. Scoreboard toggle combines three distinct surfaces

Evidence:
- `AlbumSync.Style` has one `scoreboard` color.
- `AlbumHudMixin` uses it for the sidebar.
- `AlbumPlayerListMixin` uses it for the player list.
- `AlbumBossBarMixin` uses it for boss-bar backgrounds.
- Settings item 234 is labeled “Scoreboard backgrounds”.

This is a UI/ownership mismatch, not a rendering crash. The current shared toggle may be intentional as a grouped “HUD panels” option, but its label is misleading and it prevents independent control.

**Recommended change:** decide on separate Player List and Boss Bar toggles (or explicitly rename the existing setting to “HUD panels” and keep the grouped behavior). If independent controls are chosen, add preference fields with safe-off migration defaults, derived style fields, settings controls and isolated regression assertions together. Do not silently change old saved preferences or make a previously-off surface appear.

### B. Container mixin targets exceed the runtime allowlist

Evidence:
- `AlbumContainerMixin` is mixed into base/abstract classes including `AbstractFurnaceScreen` and `ItemCombinerScreen`, plus several concrete classes.
- The handler calls `AlbumSync.container(getClass().getName())`.
- `AlbumSync.container(String)` accepts only ten exact names: Inventory, CreativeModeInventory, Container, Crafting, Furnace, BlastFurnace, Smoker, Merchant, Anvil and Enchantment.
- Texture matching is a separate exact allowlist.

As a result, the mixin may be present on a base class but still skip subclass instances whose concrete class name is not listed. The current test confirms only Inventory and CreativeModeInventory as supported and tests unknown names are excluded; it does not cover the full vanilla container family.

**Recommended change:** inspect the exact 26.3 class hierarchy and texture draw sites before extending the class allowlist. Prefer a verified assignability/type predicate or a precise set of concrete screen classes, not package-wide matching. Keep unsupported/modded containers excluded. Add positive and negative assertions for each verified concrete screen and its background texture.

### C. Menu allowlist is intentionally incomplete

Current exact allowlist includes:
- Title and death.
- Select/Create World and Join Multiplayer.
- Pause and Options.
- Video, Sound, Accessibility, Chat, Language, Mouse, Controls and Key Binds.
- Pack Selection and Skin Customization.

It excludes chat and social overlays and unknown/modded screens. Inventory/container surfaces are handled by the separate container mixin path, not this callback.

**Recommended change:** make a target-version inventory of additional ordinary vanilla screens the owner expects to theme, then verify each class exists in the exact 26.3 runtime/mappings and has a safe background/foreground callback lifecycle. Candidate classes must not be added from memory or class-name guesses. Preserve explicit exclusions for transient editors, chat/social overlays, and screens where tinting would obscure gameplay or editing semantics unless the owner explicitly wants them included.

### D. Widget styling is decorative only

The foreground callback outlines a small allowlist of visible, active, in-bounds widgets. It does not recolor labels, edit-box contents, icons, slider values, disabled controls or semantic state. This is a deliberate safety boundary. Do not replace it with a broad `AbstractWidget` tint.

## 3. Settings and migration assessment

- Master Album Sync defaults OFF.
- Menu, widget, container, hotbar, chat and scoreboard toggles default to the existing safe values; the four newer surface preferences are explicitly false in the compatibility constructor.
- Source, intensity, opacity, custom color and album fallback are clamped/derived centrally.
- `AlbumSyncSelfTest` covers default-off behavior, opacity/intensity, source/fallback, preference persistence, legacy JSON without Album Sync, selected screen/widget allowlist entries, independent container/hotbar/chat/scoreboard styles, and semantic black-background tinting.
- No new preference IDs or schema changes were made by this audit.

## 4. Test coverage gap

| Check | Current evidence | Result |
|---|---|---|
| Default-off, palette math, opacity/intensity and source fallback | `AlbumSyncSelfTest` | Automated source-level checks exist |
| Settings persistence and legacy migration | `AlbumSyncSelfTest` | Automated source-level checks exist |
| Known menu/widget/container/texture allowlist decisions | `AlbumSyncSelfTest` | Partial assertions; not exhaustive |
| Surface preference isolation | `AlbumSyncSelfTest` | Container, hotbar, chat and grouped scoreboard tested |
| Fabric callback registration and draw order | Static source inspection only | Runtime NOT RUN |
| Each optional mixin target/injection applies on Fabric 26.3 | Static source/config inspection only | Runtime NOT RUN |
| Every vanilla container subclass is tinted exactly once | Not covered | NOT RUN |
| Player-list and boss-bar independent preferences | Not supported | Gap confirmed |
| Resource pack/shader/GUI-mod interactions | No runtime evidence | NOT RUN |
| GUI scales, resize, world/screen transitions and visual contrast | Existing global runtime checklist only | NOT RUN |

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
| HUD panels | Toggle scoreboard-related settings; show sidebar, player list and boss bar separately | Only selected panels tint; team colors, names, ping, hearts, scores and boss progress unchanged |
| Lifecycle | Reopen screens, change tracks, reload resources and disable Album Sync while visible | No stale style, stuck overlay, duplicate draw or crash |
| Compatibility | Test selected resource pack, shader and common inventory/HUD mods | No missing mixin crash, z-fighting, duplicate tint or semantic recoloring |

## 6. Recommended implementation order

1. Resolve the grouped Scoreboard / Player List / Boss Bar setting semantics and add safe migration tests.
2. Verify the complete 26.3 vanilla container class hierarchy and exact texture draw sites; then align the runtime allowlist with actual mixin targets.
3. Build an evidence-backed menu-screen coverage inventory from exact 26.3 classes; add only owner-relevant screens with safe rendering phases.
4. Extend pure self-tests for every verified surface, supported concrete screen and intentional exclusion.
5. Run exact-head Java 25 check-only CI. Keep the runtime matrix marked NOT RUN until an actual Minecraft session is available.

No source/runtime code, defaults, preference schema, dependencies, mixin targets, JARs, release state or user settings were changed during this audit.
