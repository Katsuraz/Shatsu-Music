# Beta 2.0 addendum: Shatsu Menu Style for Minecraft UI (2026-12-02)

Owner reported (runtime, 26.3, large mod pack): Album Sync works but only tints colors; no redesign. Owner wants an option that makes the Minecraft UI look like Shatsu's own menu.

Scope (Batch C, under Album Sync; opt-in, off by default, no duplicate settings system):
- New Album Sync setting `Minecraft UI style`: Tint only (current behavior) / Shatsu Menu Style / Vanilla.
- Shatsu Menu Style draws Shatsu-like rounded translucent panels, buttons and borders using existing MenuChrome/MenuLook semantic roles and contrast-safe text. Vanilla layout, hitboxes, text and focus are never changed.
- Staged order: (1) pause + options screens; (2) hotbar, chat, scoreboard panels; (3) containers last, only if slot alignment is verified. Per-surface switches, intensity and opacity still apply.
- Hooks keep `require=0`; add one log line per hook that applies so conflicts (ImmediatelyFast, OptiGUI, Puzzle, BetterMountHUD, Polytone) are visible.

Persistence: the new style setting must be added to SettingsStore with a default that preserves current behavior and profile import/export validation. Tests first where feasible. No runtime claim without in-game evidence; CI is check-only, no JAR until the owner requests the consolidated test JAR.
