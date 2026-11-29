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
        System.out.println("Shatsu lyrics self-test passed");
    }
}
