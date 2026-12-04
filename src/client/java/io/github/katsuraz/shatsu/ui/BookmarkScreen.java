package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.lyrics.LyricBookmarks;
import io.github.katsuraz.shatsu.core.ScrollList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;
import java.util.List;
final class BookmarkScreen extends AuxiliaryScreen {
    private final LyricBookmarks marks;private final Consumer<LyricBookmarks.Mark> play;private final ScreenMotion entrance;private final ScrollList scroll=new ScrollList();private List<LyricBookmarks.Mark> drawn=List.of();
    private static final int TOP=52,STRIDE=29;
    BookmarkScreen(Screen parent,LyricBookmarks marks,Consumer<LyricBookmarks.Mark> play){super(Component.literal("Saved lyric moments"),parent);this.marks=marks;this.play=play;entrance=new ScreenMotion(parent);}
    private int l(){return 8;}private int r(){return vw()-l();}private int end(){return vh()-16;}private int slots(){return Math.max(1,(end()-TOP)/STRIDE);}
    private String trim(String s,int w){return font.width(styled(s))<=w?s:font.plainSubstrByWidth(s,Math.max(1,w-12))+"…";}
    private String time(long ms){return String.format(java.util.Locale.ROOT,"%d:%02d",ms/60000,ms/1000%60);}
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int color){g.text(font,styled(s),x,y,color,false);}
    @Override protected void drawPage(GuiGraphicsExtractor g,int mx,int my,float partial){
        entrance.frame(0);int l=l(),r=r();nativePanel(g,l,8,r,vh()-8);entrance.reveal(g,l,8,r,45,accent());
        text(g,"Saved lyric moments",l+12,17,primaryInk());nativeButton(g,entrance,"Back",r-53,12,r-9,31,mx,my);
        text(g,"Right-click a lyric line to save it.",l+12,35,secondaryInk());
        drawn=marks.all();scroll.animate(drawn.size(),slots(),entrance.delta());if(!motion())scroll.snap();
        if(drawn.isEmpty())text(g,marks.ready()?"No saved moments yet":"Loading bookmarks…",l+12,TOP+8,secondaryInk());
        g.enableScissor(l+6,TOP,r-6,end());try{
            for(int i=0;i<=slots()&&scroll.visualFirst()+i<drawn.size();i++){
                var mark=drawn.get(scroll.visualFirst()+i);int y=TOP+i*STRIDE-scroll.pixelOffset(STRIDE);
                nativeRow(g,entrance,"bookmark:"+mark.track().id()+":"+mark.position(),l+8,y,r-10,y+26,mx,my,false);
                scrollingText(g,mark.track().title(),l+13,y+4,r-l-100,primaryInk(),false);scrollingText(g,mark.track().artist()+" • "+time(mark.position()),l+13,y+15,r-l-100,secondaryInk(),false);text(g,"Play",r-78,y+9,accentInk());text(g,"Remove",r-45,y+9,dangerInk());
            }
        }finally{g.disableScissor();}
        MenuChrome.scroll(g,scroll,drawn.size(),slots(),r-5,TOP,end(),accent());
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){e=local(e);if(e.button()!=1)return true;if(clickPersistentPlayer(e))return true;double x=e.x(),y=e.y();if(x>=r()-53&&x<r()-9&&y>=12&&y<31){MenuChrome.click(minecraft);onClose();return true;}int i=scroll.rowAt(y,TOP,STRIDE);if(x>=l()+8&&x<r()-10&&y>=TOP&&y<end()&&i>=0&&i<drawn.size()&&((y-TOP+scroll.pixelOffset(STRIDE))%STRIDE)<26){var mark=drawn.get(i);MenuChrome.click(minecraft);if(x>=r()-48){marks.toggle(mark.track(),mark.position());drawn=List.of();}else{onClose();play.accept(mark);}}return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){if(localY(y)>=TOP&&localY(y)<end())scroll.wheel(v,marks.all().size(),slots());return true;}
    @Override public void onClose(){minecraft.gui.setScreen(owner);}
}
