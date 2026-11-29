package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.browser.McefTransport;
import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.core.PlaybackModel.*;
import io.github.katsuraz.shatsu.providers.youtube.YoutubeMusicProvider;
import io.github.katsuraz.shatsu.search.MusicSearch;
import io.github.katsuraz.shatsu.search.MusicSearch.Hit;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Native Minecraft widgets and render primitives; no website texture is displayed here. */
public final class SearchScreen extends Screen {
    private final Screen parent;
    private final MusicSearch search;
    private final ProviderSession playback;
    private EditBox query;
    private List<Hit> results=List.of();
    private String notice="Search for a song, artist name, or music video.";
    private String selected="";
    private boolean searching,removed;
    private final boolean mcefPresent=McefTransport.available();
    private int page, left, right, top, bottom, rowsY, pageSize;
    public SearchScreen(Screen parent,MusicSearch search,ProviderSession playback){
        super(Component.literal("Shatsu • Music search"));this.parent=parent;this.search=search;this.playback=playback;
    }
    @Override protected void init(){
        String old=query==null?"":query.getValue();
        int panelWidth=Math.min(620,Math.max(120,width-16));
        left=(width-panelWidth)/2;right=left+panelWidth;top=8;bottom=height-8;
        rowsY=top+94;pageSize=Math.max(1,(bottom-70-rowsY)/32);
        page=Math.min(page,Math.max(0,(results.size()-1)/pageSize));
        query=new EditBox(font,left+16,top+39,Math.max(35,panelWidth-103),21,Component.literal("Music search"));
        query.setMaxLength(120);query.setValue(old);query.setBordered(false);query.setHint(Component.literal("Search songs or artists…"));addRenderableWidget(query);
        setInitialFocus(query);
    }
    private boolean usable(){return mcefPresent;}
    private void submit(){
        if(searching)return;
        if(!usable()){notice="Install MCEF Modern for Fabric 26.3 to search.";return;}
        String q=query.getValue().strip();
        if(q.isEmpty()){notice="Type a song or artist first.";return;}
        searching=true;notice="Searching YouTube Music…";page=0;results=List.of();
        search.search(q).whenComplete((hits,error)->minecraft.execute(()->{
            if(removed)return;
            searching=false;
            if(error!=null){notice="Search unavailable. Retry when the provider is ready.";return;}
            results=hits;notice=hits.isEmpty()?"No tracks found. Try a different query.":hits.size()+" playable results";
        }));
    }
    private void play(Hit hit){
        if(!usable())return;
        selected=hit.id();notice="Opening "+hit.title()+"…";
        playback.connect(new YoutubeMusicProvider(new McefTransport(minecraft::execute),hit.id()))
            .whenComplete((v,e)->minecraft.execute(()->{
                if(removed||!selected.equals(hit.id()))return;
                if(e!=null)notice="Browser could not open the selected track.";
                else notice="Browser opened; awaiting confirmed playback.";
            }));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        g.fillGradient(0,0,width,height,0xff14101f,0xff080910);
        panel(g,left,top,right,bottom,0xff2d263d,0xff171420);
        g.text(font,"SHATSU",left+13,top+11,0xfff6eaff,true);
        g.text(font,"/  Discover music",left+62,top+11,0xffb9a5d4,false);
        panel(g,left+12,top+34,right-77,top+65,0xff3b334e,0xff211e31);
        button(g,right-70,top+34,right-12,top+65,searching?"Wait…":"Search",mx,my,!searching);
        g.text(font,"TRACKS  /  VIDEOS",left+15,top+72,0xffc9aaff,false);
        g.text(font,"YouTube Music",right-12-font.width("YouTube Music"),top+72,0xffa79ab8,false);
        if(height>=185){
            for(int slot=0;slot<pageSize;slot++){
                int idx=page*pageSize+slot;if(idx>=results.size())break;
                Hit h=results.get(idx);int y=rowsY+slot*32;
                if(y+29>bottom-58)break;
                boolean hover=inside(mx,my,left+12,y,right-12,y+29);
                panel(g,left+12,y,right-12,y+29,hover?0xff594365:0xff342c45,hover?0xff33233e:0xff201c2d);
                panel(g,left+16,y+4,left+37,y+25,0xffae91e0,0xff634a91);
                g.text(font,"♪",left+23,y+10,0xffffffff,true);
                int available=Math.max(12,right-left-122);
                g.text(font,trim(h.title(),available),left+44,y+5,0xfffaf5ff,false);
                g.text(font,trim(h.artist().isBlank()?"Unknown artist":h.artist(),available),left+44,y+17,0xffbfb1d0,false);
                String time=h.durationMs()<0?"--:--":String.format(java.util.Locale.ROOT,"%d:%02d",h.durationMs()/60000,(h.durationMs()/1000)%60);
                g.text(font,time,right-56-font.width(time),y+11,0xffc5bbd6,false);
                g.text(font,"Play",right-43,y+11,0xffdfbaff,true);
            }
        }
        int pager=bottom-53;
        if(!results.isEmpty()&&height>=185){
            button(g,left+12,pager,left+42,pager+17,"<",mx,my,page>0);
            button(g,right-42,pager,right-12,pager+17,">",mx,my,(page+1)*pageSize<results.size());
            String p=(page+1)+" / "+Math.max(1,(results.size()+pageSize-1)/pageSize);
            g.text(font,p,(left+right-font.width(p))/2,pager+5,0xffafa2c2,false);
        }
        int footer=bottom-31;
        panel(g,left+9,footer,right-9,bottom-5,0xff40334d,0xff242031);
        var view=playback.view();var snap=view.snapshot();
        if(snap!=null&&snap.track()!=null){
            String song=snap.status()+" • "+snap.track().title();
            g.text(font,trim(song,Math.max(12,right-left-113)),left+16,footer+5,0xffeee4ff,false);
            g.text(font,trim(snap.track().artist(),Math.max(12,right-left-113)),left+16,footer+15,0xffb8a9cc,false);
            button(g,right-98,footer+4,right-68,footer+22,"Prev",mx,my,snap.capabilities().contains(Capability.PREVIOUS));
            boolean playing=snap.status()==Status.PLAYING;
            button(g,right-65,footer+4,right-37,footer+22,playing?"II":">",mx,my,snap.capabilities().contains(playing?Capability.PAUSE:Capability.PLAY));
            button(g,right-34,footer+4,right-10,footer+22,">>",mx,my,snap.capabilities().contains(Capability.NEXT));
        }else{
            g.text(font,trim(usable()?notice:"MCEF Modern required • install the matching dependency",Math.max(12,right-left-34)),left+16,footer+8,0xffc7b8db,false);
        }
        if(snap!=null&&snap.track()!=null)g.text(font,trim(notice,Math.max(12,right-left-32)),left+15,top+84,0xffb7a2d1,false);
        super.extractRenderState(g,mx,my,partial);
    }
    private String trim(String s,int w){
        if(font.width(s)<=w)return s;
        while(!s.isEmpty()&&font.width(s+"…")>w)s=s.substring(0,s.offsetByCodePoints(s.length(),-1));
        return s+"…";
    }
    private static boolean inside(double x,double y,int x1,int y1,int x2,int y2){return x>=x1&&x<x2&&y>=y1&&y<y2;}
    private static void panel(GuiGraphicsExtractor g,int x,int y,int r,int b,int hi,int lo){
        if(r-x<7||b-y<7)return;
        // Small rounded silhouette with a glossy upper rim; no costly blur passes.
        g.fillGradient(x+3,y,r-3,b,hi,lo);
        g.fillGradient(x,y+3,x+3,b-3,hi,lo);
        g.fillGradient(r-3,y+3,r,b-3,hi,lo);
        g.fill(x+1,y+1,x+3,y+3,hi);g.fill(r-3,y+1,r-1,y+3,hi);
        g.fill(x+1,b-3,x+3,b-1,lo);g.fill(r-3,b-3,r-1,b-1,lo);
        g.fill(x+5,y+1,r-5,y+2,0x38ffffff);
    }
    private void button(GuiGraphicsExtractor g,int x,int y,int r,int b,String text,int mx,int my,boolean enabled){
        boolean hover=enabled&&inside(mx,my,x,y,r,b);
        panel(g,x,y,r,b,enabled?(hover?0xffb293db:0xff78609e):0xff413a4e,enabled?(hover?0xff67458e:0xff51366e):0xff292431);
        g.text(font,text,(x+r-font.width(text))/2,(y+b-8)/2,enabled?0xfffcf4ff:0xff898092,false);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(event.key()==257||event.key()==335){submit();return true;}
        return super.keyPressed(event);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){
        if(super.mouseClicked(e,doubled))return true;
        if(e.button()!=0)return false;
        double x=e.x(),y=e.y();
        if(inside(x,y,right-70,top+34,right-12,top+65)){submit();return true;}
        if(height>=185){
            if(inside(x,y,left+12,bottom-53,left+42,bottom-36)&&page>0){page--;return true;}
            if(inside(x,y,right-42,bottom-53,right-12,bottom-36)&&(page+1)*pageSize<results.size()){page++;return true;}
            for(int slot=0;slot<pageSize;slot++){
                int idx=page*pageSize+slot;int row=rowsY+slot*32;
                if(idx<results.size()&&row+29<=bottom-58&&inside(x,y,left+12,row,right-12,row+29)){play(results.get(idx));return true;}
            }
        }
        var snap=playback.view().snapshot();
        if(snap!=null&&snap.track()!=null){
            int f=bottom-31;
            Capability c=inside(x,y,right-98,f+4,right-68,f+22)?Capability.PREVIOUS:
                inside(x,y,right-65,f+4,right-37,f+22)?(snap.status()==Status.PLAYING?Capability.PAUSE:Capability.PLAY):
                inside(x,y,right-34,f+4,right-10,f+22)?Capability.NEXT:null;
            if(c!=null){playback.command(Command.simple(c));return true;}
        }
        return false;
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void removed(){removed=true;}
}
