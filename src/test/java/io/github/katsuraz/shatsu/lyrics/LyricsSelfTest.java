package io.github.katsuraz.shatsu.lyrics;
public final class LyricsSelfTest {
    public static void main(String[] args)throws Exception{
        var l=LrcLyrics.parse("[offset:-100]\n[00:02.50]Second\n[00:01.2][00:03.000]Repeated\n[00:04.00]\n[ar:Artist]");
        if(l.size()!=4||l.get(0).atMs()!=1100||l.get(1).atMs()!=2400||l.get(2).atMs()!=2900||!l.get(3).text().isEmpty())throw new AssertionError("parse");
        if(LrcLyrics.active(l,1099)!=-1||LrcLyrics.active(l,1100)!=0||LrcLyrics.active(l,2900)!=2||LrcLyrics.active(l,9000)!=3)throw new AssertionError("seek");
        if(!LrcLyrics.estimatedPrefix("one two",java.util.List.of(new LrcLyrics.Line(0,"one two"),new LrcLyrics.Line(4000,"end")),0,2000).equals("one"))throw new AssertionError("karaoke estimate");
        if(!LyricsService.cleanTitle("Song (Official Music Video)").equals("Song")||!LyricsService.cleanArtist("Artist - Topic").equals("Artist"))throw new AssertionError("metadata normalization");
        String yaml="""
            version: '1.0'
            metadata:
              title: 'Test'
              artist: 'Artist'
              duration_ms: 10000
            lines:
              - text: 'one two'
                start_ms: 1000
                words:
                  - text: 'one '
                    start_ms: 1000
                  - text: 'two'
                    start_ms: 2500
            """;
        var timed=Lyricsfile.parse(yaml,"Test","Artist",10000);
        if(!LrcLyrics.hasWordSync(timed)||!LrcLyrics.prefix("one two",timed,0,2000).equals("one ")||!LrcLyrics.prefix("one two",timed,0,2500).equals("one two"))throw new AssertionError("real word timing");
        if(!Lyricsfile.parse(yaml,"Wrong","Artist",10000).isEmpty()||!Lyricsfile.parse(yaml.replace("1.0","2.0"),"Test","Artist",10000).isEmpty())throw new AssertionError("strict identity/version");
        var sw=LrcLyrics.sweep("one two",timed,0,1750);
        if(!sw.completed().isEmpty()||!sw.current().equals("one ")||Math.abs(sw.fraction()-.5)>.001)throw new AssertionError("word sweep");
        if(!LyricsService.artistMatches("A feat. B","A & B")||LyricsService.artistMatches("A","A & B"))throw new AssertionError("artist credit");
        if(!LyricsService.cleanTitle("Song (Live)").equals("Song (Live)"))throw new AssertionError("version retained");
        var display=new LyricDisplay();display.toggleMiniPlayer();display.toggleGlow();display.toggleNextLine();var restored=new LyricDisplay();restored.restore(display.preferences());
        if(!restored.miniPlayer()||restored.glow()||restored.nextLine())throw new AssertionError("appearance persistence");
        display.cycleMiniCorner();display.cycleMiniSize();display.cycleMiniOpacity();display.cycleFinish();display.cycleMotion();restored.restore(display.preferences());
        if(restored.miniX(400,100)!=292||restored.miniWidth(400)!=116||restored.miniAlpha()!=112||restored.surface()!=5||!restored.finishName().equals("Silver Gloss")||!restored.glossy()||restored.animate())throw new AssertionError("mini and motion settings");
        var motion=new LyricMotion();Object source=new Object();
        if(motion.update(source,10,100,9,.016,true)!=6)throw new AssertionError("initial position");
        double moving=motion.update(source,11,100,9,.016,true);
        if(moving<=6||moving>=7)throw new AssertionError("smooth follow");
        if(motion.update(source,40,100,9,.016,true)!=36)throw new AssertionError("seek snap");
        if(!LyricsService.artistMatches("A & B","B feat. A")||LyricsService.artistMatches("A & B","B & C"))throw new AssertionError("collaborator identity");
        var gap=java.util.List.of(new LrcLyrics.Line(0,"verse"),new LrcLyrics.Line(25000,"next"));
        if(LrcLyrics.instrumentalGap(gap,0,5000)||!LrcLyrics.instrumentalGap(gap,0,15000)||LrcLyrics.instrumentalGap(gap,1,25000))throw new AssertionError("instrumental gap");
        var enhanced=LrcLyrics.parse("[00:01.000]<00:01.000>one <00:02.500>two<00:04.000>");
        if(enhanced.size()!=1||!enhanced.getFirst().text().equals("one two")||enhanced.getFirst().words().size()!=2||enhanced.getFirst().words().getLast().endMs()!=4000)throw new AssertionError("Enhanced LRC word times");
        if(!LrcLyrics.parse(LrcLyrics.formatLine(enhanced.getFirst())).equals(enhanced))throw new AssertionError("Enhanced LRC editor roundtrip");
        var repeat=LrcLyrics.parse("[offset:100]\n[00:01.000][00:05.000]<00:01.000>one <00:02.000>two");
        if(repeat.get(1).words().getFirst().atMs()!=5100||repeat.get(1).words().getLast().atMs()!=6100)throw new AssertionError("Repeated enhanced line offset");
        if(LrcLyrics.hasWordSync(LrcLyrics.parse("[00:01.000]<00:02.000>one <00:01.000>two")))throw new AssertionError("Reject reversed word timestamps");
        if(!LyricsService.cleanTitle("Song (Live) (Official Audio) [Lyrics]").equals("Song (Live)"))throw new AssertionError("Keep recording identity while removing stacked decoration");
        var dir=java.nio.file.Files.createTempDirectory("shatsu-lyrics-test");var local=dir.resolve("lyrics");var track=new io.github.katsuraz.shatsu.core.PlaybackModel.Track("youtube_music","abcdefghijk","Test","Artist",10000);
        try{
            try(var svc=new LyricsService(local)){for(int i=0;i<200&&!svc.setOffset(track,500);i++)Thread.sleep(10);if(!svc.setOffset(track,500))throw new AssertionError("Offset store ready");if(!svc.saveCustom(track,LrcLyrics.formatLine(enhanced.getFirst())).get(3,java.util.concurrent.TimeUnit.SECONDS))throw new AssertionError("Save local override");if(svc.saveCustom(track,"bad").get())throw new AssertionError("Reject invalid override");}
            if(!java.nio.file.Files.readString(local.resolve("abcdefghijk.lrc")).equals(LrcLyrics.formatLine(enhanced.getFirst())))throw new AssertionError("Existing lyric file preserved");
            try(var svc=new LyricsService(local)){var snap=new io.github.katsuraz.shatsu.core.PlaybackModel.Snapshot(1,1,track,"one",io.github.katsuraz.shatsu.core.PlaybackModel.Status.PLAYING,1000,70,0,java.util.List.of(),"",java.util.Set.of(),0);for(int i=0;i<200&&svc.view().state()!=LyricsService.State.SYNCED;i++){svc.observe(snap);Thread.sleep(10);}if(svc.view().state()!=LyricsService.State.SYNCED||svc.offset(0)!=500)throw new AssertionError("Persistent per-song offset and local override");if(!svc.setOffset(track,null)||svc.offset(42)!=42)throw new AssertionError("Reset to global offset");
                var jitter=new io.github.katsuraz.shatsu.core.PlaybackModel.Track("youtube_music","abcdefghijk","Test (Official Audio)","Artist - Topic",10900);
                var changed=new io.github.katsuraz.shatsu.core.PlaybackModel.Track("youtube_music","abcdefghijk","Test (Live)","Artist",10900);
                if(!LyricsService.sameRecording(track,jitter)||LyricsService.sameRecording(track,changed))throw new AssertionError("Stable recording identity");
                var stable=svc.view();
                svc.observe(new io.github.katsuraz.shatsu.core.PlaybackModel.Snapshot(1,2,jitter,"one",io.github.katsuraz.shatsu.core.PlaybackModel.Status.BUFFERING,1000,70,0,java.util.List.of(),"",java.util.Set.of(),0));
                if(svc.view()!=stable)throw new AssertionError("Duration jitter and buffering should not replace lyrics");
                svc.retry();svc.observe(snap);if(svc.view().state()!=LyricsService.State.SYNCED)throw new AssertionError("Verified lyrics remain during refresh");
                svc.observe(null);if(svc.view().state()!=LyricsService.State.IDLE)throw new AssertionError("Clear stopped session");}
        }finally{try(var files=java.nio.file.Files.walk(dir)){for(var file:files.sorted(java.util.Comparator.reverseOrder()).toList())java.nio.file.Files.deleteIfExists(file);}}
        var wordPause=new LrcLyrics.Line(1000,"one two",java.util.List.of(new LrcLyrics.Word(1000,1400,"one "),new LrcLyrics.Word(1900,2500,"two")));
        if(!LrcLyrics.parse(LrcLyrics.formatLine(wordPause)).equals(java.util.List.of(wordPause)))throw new AssertionError("Explicit word pause roundtrip");
        var between=LrcLyrics.sweep(wordPause.text(),java.util.List.of(wordPause),0,1600);if(!between.completed().equals("one ")||!between.current().isEmpty())throw new AssertionError("Karaoke pause");
        var originals=java.util.List.of(new LrcLyrics.Line(1000,"one"),new LrcLyrics.Line(3000,"two"),new LrcLyrics.Line(5000,""));
        var variants=LrcLyrics.parse("[00:01.000]uno\n[00:05.000]ignored\n[00:06.000]unmatched");
        var aligned=LyricVariants.align(originals,variants);
        if(aligned.size()!=3||!aligned.getFirst().text().equals("uno")||!aligned.get(1).equals(originals.get(1))||!aligned.getLast().text().isEmpty()||!originals.getFirst().text().equals("one"))throw new AssertionError("Safe partial translation alignment");
        if(!LyricVariants.align(originals,LrcLyrics.parse("[00:01.000]uno\n[00:01.000]duplicate")).isEmpty())throw new AssertionError("Ambiguous variant timestamp");
        if(!LyricVariants.filename("youtube_music:abcdefghijk",LyricVariants.Kind.TRANSLATION).equals("abcdefghijk.translation.lrc")||!LyricVariants.filename("youtube_music:../bad",LyricVariants.Kind.ROMANIZED).isEmpty())throw new AssertionError("Safe sidecar name");
        display.lyricsBox().cycleVariant();restored.restore(display.preferences());if(restored.lyricsBox().variant()!=1)throw new AssertionError("Variant mode persistence");
        var sidecarDir=java.nio.file.Files.createTempDirectory("shatsu-variants-test");try{
            java.nio.file.Files.writeString(sidecarDir.resolve("abcdefghijk.translation.lrc"),"[00:01.000]uno");
            var original=new LyricsService.View("youtube_music:abcdefghijk",LyricsService.State.SYNCED,originals,java.util.List.of(),"Original");
            try(var loader=new LyricVariants(sidecarDir)){loader.observe(original);for(int i=0;i<200&&loader.display(original,1)==original;i++)Thread.sleep(10);
                if(!loader.display(original,1).lines().getFirst().text().equals("uno")||loader.display(original,0)!=original||loader.display(original,2)!=original)throw new AssertionError("Asynchronous variant and original fallback");
                var other=new LyricsService.View("youtube_music:12345678901",LyricsService.State.SYNCED,originals,java.util.List.of(),"Other");loader.observe(other);if(loader.display(other,1)!=other)throw new AssertionError("No stale translation");
            }
        }finally{try(var files=java.nio.file.Files.walk(sidecarDir)){for(var file:files.sorted(java.util.Comparator.reverseOrder()).toList())java.nio.file.Files.deleteIfExists(file);}}
        System.out.println("Shatsu lyrics self-test passed");
    }
}
