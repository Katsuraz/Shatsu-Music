package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.PlaybackModel.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Single-track HUD texture lifecycle, independent of the native menu cache. */
final class HudCover implements AutoCloseable {
    private final ArtworkTextures textures;
    private final Minecraft mc;
    private String url="";
    private boolean loaded;
    private long readyAt;
    HudCover(Minecraft mc){this.mc=mc;this.textures=new ArtworkTextures(mc,4,1);}
    String prepare(Track track){if(track==null){if(!url.isEmpty()){textures.clear();url="";loaded=false;readyAt=0;}return url;}
        String next=track.artworkUrl();
        if(next.isEmpty()&&"youtube_music".equals(track.providerId())&&track.id().matches("[A-Za-z0-9_-]{11}"))next="https://i.ytimg.com/vi/"+track.id()+"/hqdefault.jpg";
        if(!next.equals(url)){textures.clear();url=next;loaded=false;readyAt=0;}
        textures.requestCover(url);return url;
    }
    io.github.katsuraz.shatsu.artwork.AlbumPalette palette(){return textures.palette(url);}
    boolean background(GuiGraphicsExtractor g,int x,int y,int r,int b,int alpha){return textures.drawBlur(g,url,x,y,r,b,alpha);}
    int accent(){return textures.accent(url);}
    void draw(GuiGraphicsExtractor g,Track track,int x,int y,int size,boolean animate,int background){
        prepare(track);boolean ready=textures.draw(g,url,x,y,size);
        if(!ready){g.fill(x,y,x+size,y+size,0xff30283d);int mid=x+size/2,cy=y+size/2;g.fill(mid-3,cy-2,mid-1,cy+3,0xffede5f6);g.fill(mid,cy-4,mid+2,cy+3,0xffede5f6);g.fill(mid+3,cy,mid+5,cy+3,0xffede5f6);loaded=false;return;}
        long now=System.nanoTime();if(!loaded){loaded=true;readyAt=now;}
        int alpha=animate?(int)(170*Math.max(0,1-(now-readyAt)/220_000_000.0)):0;
        if(alpha>0)g.fill(x,y,x+size,y+size,(alpha<<24)|(background&0xffffff));
    }
    @Override public void close(){textures.close();}
}
