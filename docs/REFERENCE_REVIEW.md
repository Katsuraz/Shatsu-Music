# Reference review — initial pass

## Kangetsu v29
The supplied JAR declares ARR in fabric.mod.json. Treat it as a behavioral reference; do not copy its implementation or assets without explicit applicable permission. Archive inspection confirms separate transport, startup gate, queue bridge, playback control, filtering and physics components. Prior session logs demonstrate the need to distinguish submitted commands from observed playback; queue row selection must preserve exact occurrences; browser startup readiness is separate from native initialization. A fallback on temporary metadata loss must not clear lyrics prematurely.

## uBlock Origin Lite
The supplied archive manifest declares MV3, version 2026.1124.1811, minimum Chrome 122, module service worker /js/background.js, and 56 declarative rule resources. It requests all-host access and scripting/storage-related permissions. Treat it as optional and require user consent, safe extraction, native runtime verification and licensing review before redistribution. Archive inspection does not prove MCEF runtime compatibility.

## Current decision
Start with an independent provider-neutral state reducer and deterministic tests. No reference binaries or code copied. Browser and Spotify adapters are not implemented. Sound Physics bridge API and MCEF runtime compatibility still require investigation.
