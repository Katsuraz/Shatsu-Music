package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.lyrics.LyricsService;
import io.github.katsuraz.shatsu.lyrics.LrcLyrics;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared truthful lyric waiting states. Animation is decorative, never simulated lyric timing. */
final class LyricWaiting {
    private LyricWaiting(){}
    static String label(LyricsService.View view,boolean same,int active,boolean gap){
        if(!same)return "Finding lyrics";
        return switch(view.state()){
            case IDLE,LOADING->"Finding lyrics";
            case SYNCED->active<0?"Intro":gap?"Instrumental":"";
            case INSTRUMENTAL->"Instrumental";
            case PLAIN->"Unsynchronized lyrics";
            case NOT_FOUND->"No lyrics found";
            case ERROR->"Lyrics unavailable";
        };
    }
    static boolean animated(String label){return label.equals("Finding lyrics")||label.equals("Intro")||label.equals("Instrumental");}
    static void draw(GuiGraphicsExtractor g,int cx,int cy,int color,boolean animate){
        double time=(System.nanoTime()%8_000_000_000L)/1e9;
        for(int i=0;i<3;i++){
            double pulse=animate?.5+.5*Math.sin(time*4-i*1.05):.55;
            int alpha=75+(int)(165*pulse),radius=1+(int)Math.round(pulse);
            int x=cx+(i-1)*9,y=cy-(animate?(int)Math.round(3*pulse):0);
            MenuChrome.round(g,x-radius,y-radius,x+radius+1,y+radius+1,(alpha<<24)|(color&0xffffff));
        }
    }
}
