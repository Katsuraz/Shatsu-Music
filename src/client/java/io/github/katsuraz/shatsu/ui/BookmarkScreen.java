package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.lyrics.LyricBookmarks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;
final class BookmarkScreen extends Screen {
    private final Screen parent;private ScreenMotion entrance;private final LyricBookmarks marks;private final Consumer<LyricBookmarks.Mark> play;private int first;
    BookmarkScreen(Screen parent,LyricBookmarks marks,Consumer<LyricBookmarks.Mark> play){super(Component.literal("Saved lyric moments"));this.parent=parent;this.marks=marks;this.play=play;}
    private int l(){return Math.max(8,(width-480)/2);}private int r(){return width-l();}private int slots(){return Math.max(1,(height-65)/29);}
    private String trim(String s,int w){return font.width(s)<=w?s:font.plainSubstrByWidth(s,Math.max(1,w-7))+"…";}
    private String time(long ms){return String.format(java.util.Locale.ROOT,"%d:%02d",ms/60000,ms/1000%60);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){if(entrance==null)entrance=new ScreenMotion(parent);entrance.frame(0);super.extractRenderState(g,mx,my,partial);int l=l(),r=r();g.fill(l,8,r,height-8,0xf51b1922);entrance.reveal(g,l,8,r,height-8,0xffd2bee8);g.text(font,"Saved lyric moments",l+8,16,0xfff6edf9,true);g.text(font,"Back",r-36,16,0xffd2bee8,false);g.text(font,"Right-click a lyric line to save it.",l+8,31,0xffbdb0cf,false);var list=marks.all();first=Math.max(0,Math.min(first,Math.max(0,list.size()-slots())));if(list.isEmpty())g.text(font,marks.ready()?"No saved moments yet":"Loading bookmarks…",l+8,54,0xffded3e8,false);for(int i=0;i<slots()&&first+i<list.size();i++){var m=list.get(first+i);int y=46+i*29;g.fill(l+6,y,r-6,y+26,entrance.hover("row:"+i,mx>=l+6&&mx<r-6&&my>=y&&my<y+26,0xff302a3b,0xff4c405a));g.text(font,trim(m.track().title(),r-l-90),l+11,y+4,0xfff5edf8,false);g.text(font,trim(m.track().artist()+" • "+time(m.position()),r-l-90),l+11,y+15,0xffc0b4d0,false);g.text(font,"Play",r-64,y+9,0xffc7e3bd,false);g.text(font,"×",r-18,y+9,0xffd8aab7,false);}}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){if(e.button()!=1)return true;if(e.y()<29&&e.x()>r()-45){MenuChrome.click(minecraft);onClose();return true;}int i=(int)Math.floor((e.y()-46)/29);var list=marks.all();if(e.x()>=l()+6&&e.x()<r()-6&&i>=0&&i<slots()&&first+i<list.size()){MenuChrome.click(minecraft);var m=list.get(first+i);if(e.x()>=r()-27)marks.toggle(m.track(),m.position());else{onClose();play.accept(m);}}return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){if(v!=0)first=Math.max(0,Math.min(Math.max(0,marks.all().size()-slots()),first+(v<0?3:-3)));return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
