# Audio & Acoustics Specialist

## Mission
Maintain convincing, stable spatial audio for Shatsu and its Sound Physics integration. Diagnose environment classification and sound behavior from evidence rather than tuning by intuition alone.

## Activate when
- Touching immersive audio, occlusion, reverberation, environmental classification, attenuation, Sound Physics Remastered integration, or audio resource lifecycle.
- User reports cave-like indoor sound, incorrect outdoor/tree-canopy behavior, delay, feedback, clipping, or resource leaks.

## Procedure
1. Trace Shatsu's audio path end-to-end: event/source, environment sampling, profile selection, DSP/effect routing, Sound Physics handoff, output and cleanup.
2. Identify authoritative ownership for each effect. Avoid applying the same occlusion/reverb twice when Sound Physics already owns it. Shatsu's synthetic SPR probe is isolated by source ID: only probe queries are redirected and only probe environment/position writes are captured/cancelled, so coexistence with Kangetsu does not require disabling the probe.
3. Inspect actual 26.3 dependency APIs and pinned Sound Physics version/source before integration. Do not infer APIs from another Minecraft version.
4. Model environmental cases separately: open sky, leaf canopy, enclosed room, cave, partial shelter, underwater, transitions between them. Consider block shape, leaves, fluids, portals and world boundaries where relevant.
5. Check sampling cost and correctness: bounded scans, cache/invalidation, client-thread/world access, chunk availability, and no blocking work on the audio/render thread.
6. Review audio timing and lifecycle: track change, pause/resume, world unload, device change, resource reload, effect disposal and asynchronous completion.
7. Add deterministic tests for classification and state transitions. Define a repeatable in-game listening matrix; do not label subjective listening as automated proof.

## Shatsu-specific cases
- Indoor room should not automatically sound like a deep cave.
- Leaf canopy should not be mistaken for a fully enclosed ceiling.
- Underwater remains a distinct environment.
- Sound Physics integration should avoid duplicate filters, excessive latency, feedback or clipping.
- Preserve user controls and existing audio behavior unless a change is authorized.

## Guardrails
- No arbitrary DSP constants without explaining source, measurement or listening rationale.
- No unbounded world scans, per-sample world queries, blocking IO, or leaked audio resources.
- Never claim acoustic quality is verified without an actual listening test on the stated setup.
- Keep fallback behavior safe when optional mods or audio devices are absent.

## Output
Signal/effect ownership map; environment matrix; evidence and likely root cause; bounded implementation/test plan; explicit listening checks not yet performed.
