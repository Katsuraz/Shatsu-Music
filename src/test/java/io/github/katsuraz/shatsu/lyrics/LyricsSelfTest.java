package io.github.katsuraz.shatsu.lyrics;
public final class LyricsSelfTest {
    public static void main(String[] args){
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
        if(restored.miniX(400,100)!=292||restored.miniWidth(400)!=116||restored.miniAlpha()!=112||!restored.matte()||restored.animate())throw new AssertionError("mini and motion settings");
        var motion=new LyricMotion();Object source=new Object();
        if(motion.update(source,10,100,9,.016,true)!=6)throw new AssertionError("initial position");
        double moving=motion.update(source,11,100,9,.016,true);
        if(moving<=6||moving>=7)throw new AssertionError("smooth follow");
        if(motion.update(source,40,100,9,.016,true)!=36)throw new AssertionError("seek snap");
        if(!LyricsService.artistMatches("A & B","B feat. A")||LyricsService.artistMatches("A & B","B & C"))throw new AssertionError("collaborator identity");
        var gap=java.util.List.of(new LrcLyrics.Line(0,"verse"),new LrcLyrics.Line(25000,"next"));
        if(LrcLyrics.instrumentalGap(gap,0,5000)||!LrcLyrics.instrumentalGap(gap,0,15000)||LrcLyrics.instrumentalGap(gap,1,25000))throw new AssertionError("instrumental gap");
        System.out.println("Shatsu lyrics self-test passed");
    }
}
