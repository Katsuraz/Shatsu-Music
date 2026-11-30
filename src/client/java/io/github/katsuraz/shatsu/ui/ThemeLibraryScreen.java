package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.settings.DesignProfiles;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import io.github.katsuraz.shatsu.core.ScrollList;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
final class ThemeLibraryScreen extends AuxiliaryScreen {
    private final DesignProfiles profiles;private final Supplier<LyricDisplay.Preferences> current;private final Consumer<LyricDisplay.Preferences> apply;private final ScreenMotion entrance;private final ScrollList scroll=new ScrollList();
    private List<DesignProfiles.Slot> rows=List.of();private int selected;private boolean busy,removed;private String notice="",armed="";private EditBox name;
    ThemeLibraryScreen(SearchScreen parent,DesignProfiles profiles,Supplier<LyricDisplay.Preferences> current,Consumer<LyricDisplay.Preferences> apply){super(Component.literal("Theme library"),parent);this.profiles=profiles;this.current=current;this.apply=apply;entrance=new ScreenMotion(parent);}
    private int l(){return Math.max(8,(vw()-500)/2);}private int r(){return vw()-l();}private int slots(){return Math.max(1,(vh()-140)/26);}
    @Override protected void init(){removed=false;canvas=io.github.katsuraz.shatsu.core.MenuViewport.fit(width,height);name=new EditBox(font,l()+12,38,Math.max(40,r()-l()-24),20,Component.literal("Theme name"));name.setMaxLength(48);addRenderableWidget(name);if(row()!=null)name.setValue(row().name());refresh();}
    private DesignProfiles.Slot row(){return selected<rows.size()?rows.get(selected):null;}
    private void refresh(){if(busy)return;busy=true;CompletableFuture.supplyAsync(profiles::slots).whenComplete((v,e)->minecraft.execute(()->{busy=false;if(removed)return;if(e!=null){notice="Could not read profiles";return;}rows=v;name.setValue(row()==null?"":row().name());}));}
    private void operation(String message,Supplier<Boolean> task){if(busy)return;busy=true;armed="";CompletableFuture.supplyAsync(()->{boolean ok=task.get();return new Result(ok,profiles.slots());}).whenComplete((v,e)->minecraft.execute(()->{busy=false;if(removed)return;if(e!=null){notice="Operation failed";return;}rows=v.rows();notice=v.ok()?message:"Operation failed; existing files preserved";if(v.ok()&&row()!=null)name.setValue(row().name());}));}
    private record Result(boolean ok,List<DesignProfiles.Slot> rows){}
    private void label(GuiGraphicsExtractor g,String s,int x,int y,int width,int color){g.text(font,styled(font.plainSubstrByWidth(s,Math.max(1,width))),x,y,color,false);}
    private void btn(GuiGraphicsExtractor g,String s,int x,int y,int r,int b,int mx,int my){MenuChrome.round(g,x,y,r,b,entrance.hover(s,mx>=x&&mx<r&&my>=y&&my<b,0xff393343,0xff554867));var c=styled(font.plainSubstrByWidth(s,Math.max(1,r-x-6)));g.text(font,c,x+(r-x-font.width(c))/2,(y+b-9)/2,0xfff6eff9,false);}
    @Override protected void drawPage(GuiGraphicsExtractor g,int mx,int my,float partial){entrance.frame(0);int l=l(),r=r(),w=r-l-24;MenuChrome.round(g,l,8,r,vh()-8,0xf5000000|(background()&0xffffff));label(g,"Custom theme library",l+12,18,r-l-80,0xfff6eff9);btn(g,"Back",r-58,12,r-8,32,mx,my);name.extractRenderState(g,mx,my,partial);
        String[] actions={armed.equals("save")?"Confirm":"Save current","Load","Rename",armed.equals("delete")?"Confirm":"Delete","Export","Import"};for(int i=0;i<actions.length;i++){int x=l+12+(i%3)*w/3,y=64+(i/3)*24;btn(g,actions[i],x,y,l+12+(i%3+1)*w/3-4,y+20,mx,my);}
        int top=116,end=vh()-24;scroll.animate(rows.size(),slots(),entrance.delta());if(!motion())scroll.snap();g.enableScissor(l+8,top,r-8,end);try{for(int i=0;i<=slots()&&scroll.visualFirst()+i<rows.size();i++){int at=scroll.visualFirst()+i,y=top+i*26-scroll.pixelOffset(26);var p=rows.get(at);MenuChrome.round(g,l+10,y,r-10,y+23,at==selected?io.github.katsuraz.shatsu.artwork.Artwork.mix(background(),accent(),.32f):0xff302b39);label(g,(at+1)+". "+p.name(),l+17,y+7,r-l-125,0xfff2ebfa);label(g,p.invalid()?"Invalid":p.occupied()?"Saved":"Empty",r-76,y+7,64,accent());}}finally{g.disableScissor();}MenuChrome.scroll(g,scroll,rows.size(),slots(),r-5,top,end,accent());label(g,busy?"Working...":notice,l+12,vh()-19,r-l-24,accent());}
    private void act(int i){var p=row();if(busy||p==null)return;int slot=selected;String n=name.getValue().strip();switch(i){
        case 0->{if(p.invalid()){notice="Invalid file preserved";return;}if(n.isEmpty()){notice="Enter a name";return;}if(p.occupied()&&!armed.equals("save")){armed="save";notice="Confirm replacing this profile";return;}var prefs=current.get();operation("Theme saved",()->profiles.saveNamed(slot,n,prefs,p.occupied()));}
        case 1->{if(!p.occupied())return;busy=true;armed="";CompletableFuture.supplyAsync(()->profiles.load(slot)).whenComplete((v,e)->minecraft.execute(()->{busy=false;if(removed)return;if(e!=null||v==null){notice="Cannot load profile";return;}apply.accept(v);notice="Theme applied";minecraft.gui.setScreen(owner);}));}
        case 2->{if(p.occupied()&&!n.isEmpty())operation("Renamed",()->profiles.rename(slot,n));}
        case 3->{if(!p.occupied())return;if(!armed.equals("delete")){armed="delete";notice="Confirm deleting this profile";return;}operation("Deleted",()->profiles.delete(slot));}
        case 4->{if(p.occupied())operation("Saved profiles/export.json",()->profiles.exportSlot(slot));}
        case 5->{if(p.occupied()||p.invalid()){notice="Select an empty slot to import";return;}operation("Imported profiles/import.json",()->profiles.importSlot(slot));}
    }}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){var e=local(event);if(e.button()!=1)return true;double x=e.x(),y=e.y();int l=l(),r=r(),w=r-l-24;if(x>=r-58&&y>=12&&y<32){onClose();return true;}if(y>=38&&y<58)return super.mouseClicked(e,doubled);if(x>=l+12&&x<r-12&&y>=64&&y<108){int col=Math.min(2,(int)((x-l-12)*3/w)),line=(int)((y-64)/24);if((y-64)%24<20){MenuChrome.click(minecraft);act(line*3+col);}return true;}if(!busy&&x>=l+10&&x<r-10&&y>=116&&y<vh()-24){int i=scroll.rowAt(y,116,26);if(i>=0&&i<rows.size()){MenuChrome.click(minecraft);selected=i;armed="";name.setValue(row().name());}return true;}return true;}
    @Override public boolean mouseScrolled(double x,double y,double h,double v){scroll.wheel(v,rows.size(),slots());return true;}
    @Override public void removed(){removed=true;}
    @Override public void onClose(){minecraft.gui.setScreen(owner);}
}
