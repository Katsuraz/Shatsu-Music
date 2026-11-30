package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import io.github.katsuraz.shatsu.providers.local.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class LocalMusicScreen extends AuxiliaryScreen {
    private final ProviderSession playback;private final PlaylistSequence sequence;private final ListeningStats stats;private final Path folder;private final ScrollList scroll=new ScrollList();private final ScreenMotion entrance;private List<LocalAudio.Song> songs=List.of();private boolean scanning,removed;private String status="";private LocalMusicProvider current;
    LocalMusicScreen(Screen parent,ProviderSession playback,PlaylistSequence sequence,ListeningStats stats){super(Component.literal("Local music"),parent);this.playback=playback;this.sequence=sequence;this.stats=stats;folder=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/music");entrance=new ScreenMotion(parent);}
    @Override protected void init(){removed=false;refresh();}
    private void refresh(){if(scanning)return;scanning=true;status="Scanning local folder...";CompletableFuture.supplyAsync(()->{try{return LocalAudio.scan(folder);}catch(Exception e){throw new CompletionException(e);}}).whenComplete((files,error)->minecraft.execute(()->{scanning=false;if(removed)return;if(error!=null){status="Could not scan music folder";return;}songs=files;scroll.reset();status=songs.size()+" local files";}));}
    private int l(){return Math.max(8,(vw()-530)/2);}private int r(){return vw()-l();}private int slots(){return Math.max(1,(vh()-151)/27);}
    private void label(GuiGraphicsExtractor g,String text,int x,int y,int max,int color){String s=font.plainSubstrByWidth(text,Math.max(1,max));g.text(font,styled(s),x,y,color,false);}
    private void btn(GuiGraphicsExtractor g,String s,int x,int y,int r,int b,int mx,int my){MenuChrome.round(g,x,y,r,b,entrance.hover(s,mx>=x&&mx<r&&my>=y&&my<b,0xff393343,0xff554867));var c=styled(s);g.text(font,c,x+(r-x-font.width(c))/2,(y+b-9)/2,0xfff6eff9,false);}
    @Override protected void drawPage(GuiGraphicsExtractor g,int mx,int my,float partial){entrance.frame(0);int l=l(),r=r(),mid=(l+r)/2;MenuChrome.round(g,l,8,r,vh()-8,0xf5000000|(background()&0xffffff));label(g,"Local music / Experimental",l+12,18,r-l-85,0xfff6eff9);btn(g,"Back",r-58,12,r-8,32,mx,my);label(g,"Copy files to config/shatsu_music/music",l+12,39,r-l-24,0xffd9cde8);label(g,"WAV / AIFF; other formats need Java Sound codecs.",l+12,53,r-l-24,0xffbfb4d0);btn(g,"Refresh",l+12,68,l+87,89,mx,my);label(g,status,l+94,74,r-l-108,accent());
        scroll.animate(songs.size(),slots(),entrance.delta());if(!motion())scroll.snap();int top=98,end=vh()-53;g.enableScissor(l+8,top,r-8,end);try{for(int i=0;i<=slots()&&scroll.visualFirst()+i<songs.size();i++){var song=songs.get(scroll.visualFirst()+i);int y=top+i*27-scroll.pixelOffset(27);boolean hover=mx>=l+10&&mx<r-10&&my>=y&&my<y+24;MenuChrome.round(g,l+10,y,r-10,y+24,hover?0xff51465c:0xff302b39);label(g,song.title(),l+18,y+7,r-l-92,0xfff2ebfa);label(g,LocalAudio.extension(song.file()).toUpperCase(Locale.ROOT),r-60,y+7,48,accent());}}finally{g.disableScissor();}
        MenuChrome.scroll(g,scroll,songs.size(),slots(),r-5,top,end,accent());var s=playback.view().snapshot();boolean local=s!=null&&s.track()!=null&&s.track().providerId().equals("local_audio");if(local){String detail=s.status()==Status.ERROR?(current==null?"Audio unavailable":current.error()):s.track().title()+" / "+s.status();label(g,detail,l+12,vh()-48,r-l-24,accent());btn(g,s.status()==Status.PLAYING?"Pause":"Play",l+12,vh()-33,mid-3,vh()-12,mx,my);btn(g,"Stop",mid+3,vh()-33,r-12,vh()-12,mx,my);}}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){var e=local(event);if(e.button()!=1)return true;double x=e.x(),y=e.y();int l=l(),r=r();if(x>=r-58&&x<r-8&&y>=12&&y<32){MenuChrome.click(minecraft);onClose();return true;}if(x>=l+12&&x<l+87&&y>=68&&y<89){MenuChrome.click(minecraft);refresh();return true;}if(x>=l+10&&x<r-10&&y>=98&&y<vh()-53){int i=scroll.rowAt(y,98,27);if(i>=0&&i<songs.size()){MenuChrome.click(minecraft);sequence.cancel();stats.cancelResume();current=new LocalMusicProvider(songs.get(i));var provider=current;status="Opening "+songs.get(i).title();playback.connect(provider).whenComplete((ok,error)->minecraft.execute(()->{if(current==provider&&!removed)status=error==null?"Local playback ready":"Cannot play: "+provider.error();}));}return true;}var s=playback.view().snapshot();if(s!=null&&s.track()!=null&&s.track().providerId().equals("local_audio")&&y>=vh()-33&&y<vh()-12&&x>=l+12&&x<r-12){MenuChrome.click(minecraft);if(x<(l+r)/2)playback.command(Command.simple(s.status()==Status.PLAYING?Capability.PAUSE:Capability.PLAY));else playback.disconnect();}return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){scroll.wheel(v,songs.size(),slots());return true;}
    @Override public void removed(){removed=true;}
    @Override public void onClose(){minecraft.gui.setScreen(owner);}
}
