# Spotify Companion Research Spike — Feasibility & Compliance Report

**Date:** 2026-12-23  
**Scope:** Workstream 5 / Step 7 of `docs/SHATSU_MOD_IMPROVEMENT_PLAN.md` (Minecraft Fabric 26.3 / Java 25 client mod).  
**Status:** Research complete — **no Spotify implementation started.**

---

## 1. Executive Recommendation

**Do not build a bundled/shared-client-ID Spotify Web API integration or any cookie/DRM-extraction playback backend into Shatsu Music.**

As of **February 2026**, Spotify's official Developer Mode rules require a **Spotify Premium account**, restrict developers to **1 Client ID**, cap authorized users at **5 per Client ID**, and have removed multiple catalog/library endpoints. At the same time, the **Web Playback SDK** requires a **non-mobile Spotify Premium subscription** and forbids commercial use without prior approval.

The only sustainable, policy-compliant options for Shatsu Music are:
1. **Option A (Recommended, lowest risk):** Keep YouTube Music + offline files as Shatsu's primary playback sources, and optionally support **read-only / metadata-only Spotify import** only if users bring their own authorized developer app (BYO Client ID) or export/paste playlists — with clear documentation of Spotify's 5-user / Premium Development Mode limits.
2. **Option B (Optional companion / later):** Design a **user-authorized Spotify Connect / official player controller** strictly for users with Premium and a valid BYO Client ID using **OAuth 2.0 Authorization Code with PKCE** and HTTPS redirect URIs. Keep full-track playback inside Spotify's official player.
3. **Explicitly rejected:** `sp_dc` cookie reuse, private/undocumented endpoint scraping, DRM/stream extraction, credential extraction, or promising no-Premium playback.

---

## 2. Reference Comparison: Aurora & Rustify

> Note: Reviewed strictly as architectural references. No code, credentials, or assets were copied.

| Aspect | Aurora (`nessli420/aurora`) | Rustify (`PabloSoage/Rustify` & `new-Sinote/Rustify`) | Relevance to Shatsu Music |
|---|---|---|---|
| **Primary model** | Open-source local/server/streaming player (Apache 2.0). Merges sources into one library; plays local/owned copy first, then downloads/streams. | Native Rust core + Compose Multiplatform UI; optional self-hosted server (`rustify-server`). | Shatsu already merges YouTube Music + offline files conceptually; keep source-aware capabilities separated. |
| **Auth / login** | Unofficial integrations for streaming services (YouTube Music, SoundCloud, Apple Music, etc.); not an official Spotify Web API reference. | Desktop/server uses Spotify's sign-in window or **falls back to pasting the `sp_dc` cookie** (`PabloSoage/Rustify`). The `new-Sinote/Rustify` variant explicitly avoids credential extraction and audio interception. | **Do not adopt `sp_dc` cookie pasting.** Use only official OAuth 2.0 Authorization Code + PKCE. |
| **Playback path** | Plays local files and server streams directly; external streaming integrations are unofficial. | `PabloSoage/Rustify` optionally embeds Spotify's official web player with experimental transport control and network filtering; `new-Sinote/Rustify` keeps playback inside Spotify's official player. | Keep playback strictly inside Spotify's official player/Connect if ever added. Never intercept or decrypt audio streams. |
| **UI / design notes** | Offers 5 styles including **Liquid Glass**, unified lyrics (embedded/LRC/LRCLIB), gapless/crossfade. | Synchronized auto-scrolling lyrics (Spotify when signed in, then LRCLIB), Canvas looping videos, draggable queue. | Useful UX inspiration for Shatsu's Liquid Glass theme and lyrics/queue polish without borrowing code or unofficial endpoints. |

---

## 3. Official Spotify API & Policy Constraints (Verified 2025–2026)

