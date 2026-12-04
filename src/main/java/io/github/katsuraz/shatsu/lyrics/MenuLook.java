package io.github.katsuraz.shatsu.lyrics;
import io.github.katsuraz.shatsu.artwork.AlbumPalette;
import io.github.katsuraz.shatsu.artwork.Artwork;
/** Transient shared menu/HUD appearance. Client thread only. */
public final class MenuLook {
    private AlbumPalette target;
    private int bg=0xff201c2b,end=bg,accent=0xffb89be6,body=0xfff6effb,highlight=0xffb89be6,progress=0xffb89be6;
    private long last;
    public void update(LyricDisplay d,String art,AlbumPalette palette,int artworkAccent,long now){
        update(d,art,palette,artworkAccent,now,d.atmosphere().albumTheme());}
    public void update(LyricDisplay d,String art,AlbumPalette palette,int artworkAccent,long now,boolean albumEnabled){
        var p=d.atmosphere();
        double dt=last==0?0:Math.min(.12,Math.max(0,(now-last)/1e9));last=now;
        float blend=!d.animate()||d.extras().budget().reduced()||dt==0?1:(float)(1-Math.exp(-d.animationDelta(dt)*7));
        if(!albumEnabled||art==null||art.isBlank())target=null;
        else if(palette!=null){target=palette;}
        // A manual theme or missing-art fallback is authoritative immediately.
        // Only valid album palettes interpolate; disabling Album Colors must not leave stale colors.
        if(target==null){bg=d.themeBackground();end=p.gradientEnd();accent=d.themeAccent(artworkAccent);body=0xfff6effb;highlight=accent;progress=end;return;}
        bg=ease(bg,target.background(),blend);end=ease(end,target.end(),blend);
        accent=ease(accent,target.accent(),blend);body=ease(body,target.lyric(),blend);highlight=ease(highlight,target.highlight(),blend);progress=ease(progress,target.progress(),blend);
    }
    private static int ease(int from,int to,float blend){int result=0xff000000;for(int shift=0;shift<=16;shift+=8){int a=from>>shift&255,b=to>>shift&255;int next=Math.round(a+(b-a)*blend);if(Math.abs(a-b)<=4)next=b;result|=next<<shift;}return result;}
    public boolean album(){return target!=null;}
    public AlbumPalette palette(){return target;}
    public int background(){return bg;}public int end(){return end;}public int accent(){return accent;}
    public int body(){return body;}public int highlight(){return highlight;}public int progress(){return progress;}
    public int text(LyricDisplay d,int color){var p=d.atmosphere();if(album())return AlbumPalette.ink(color,accent,bg,end);return p.adaptiveColor()?Atmosphere.contrast(p.textColor()!=0?p.textColor():Artwork.mix(color,accent,.35f),bg):p.textColor()!=0?p.textColor():color;}
    public int lyric(LyricDisplay d,int slot,int opacity){return lyric(d,slot,opacity,true);}
    public int lyric(LyricDisplay d,int slot,int opacity,boolean custom){
        int color=switch(slot){case 0->album()?body:text(d,0xfff6effb);case 1->album()?Artwork.mix(body,accent,.18f):text(d,0xffd5cbdc);case 2->album()?Artwork.mix(body,bg,.22f):text(d,0xffb6adc1);case 3->album()?highlight:accent;case 6->album()?progress:accent;case 5->0xff101016;case 7->album()||d.atmosphere().gradient()?end:accent;default->text(d,0xffc2b7ce);};
        if(custom&&d.lyricStudio().customPalette())color=d.lyricStudio().color(slot,accent);
        else if(slot==0||slot==1||slot==2||slot==3||slot==7)color=LyricsFit.readable(color,bg,slot==0||slot==3?4.5:3);
        return (Math.max(0,Math.min(100,opacity))*255/100<<24)|(color&0xffffff);
    }
    public int opacity(LyricDisplay d){return d.surface()==0||d.matte()?255:Math.round(255*(1-d.atmosphere().transparency()/100f));}
}
