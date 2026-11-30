package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.ContextPlaylists;
import io.github.katsuraz.shatsu.core.ScrollList;
import io.github.katsuraz.shatsu.library.MusicLibrary;
import io.github.katsuraz.shatsu.artwork.Artwork;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.*;
final class ContextPlaylistScreen extends AuxiliaryScreen {
    private final ScreenMotion entrance;private final ContextPlaylists rules;private final MusicContext context;private final MusicLibrary library;
    private final ScrollList contextsScroll=new ScrollList(),playlistScroll=new ScrollList();private String selected="",notice="";private List<Row> drawn=List.of();
    private record Row(String id,String title,String detail,boolean active){}
    private static final int TOP=72,STRIDE=24;
    ContextPlaylistScreen(Screen parent,ContextPlaylists rules,MusicContext context,MusicLibrary library){super(Component.literal("Context playlists"),parent);this.rules=rules;this.context=context;this.library=library;entrance=new ScreenMotion(parent);}
    private int l(){return 8;}private int r(){return vw()-l();}private int end(){return vh()-16;}private int slots(){return Math.max(1,(end()-TOP)/STRIDE);}
    private ScrollList scroll(){return selected.isEmpty()?contextsScroll:playlistScroll;}
    private List<Row> rows(){var a=new ArrayList<Row>();if(selected.isEmpty()){var keys=new LinkedHashSet<>(context.editable());for(var rule:rules.rules())keys.add(rule.context());for(String k:keys){String id=rules.assigned(k);a.add(new Row(k,k,id.isEmpty()?"None":library.playlist(id).map(MusicLibrary.Playlist::name).orElse("Missing playlist"),false));}}else{String current=rules.assigned(selected);a.add(new Row("","None (disable rule)","",current.isEmpty()));for(var p:library.view().playlists())a.add(new Row(p.id(),p.name(),p.tracks().size()+" songs",p.id().equals(current)));}return List.copyOf(a);}
    private String trim(String s,int w){return font.width(styled(s))<=w?s:font.plainSubstrByWidth(s,Math.max(1,w-12))+"…";}
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int color){g.text(font,styled(s),x,y,color,false);}
    @Override protected void drawPage(GuiGraphicsExtractor g,int mx,int my,float partial){
        entrance.frame(selected.isEmpty()?0:1);int x=l(),r=r();MenuChrome.round(g,x,8,r,vh()-8,0xf5000000|(background()&0xffffff));entrance.reveal(g,x,8,r,48,accent());
        text(g,selected.isEmpty()?"Context playlists":"Choose playlist",x+12,17,0xfff4edf8);MenuChrome.round(g,r-53,12,r-9,31,entrance.hover("back",mx>=r-53&&mx<r-9&&my>=12&&my<31,Artwork.mix(background(),accent(),.16f),Artwork.mix(background(),accent(),.35f)));text(g,"Back",r-44,18,0xfff4edf8);
        if(selected.isEmpty()){MenuChrome.round(g,x+8,34,r-8,51,Artwork.mix(background(),accent(),rules.enabled()?.27f:.10f));text(g,rules.enabled()?"Automatic playback: On":"Automatic playback: Off",x+14,39,0xfff5effb);text(g,"Starts only when idle",x+10,57,0xffc2b6d0);}else scrollingText(g,selected,x+12,40,r-x-20,0xffc2b6d0,false);
        if(!notice.isEmpty())scrollingText(g,notice,x+12,57,r-x-20,0xfff1c3a0,false);
        drawn=rows();var s=scroll();s.animate(drawn.size(),slots(),entrance.delta());if(!motion())s.snap();
        g.enableScissor(x+6,TOP,r-6,end());try{for(int i=0;i<=slots()&&s.visualFirst()+i<drawn.size();i++){var row=drawn.get(s.visualFirst()+i);int y=TOP+i*STRIDE-s.pixelOffset(STRIDE);boolean hot=mx>=x+8&&mx<r-10&&my>=Math.max(TOP,y)&&my<Math.min(end(),y+21);MenuChrome.round(g,x+8,y,r-10,y+21,entrance.hover("row:"+row.id(),hot,Artwork.mix(background(),accent(),row.active()?.34f:.10f),Artwork.mix(background(),accent(),.35f)));int mid=(x+r)/2;scrollingText(g,row.title(),x+13,y+6,mid-x-18,0xffece4f5,false);scrollingText(g,row.detail(),mid,y+6,r-mid-16,0xffc8b3e6,false);}}finally{g.disableScissor();}
        MenuChrome.scroll(g,s,drawn.size(),slots(),r-5,TOP,end(),accent());
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){e=local(e);if(e.button()!=1)return true;if(clickPersistentPlayer(e))return true;double x=e.x(),y=e.y();if(x>=r()-53&&x<r()-9&&y>=12&&y<31){MenuChrome.click(minecraft);onClose();return true;}if(x<l()+8||x>=r()-10)return true;if(selected.isEmpty()&&y>=34&&y<51){MenuChrome.click(minecraft);if(!rules.toggle())notice="Settings unavailable";return true;}var s=scroll();int i=s.rowAt(y,TOP,STRIDE);if(y<TOP||y>=end()||i<0||i>=drawn.size()||(y-TOP+s.pixelOffset(STRIDE))%STRIDE>=21)return true;var row=drawn.get(i);MenuChrome.click(minecraft);if(selected.isEmpty()){selected=row.id();playlistScroll.reset();notice="";drawn=List.of();}else if(rules.assign(selected,row.id())){selected="";notice="";drawn=List.of();}else notice="Could not save rule";return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){if(localY(y)>=TOP&&localY(y)<end())scroll().wheel(v,rows().size(),slots());return true;}
    @Override public void onClose(){if(!selected.isEmpty()){selected="";drawn=List.of();}else minecraft.gui.setScreen(owner);}
}
