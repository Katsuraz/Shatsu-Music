package io.github.katsuraz.shatsu.lyrics;
public final class LyricsSelfTest {
    public static void main(String[] args){
        var l=LrcLyrics.parse("[offset:-100]\n[00:02.50]Second\n[00:01.2][00:03.000]Repeated\n[00:04.00]\n[ar:Artist]");
        if(l.size()!=4||l.get(0).atMs()!=1100||l.get(1).atMs()!=2400||l.get(2).atMs()!=2900||!l.get(3).text().isEmpty())throw new AssertionError("parse");
        if(LrcLyrics.active(l,1099)!=-1||LrcLyrics.active(l,1100)!=0||LrcLyrics.active(l,2900)!=2||LrcLyrics.active(l,9000)!=3)throw new AssertionError("seek");
        if(!LrcLyrics.estimatedPrefix("one two",java.util.List.of(new LrcLyrics.Line(0,"one two"),new LrcLyrics.Line(4000,"end")),0,2000).equals("one"))throw new AssertionError("karaoke estimate");
        if(!LyricsService.cleanTitle("Song (Official Music Video)").equals("Song")||!LyricsService.cleanArtist("Artist - Topic").equals("Artist"))throw new AssertionError("metadata normalization");
        System.out.println("Shatsu lyrics self-test passed");
    }
}
