package io.github.katsuraz.shatsu.core;

import io.github.katsuraz.shatsu.artwork.Artwork;
import io.github.katsuraz.shatsu.lyrics.LyricsFit;

/** Semantic colors derived from the current theme, not a new stored theme. */
public record MenuStyle(int background,int accent,int text,int surface,int border) {
    public static final int GUTTER=8,RADIUS=4;
    public static MenuStyle of(int background,int accent,int preferredText){
        int bg=0xff000000|(background&0xffffff),ac=0xff000000|(accent&0xffffff);
        int ink=LyricsFit.readable(0xff000000|(preferredText&0xffffff),bg,4.5);
        return new MenuStyle(bg,ac,ink,Artwork.mix(bg,ink,.07f),Artwork.mix(bg,ink,.16f));
    }
    public int primaryText(){return text;}
    public int secondaryText(){return LyricsFit.readable(Artwork.mix(text,background,.22f),background,3.0);}
    public int mutedText(){return LyricsFit.readable(Artwork.mix(text,background,.42f),background,3.0);}
    public int accentText(){return LyricsFit.readable(accent,background,3.0);}
    public int dangerText(){return LyricsFit.readable(0xffd8aab7,background,3.0);}
    public int button(boolean selected,boolean enabled,float hover){
        float h=Float.isFinite(hover)?Math.max(0,Math.min(1,hover)):0;
        if(!enabled)return Artwork.mix(background,text,.035f);
        return Artwork.mix(surface,accent,selected?.24f+.12f*h:.065f+.14f*h);
    }
    public int buttonText(int backdrop,boolean enabled){
        return LyricsFit.readable(enabled?text:Artwork.mix(text,background,.35f),backdrop,enabled?4.5:3);
    }
}
