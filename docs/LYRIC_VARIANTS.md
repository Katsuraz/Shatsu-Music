# Local lyric translations and romanization

Shatsu supports user-supplied timed LRC files, not an automatic translation service.

1. Open the Lyrics tab and use Edit LRC to find the song's recording ID (select a variant first to see its filename).
2. Place a UTF-8 timed LRC in `config/shatsu_music/lyrics/`:
   - YouTube Music: `VIDEO_ID.translation.lrc` or `VIDEO_ID.romanized.lrc`.
   - Offline audio: `local-SONG_UUID.translation.lrc` or `local-SONG_UUID.romanized.lrc`.
3. Use Lyrics tab's variant button (wide menu) or HUD editor > Behavior > Lyrics language to select Original, Translation or Romanized. Retry or switch modes to reload.
4. Use the exact line timestamps from the original recording. Missing or ambiguous lines fall back to original text; instrumental gaps remain blank. The original editor never modifies these separate sidecars.

Example (original text and alternate text are illustrative):
```
[00:01.000]Translated line one
[00:05.500]Translated line two
```

Enhanced LRC word markers can be supplied for a variant. Without those markers, its karaoke progress is estimated. Original timings and lyrics are preserved. These files are private/local and are not uploaded.
