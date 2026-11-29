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
    private ArtworkTextures artwork;
    private int accent=0xffb89be6;
    private long lastFrame=System.nanoTime();
    private List<Hit> results=List.of();
    private String notice="Search for a song, artist name, or music video.";
    private String selected="";
    private long selectionSerial;
    private long selectedAt;
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    private boolean searching,removed;
    private final boolean mcefPresent=McefTransport.available();
    private int page, left, right, top, bottom, rowsY, pageSize;
    public SearchScreen(Screen parent,MusicSearch search,ProviderSession playback){
        super(Component.literal("Shatsu • Music search"));this.parent=parent;this.search=search;this.playback=playback;
    }
    @Override protected void init(){
        if(artwork==null)artwork=new ArtworkTextures(minecraft);
        String old=query==null?"":query.getValue();
        int panelWidth=Math.min(470,Math.min(width-12,Math.max(230,(int)(width*.74))));
        int panelHeight=Math.min(338,Math.min(height-10,Math.max(188,(int)(height*.81))));
        left=(width-panelWidth)/2;right=left+panelWidth;top=(height-panelHeight)/2;bottom=top+panelHeight;
        rowsY=top+79;pageSize=Math.max(0,(bottom-67-rowsY)/32);
        if(bottom-67-rowsY>=29)pageSize=Math.max(1,pageSize);
        page=Math.min(page,Math.max(0,(results.size()-1)/Math.max(1,pageSize)));
        query=new EditBox(font,left+16,top+32,Math.max(35,panelWidth-103),18,Component.literal("Music search"));
        query.setMaxLength(120);query.setValue(old);query.setBordered(false);query.setHint(Component.literal("Search songs or artists…"));addRenderableWidget(query);
        setInitialFocus(query);
    }
    private boolean usable(){return mcefPresent;}
    private void submit(){
        if(searching)return;
        if(!usable()){notice="Install MCEF Modern for Fabric 26.3 to search.";return;}
        String q=query.getValue().strip();
        if(q.isEmpty()){notice="Type a song or artist first.";return;}
        searching=true;notice="Searching YouTube Music…";page=0;results=List.of();artwork.clear();
        search.search(q).whenComplete((hits,error)->minecraft.execute(()->{
            if(removed)return;
            searching=false;
            if(error!=null){notice="Search unavailable. Retry when the provider is ready.";return;}
            results=hits;notice=hits.isEmpty()?"No tracks found. Try a different query.":hits.size()+" playable results";
        }));
    }
    private void play(Hit hit){
        if(!usable())return;
        selected=hit.id();selectedAt=System.nanoTime();long request=++selectionSerial;notice="Opening "+hit.title()+"…";
        LOG.info("Selected YouTube Music track {}",hit.id());
        playback.connect(new YoutubeMusicProvider(new McefTransport(minecraft::execute),hit.id()))
            .whenComplete((v,e)->minecraft.execute(()->{
                if(removed||request!=selectionSerial)return;
                if(e!=null)notice="Browser could not open the selected track.";
                else notice="Browser opened; awaiting confirmed playback.";
            }));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        var view=playback.view();var snap=view.snapshot();
        String art=snap!=null&&snap.track()!=null?snap.track().artworkUrl():"";
        if(art.isEmpty()&&snap!=null&&snap.track()!=null){
            String id=snap.track().id();
            if("youtube_music".equals(snap.track().providerId())&&id.matches("[A-Za-z0-9_-]{11}"))art="https://i.ytimg.com/vi/"+id+"/hqdefault.jpg";
        }
        long now=System.nanoTime();
        float blend=(float)(1-Math.exp(-Math.min(0.15,Math.max(0,(now-lastFrame)/1e9))*7));
        lastFrame=now;
        artwork.request(art);
        accent=io.github.katsuraz.shatsu.artwork.Artwork.mix(accent,artwork.accent(art),blend);
        // No full-screen tint or blur. Only the floating glass panel is drawn.
        panel(g,left-2,top-1,right+2,bottom+3,0x33302a44,0x44080710);
        panel(g,left,top,right,bottom,tint(0xff322941,.20f),0xff100e19);
        g.fill(left+12,top+27,right-12,top+28,0x36e9d6ff);
        if(!selected.isEmpty()&&snap!=null&&snap.track()!=null&&selected.equals(snap.track().id())){
            if(snap.status()==Status.PLAYING)notice="Playing";
            else if(snap.status()==Status.PAUSED)notice="Paused • press Play to resume";
            else if(snap.status()==Status.BUFFERING)notice="Buffering…";
            else if(snap.status()==Status.ERROR)notice="Playback unavailable • retry the song";
        }else if(selectedAt!=0&&System.nanoTime()-selectedAt>45_000_000_000L&&notice.contains("awaiting"))notice="Playback not detected • select a track to retry";
        g.text(font,"SHATSU",left+13,top+11,0xfff6eaff,true);
        g.text(font,"/  Discover music",left+62,top+11,0xffb9a5d4,false);
        panel(g,left+12,top+30,right-77,top+53,0xff3b334e,0xff211e31);
        button(g,right-70,top+30,right-12,top+53,searching?"Wait…":"Search",mx,my,!searching);
        g.text(font,"TRACKS  /  VIDEOS",left+15,top+59,0xffc9aaff,false);
        g.text(font,"YouTube Music",right-12-font.width("YouTube Music"),top+59,0xffa79ab8,false);
        if(pageSize>0){
            for(int slot=0;slot<pageSize;slot++){
                int idx=page*pageSize+slot;if(idx>=results.size())break;
                Hit h=results.get(idx);int y=rowsY+slot*32;
                if(y+29>bottom-67)break;
                boolean hover=inside(mx,my,left+12,y,right-12,y+29);
                panel(g,left+12,y,right-12,y+29,hover?0xff594365:0xff342c45,hover?0xff33233e:0xff201c2d);
                panel(g,left+16,y+3,left+39,y+26,tint(0xffae91e0,.35f),tint(0xff634a91,.35f));
                String thumb=h.artworkUrl().isEmpty()?"https://i.ytimg.com/vi/"+h.id()+"/hqdefault.jpg":h.artworkUrl();
                if(!artwork.draw(g,thumb,left+17,y+4,21))g.text(font,"♪",left+23,y+10,0xffffffff,true);
                int available=Math.max(12,right-left-130);
                g.text(font,trim(h.title(),available),left+45,y+4,0xfffaf5ff,false);
                g.text(font,trim(h.artist().isBlank()?"Unknown artist":h.artist(),available),left+45,y+16,0xffbfb1d0,false);
                String time=h.durationMs()<0?"--:--":String.format(java.util.Locale.ROOT,"%d:%02d",h.durationMs()/60000,(h.durationMs()/1000)%60);
                g.text(font,time,right-56-font.width(time),y+11,0xffc5bbd6,false);
                g.text(font,"Play",right-43,y+11,accent,true);
            }
        }
        int pager=bottom-64;
        if(!results.isEmpty()&&pageSize>0){
            button(g,left+12,pager,left+42,pager+15,"<",mx,my,page>0);
            button(g,right-42,pager,right-12,pager+15,">",mx,my,(page+1)*pageSize<results.size());
            String p=(page+1)+" / "+Math.max(1,(results.size()+pageSize-1)/pageSize);
            g.text(font,p,(left+right-font.width(p))/2,pager+5,0xffafa2c2,false);
        }
        int footer=bottom-46;
        panel(g,left+9,footer,right-9,bottom-5,tint(0xff40334d,.24f),0xff242031);
        if(snap!=null&&snap.track()!=null){
            String song=snap.track().title();
            panel(g,left+15,footer+5,left+44,footer+34,tint(0xff73528c,.4f),0xff342444);
            if(!artwork.draw(g,art,left+16,footer+6,27))g.text(font,"♪",left+24,footer+15,0xffeee4ff,true);
            g.text(font,trim(song,Math.max(12,right-left-150)),left+50,footer+6,0xffeee4ff,false);
            g.text(font,trim(snap.track().artist(),Math.max(12,right-left-150)),left+50,footer+18,0xffb8a9cc,false);
            button(g,right-98,footer+4,right-68,footer+22,"Prev",mx,my,snap.capabilities().contains(Capability.PREVIOUS));
            boolean playing=snap.status()==Status.PLAYING;
            button(g,right-65,footer+4,right-37,footer+22,playing?"II":">",mx,my,snap.capabilities().contains(playing?Capability.PAUSE:Capability.PLAY));
            button(g,right-34,footer+4,right-10,footer+22,">>",mx,my,snap.capabilities().contains(Capability.NEXT));
            long duration=snap.track().durationMs();
            int x=left+16,r=right-16,y=footer+37;
            if(r>x){
                g.fill(x,y,r,y+3,0xff4e405b);
                if(duration>0)g.fill(x,y,x+(int)((r-x)*Math.min(1,view.estimatedPositionMs()/(double)duration)),y+3,accent);
            }
        }else{
            g.text(font,trim(usable()?notice:"MCEF Modern required • install the matching dependency",Math.max(12,right-left-34)),left+16,footer+8,0xffc7b8db,false);
        }
        if(snap!=null&&snap.track()!=null)g.text(font,trim(notice,Math.max(12,right-left-32)),left+15,top+69,0xffb7a2d1,false);
        super.extractRenderState(g,mx,my,partial);
    }
    private int tint(int base,float amount){return io.github.katsuraz.shatsu.artwork.Artwork.mix(base,accent,amount);}
    private String trim(String s,int w){
        if(font.width(s)<=w)return s;
        while(!s.isEmpty()&&font.width(s+"…")>w)s=s.substring(0,s.offsetByCodePoints(s.length(),-1));
        return s+"…";
    }
    private static boolean inside(double x,double y,int x1,int y1,int x2,int y2){return x>=x1&&x<x2&&y>=y1&&y<y2;}
    private static void panel(GuiGraphicsExtractor g,int x,int y,int r,int b,int hi,int lo){
        if(r-x<7||b-y<7)return;
        // Translucent gradient with a bright specular edge. Preserve explicit shadow alpha.
        if((hi>>>24)==255)hi=(hi&0xffffff)|0xb8000000;
        if((lo>>>24)==255)lo=(lo&0xffffff)|0xc8000000;
        g.fillGradient(x+3,y,r-3,b,hi,lo);
        g.fillGradient(x,y+3,x+3,b-3,hi,lo);
        g.fillGradient(r-3,y+3,r,b-3,hi,lo);
        g.fill(x+1,y+1,x+3,y+3,hi);g.fill(r-3,y+1,r-1,y+3,hi);
        g.fill(x+1,b-3,x+3,b-1,lo);g.fill(r-3,b-3,r-1,b-1,lo);
        g.fill(x+5,y+1,r-5,y+2,0x65ffffff);
        g.fillGradient(x+4,y+2,r-4,y+Math.max(3,(b-y)/3),0x18ffffff,0x00ffffff);
        g.fill(x+5,b-2,r-5,b-1,0x24d5baff);
    }
    private void button(GuiGraphicsExtractor g,int x,int y,int r,int b,String text,int mx,int my,boolean enabled){
        boolean hover=enabled&&inside(mx,my,x,y,r,b);
        panel(g,x,y,r,b,enabled?(hover?tint(0xffb293db,.5f):tint(0xff78609e,.4f)):0xff413a4e,enabled?(hover?tint(0xff67458e,.25f):tint(0xff51366e,.25f)):0xff292431);
        g.text(font,text,(x+r-font.width(text))/2,(y+b-8)/2,enabled?0xfffcf4ff:0xff898092,false);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(event.isConfirmation()){submit();return true;}
        return super.keyPressed(event);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){
        // Minecraft 26.3 MouseButtonEvent uses SDL button values (left = 1).
        if(e.button()!=1)return super.mouseClicked(e,doubled);
        double x=e.x(),y=e.y();
        if(inside(x,y,right-70,top+30,right-12,top+53)){submit();return true;}
        if(pageSize>0){
            if(inside(x,y,left+12,bottom-64,left+42,bottom-49)&&page>0){page--;return true;}
            if(inside(x,y,right-42,bottom-64,right-12,bottom-49)&&(page+1)*pageSize<results.size()){page++;return true;}
            for(int slot=0;slot<pageSize;slot++){
                int idx=page*pageSize+slot;int row=rowsY+slot*32;
                if(idx<results.size()&&row+29<=bottom-67&&inside(x,y,left+12,row,right-12,row+29)){play(results.get(idx));return true;}
            }
        }
        var snap=playback.view().snapshot();
        if(snap!=null&&snap.track()!=null){
            int f=bottom-46;
            if(snap.track().durationMs()>0&&snap.capabilities().contains(Capability.SEEK)&&inside(x,y,left+16,f+34,right-16,f+43)){
                long pos=Math.round((x-left-16)/(right-left-32.0)*snap.track().durationMs());
                playback.command(Command.seek(Math.max(0,pos)));return true;
            }
            Capability c=inside(x,y,right-98,f+4,right-68,f+22)?Capability.PREVIOUS:
                inside(x,y,right-65,f+4,right-37,f+22)?(snap.status()==Status.PLAYING?Capability.PAUSE:Capability.PLAY):
                inside(x,y,right-34,f+4,right-10,f+22)?Capability.NEXT:null;
            if(c!=null){playback.command(Command.simple(c));return true;}
        }
        return super.mouseClicked(e,doubled);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void removed(){removed=true;if(artwork!=null){artwork.close();artwork=null;}}
}