### OAuth & Security (Effective Nov 27, 2025)
- **Implicit Grant flow removed.**
- **HTTP redirect URIs and `localhost` aliases removed.**
- Required flow: **Authorization Code Flow with PKCE** and **HTTPS redirect URIs** (or supported app-scheme redirects where applicable).
- Shatsu must never store client secrets in the mod JAR or log tokens/cookies.

### Development Mode Restrictions (Announced Feb 6, 2026)
- Development Mode use requires a **Spotify Premium account**.
- Limited to **1 Development Mode Client ID** per developer.
- Limited to **up to 5 authorized users** per Client ID.
- Access restricted to a smaller set of supported endpoints.
- **Implication:** A public Minecraft mod **cannot** ship a single shared Client ID for all players under Development Mode.

### Web API Endpoint Removals & Replacements (Feb 2026 Changelog)
Removed endpoints relevant to music-player features:
- `GET /artists/{id}/top-tracks` (Artist's Top Tracks)
- `GET /browse/new-releases`, `GET /browse/categories`, `GET /browse/categories/{id}`
- `GET /albums`, `GET /artists`, `GET /tracks` (batch metadata endpoints)
- `GET /users/{id}` and `GET /users/{id}/playlists`
- `POST /users/{user_id}/playlists` → replaced by `POST /me/playlists`
- `PUT/DELETE /me/{tracks,albums,shows,episodes,audiobooks}` → replaced by unified **`PUT /me/library`**, **`DELETE /me/library`**, and **`GET /me/library/contains`**

### Playback Licensing (Web Playback SDK)
- **Requires Spotify Premium** (mobile-only Premium plans are excluded).
- Requires encrypted-media / autoplay support inside browser/iframe contexts.
- Cannot be used in commercial projects without Spotify's prior written approval.
- Subject to Spotify Developer Terms of Use and Developer Policy.

---

## 4. Proposed Architecture (If Authorized Later)

Treat **account/library metadata** and **full-track playback** as strictly separate capabilities:

1. **Auth layer (BYO Client ID only):**
   - Optional user-supplied Client ID in local config (never committed, never exported in theme/profile JSON).
   - OAuth 2.0 Authorization Code + PKCE with HTTPS redirect handling.
   - Tokens stored locally with minimal scopes and explicit disconnect/clear action.
2. **Metadata & library layer (new unified endpoints only):**
   - Use `GET /me/library/contains`, `PUT /me/library`, `DELETE /me/library`, and `POST /me/playlists`.
   - Do not depend on removed batch endpoints (`/tracks`, `/albums`, `/artists`) or browse/new-releases endpoints.
   - Bounded in-memory/disk cache off the render thread with clean fallback when unauthorized or rate-limited.
3. **Playback layer (strictly separated):**
   - Display clear capability status: **Metadata/Library Only** vs. **Premium Playback Available**.
   - Never extract DRM-protected audio, bypass subscription checks, or promise no-Premium playback.
   - If playback is ever implemented, delegate exclusively to an official Spotify Connect target or official Web Playback SDK session (Premium required).

---

## 5. Sources
- Spotify for Developers — *Web Playback SDK*: `https://developer.spotify.com/business/documentation/web-playback-sdk`
- Spotify for Developers — *Reminder: OAuth Migration - 27 November 2025*: `https://developer.spotify.com/blog/2025-10-14-reminder-oauth-migration-27-nov-2025`
- Spotify for Developers — *Update on Developer Access and Platform Security (Feb 6, 2026)*: `https://developer.spotify.com/blog/2026-02-06-update-on-developer-access-and-platform-security`
- Spotify for Developers — *Web API Changelog (February 2026)*: `https://developer.spotify.com/personal/documentation/web-api/references/changes/february-2026`
- Aurora Music Player: `https://github.com/nessli420/aurora`
- Rustify (`PabloSoage/Rustify`): `https://github.com/PabloSoage/Rustify`
- Rustify (`new-Sinote/Rustify`): `https://github.com/new-Sinote/Rustify`
