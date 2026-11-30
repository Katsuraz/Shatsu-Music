package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.ContextPlaylists;
import io.github.katsuraz.shatsu.library.MusicLibrary;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.*;
final class ContextPlaylistScreen extends Screen {
    private final Screen parent;private ScreenMotion entrance;private final ContextPlaylists rules;private final MusicContext context;private final MusicLibrary library;
    private String selected="";private int first;private String notice="";
    ContextPlaylistScreen(Screen parent,ContextPlaylists rules,MusicContext context,MusicLibrary library){super(Component.literal("Context playlists"));this.parent=parent;this.rules=rules;this.context=context;this.library=library;}
    private int l(){return Math.max(8,(width-500)/2);}private int r(){return width-l();}private int slots(){return Math.max(1,(height-82)/24);}
    private List<String> contexts(){var a=new LinkedHashSet<>(context.editable());for(var rule:rules.rules())a.add(rule.context());return List.copyOf(a);}
    private String trim(String s,int max){return font.width(s)<=max?s:font.plainSubstrByWidth(s,Math.max(0,max-7))+"…";}
    private String name(String id){return id.isEmpty()?"None":library.playlist(id).map(MusicLibrary.Playlist::name).orElse("Missing playlist");}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){if(entrance==null)entrance=new ScreenMotion(parent);entrance.frame(selected.isEmpty()?0:1);super.extractRenderState(g,mx,my,partial);int x=l(),r=r();g.fill(x,8,r,height-8,0xf51b1922);entrance.reveal(g,x,8,r,height-8,0xffdbc7ee);g.text(font,selected.isEmpty()?"Context playlists":"Choose playlist",x+8,15,0xfff4edf8,true);g.text(font,"Back",r-36,15,0xffdbc7ee,false);
        if(selected.isEmpty()){g.fill(x+8,31,r-8,49,rules.enabled()?0xff486b59:0xff373240);g.text(font,rules.enabled()?"Automatic playback: On":"Automatic playback: Off",x+14,36,0xfff5effb,false);g.text(font,trim("Starts only when idle • activity > biome > world",r-x-16),x+8,53,0xffc2b6d0,false);var rows=contexts();first=Math.max(0,Math.min(first,Math.max(0,rows.size()-slots())));for(int i=0;i<slots()&&first+i<rows.size();i++){String key=rows.get(first+i);int y=68+i*24;if(y+21>height-10)break;g.fill(x+8,y,r-8,y+21,0xff302a3b);g.text(font,trim(key,(r-x)/2-15),x+13,y+6,0xffece4f5,false);g.text(font,trim(name(rules.assigned(key)),(r-x)/2-20),(x+r)/2,y+6,0xffc8b3e6,false);}}
        else{g.text(font,trim(selected,r-x-16),x+8,34,0xffc2b6d0,false);var list=library.view().playlists();int count=list.size()+1;first=Math.max(0,Math.min(first,Math.max(0,count-slots())));for(int i=0;i<slots()&&first+i<count;i++){int index=first+i,y=68+i*24;if(y+21>height-10)break;String id=index==0?"":list.get(index-1).id();String title=index==0?"None (disable rule)":list.get(index-1).name()+" • "+list.get(index-1).tracks().size()+" songs";g.fill(x+8,y,r-8,y+21,id.equals(rules.assigned(selected))?0xff57486c:0xff302a3b);g.text(font,trim(title,r-x-26),x+13,y+6,0xfff2eafa,false);}}
        if(!notice.isEmpty())g.text(font,trim(notice,r-x-16),x+8,60,0xfff1c3a0,false);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){if(e.button()!=1)return true;double x=e.x(),y=e.y();if(x>=r()-45&&y<29){MenuChrome.click(minecraft);onClose();return true;}if(x<l()+8||x>=r()-8)return true;if(selected.isEmpty()&&y>=31&&y<49){MenuChrome.click(minecraft);if(!rules.toggle())notice="Settings unavailable";return true;}int i=(int)Math.floor((y-68)/24);if(i<0||i>=slots()||y>=height-10)return true;if(selected.isEmpty()){var rows=contexts();if(first+i<rows.size()){MenuChrome.click(minecraft);selected=rows.get(first+i);first=0;notice="";}}else{var list=library.view().playlists();int index=first+i;if(index<=list.size()){MenuChrome.click(minecraft);if(rules.assign(selected,index==0?"":list.get(index-1).id())){selected="";first=0;notice="";}else notice="Could not save rule";}}return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){int n=selected.isEmpty()?contexts().size():library.view().playlists().size()+1;if(v!=0)first=Math.max(0,Math.min(Math.max(0,n-slots()),first+(v<0?2:-2)));return true;}
    @Override public void onClose(){if(!selected.isEmpty()){selected="";first=0;}else minecraft.gui.setScreen(parent);}
}
