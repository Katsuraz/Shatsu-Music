package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.artwork.Artwork;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.net.URI;
import java.util.*;
final class UpdateScreen extends AuxiliaryScreen {
    private final ScreenMotion entrance;private final UpdateService updates;private final ScrollList scroll=new ScrollList();private List<String> lines=List.of();private String message="",key="";
    private int l(){return Math.max(8,(vw()-530)/2);}private int r(){return vw()-l();}private int slots(){return Math.max(1,(vh()-230)/14);}
    UpdateScreen(Screen parent,UpdateService updates){super(Component.literal("Shatsu updates"),parent);this.updates=updates;entrance=new ScreenMotion(parent);}
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int color){g.text(font,styled(s),x,y,color,false);}
    private void button(GuiGraphicsExtractor g,String s,int x,int y,int r,int b,int mx,int my){MenuChrome.round(g,x,y,r,b,entrance.hover(s,mx>=x&&mx<r&&my>=y&&my<b,Artwork.mix(background(),accent(),.14f),Artwork.mix(background(),accent(),.32f)));var c=styled(s);g.text(font,c,x+(r-x-font.width(c))/2,(y+b-9)/2,0xfff6f1fa,false);}
    private void wrap(String notes,int max){var out=new ArrayList<String>();for(String raw:notes.split("\\R",-1)){String line=raw.strip();if(line.isEmpty()){out.add("");continue;}while(!line.isEmpty()&&out.size()<250){String cut=font.plainSubstrByWidth(line,Math.max(1,max));if(cut.isEmpty())cut=line.substring(0,1);if(cut.length()<line.length()&&cut.lastIndexOf(' ')>0)cut=cut.substring(0,cut.lastIndexOf(' '));out.add(cut);line=line.substring(cut.length()).stripLeading();}}lines=List.copyOf(out);}
    @Override protected void drawPage(GuiGraphicsExtractor g,int mx,int my,float partial){entrance.frame(0);int x=l(),r=r(),mid=(x+r)/2;var v=updates.view();var release=v.release();MenuChrome.round(g,x,8,r,vh()-8,0xf5000000|(background()&0xffffff));entrance.reveal(g,x,8,r,42,accent());
        text(g,"About Shatsu / Updates",x+12,17,0xfff7effa);button(g,"Back",r-55,12,r-8,32,mx,my);
        text(g,"Installed: "+updates.installed(),x+12,45,0xffe5d9ef);text(g,"Minecraft "+updates.game()+" / Fabric",x+12,60,0xffc3b5d3);
        String status=v.stale()?"Feed unavailable • showing last successful check":release!=null?"Update available: "+release.version():switch(v.state()){case CHECKING->"Checking for updates...";case READY->"No newer compatible release";case UNAVAILABLE->"Release feed unavailable";case IDLE->"Not checked yet";};
        text(g,font.plainSubstrByWidth(status,r-x-24),x+12,83,release!=null?accent():0xffe2d7ed);
        button(g,"Check now",x+10,102,mid-3,124,mx,my);button(g,"Official CurseForge",mid+3,102,r-10,124,mx,my);
        button(g,v.enabled()?"Automatic checks: On":"Automatic checks: Off",x+10,132,mid-3,154,mx,my);button(g,v.beta()?"Channel: Beta + stable":"Channel: Stable",mid+3,132,r-10,154,mx,my);
        if(release!=null){button(g,"Open release",x+10,163,mid-3,185,mx,my);button(g,"Remind later",mid+3,163,r-10,185,mx,my);button(g,v.skipped()?"Unskip this version":"Skip this version",x+10,191,r-10,211,mx,my);}
        else text(g,"Downloads are always manual. No account or token required.",x+12,176,0xffc3b5d3);
        String id=release==null?"":release.version()+":"+vw();if(!id.equals(key)){key=id;scroll.reset();wrap(release==null?"":release.notes(),r-x-28);}
        if(release!=null){scroll.animate(lines.size(),slots(),entrance.delta());if(!motion())scroll.snap();g.enableScissor(x+8,218,r-8,vh()-12);try{for(int i=0;i<=slots()&&scroll.visualFirst()+i<lines.size();i++)text(g,lines.get(scroll.visualFirst()+i),x+12,220+i*14-scroll.pixelOffset(14),0xffe8deef);}finally{g.disableScissor();}MenuChrome.scroll(g,scroll,lines.size(),slots(),r-6,218,vh()-12,accent());}
        if(!message.isEmpty())text(g,message,x+12,release==null?205:214,0xffe3b5ad);
    }
    private void open(String link){if(!ReleaseManifest.safeLink(link))return;try{if(!java.awt.Desktop.isDesktopSupported()||!java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE))throw new UnsupportedOperationException("Desktop browsing unavailable");java.awt.Desktop.getDesktop().browse(URI.create(link));}catch(Exception|LinkageError e){message="Browser unavailable. Open curseforge.com/minecraft/mc-mods/shatsu manually.";}}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){var e=local(event);if(e.button()!=1)return true;double x=e.x(),y=e.y();int l=l(),r=r(),mid=(l+r)/2;if(x>=r-55&&x<r-8&&y>=12&&y<32){MenuChrome.click(minecraft);onClose();return true;}if(x<l+10||x>=r-10)return true;var v=updates.view();if(y>=102&&y<124){MenuChrome.click(minecraft);if(x<mid)updates.refresh();else open(ReleaseManifest.PROJECT);}else if(y>=132&&y<154){MenuChrome.click(minecraft);if(x<mid)updates.toggleEnabled();else updates.toggleBeta();}else if(v.release()!=null&&y>=163&&y<185){MenuChrome.click(minecraft);if(x<mid)open(v.release().url());else updates.remindLater();}else if(v.release()!=null&&y>=191&&y<211){MenuChrome.click(minecraft);if(v.skipped())updates.resetSkipped();else updates.skip();}return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){if(canvas.logical(y)>=218)scroll.wheel(v,lines.size(),slots());return true;}
    @Override public void onClose(){minecraft.gui.setScreen(owner);}
}
