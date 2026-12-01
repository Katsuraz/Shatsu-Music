package io.github.katsuraz.shatsu.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import java.lang.reflect.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Optional isolated MCEF browser. Uses native browser input, never reads account credentials/cookies. */
public final class BrowserWindow extends Screen {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    private boolean textInputActive,inputWarning,keySeen,charSeen;
    private int lastMouseX=-1,lastMouseY=-1;
    private Object textManager;
    private Method textFocus;
    private final Screen parent;private ScreenMotion entrance;private final MarqueeText marquee=new MarqueeText();
    private final Consumer<String> play;
    private final io.github.katsuraz.shatsu.browser.AdProtection protection;
    private io.github.katsuraz.shatsu.browser.McefTransport transport;
    private final io.github.katsuraz.shatsu.audio.AcousticProfile acoustics;
    private io.github.katsuraz.shatsu.audio.AcousticUpdates audioUpdates;
    private long lastProbe,attempt;private boolean probing;
    private Object browser,cef;
    private boolean closed,down,focus,failed,opening;
    private final java.util.Map<Integer,KeyEvent> pressedKeys=new java.util.LinkedHashMap<>();private MouseButtonEvent pressedMouse;
    private int left,top,right,bottom,pxW,pxH;
    private io.github.katsuraz.shatsu.core.MenuViewport viewport=io.github.katsuraz.shatsu.core.MenuViewport.fit(640,360);
    private MouseButtonEvent logical(MouseButtonEvent e){return new MouseButtonEvent(viewport.logical(e.x()),viewport.logical(e.y()),e.buttonInfo());}
    private int accent(){return parent instanceof SearchScreen s?s.chromeAccent():0xffb89be6;}
    private int bg(){return parent instanceof SearchScreen s?s.chromeBackground():0xff30263f;}
    private String status="Opening YouTube Music…";
    private Method texture,focusMethod,move,click,release,wheel,key,up,typed,close;
    BrowserWindow(Screen parent,Consumer<String> play,io.github.katsuraz.shatsu.browser.AdProtection protection,io.github.katsuraz.shatsu.audio.AcousticProfile acoustics){super(Component.literal("Shatsu • YouTube Music"));this.parent=parent;this.play=play;this.protection=protection;this.acoustics=acoustics;}
    @Override protected void init(){
        viewport=io.github.katsuraz.shatsu.core.MenuViewport.fit(width,height);int size=parent instanceof SearchScreen page?page.chromeMenuSize():0;int w=io.github.katsuraz.shatsu.core.PlayerLayout.menuWidth(viewport.width(),size),h=io.github.katsuraz.shatsu.core.PlayerLayout.menuHeight(viewport.height(),size);
        left=(viewport.width()-w)/2;top=(viewport.height()-h)/2;right=left+w;bottom=top+h;
        pxW=Math.max(1,(w-12)*2);pxH=Math.max(1,(h-58)*2);
        if(browser!=null){try{call(browser,"resize",pxW,pxH);lastMouseX=lastMouseY=-1;if(focus)pageFocus(true);}catch(Exception e){fail();}return;}
        if(closed||failed||opening)return;opening=true;long token=++attempt;
        try{
            transport=new io.github.katsuraz.shatsu.browser.McefTransport(minecraft::execute,protection);
            transport.open("https://music.youtube.com/").whenComplete((ignored,error)->minecraft.execute(()->{
                if(closed||token!=attempt)return;opening=false;
                if(error!=null){fail();return;}
                try{
                    Class<?> b=Class.forName("net.dimaskama.mcef.api.MCEFBrowser");
                    browser=transport.browserHandle();if(browser==null)throw new IllegalStateException("browser unavailable");
                    cef=b.getMethod("getCefBrowser").invoke(browser);b.getMethod("resize",int.class,int.class).invoke(browser,pxW,pxH);
                    texture=b.getMethod("getTextureView");focusMethod=b.getMethod("setFocus",boolean.class);
                    move=b.getMethod("onMouseMoved",int.class,int.class);click=b.getMethod("onMouseClicked",MouseButtonEvent.class,boolean.class);release=b.getMethod("onMouseReleased",MouseButtonEvent.class);
                    wheel=b.getMethod("onMouseScrolled",int.class,int.class,double.class);key=b.getMethod("onKeyPressed",KeyEvent.class);up=b.getMethod("onKeyReleased",KeyEvent.class);typed=b.getMethod("onCharTyped",CharacterEvent.class);close=b.getMethod("close");
                    audioUpdates=new io.github.katsuraz.shatsu.audio.AcousticUpdates(transport,acoustics);audioUpdates.start();
                    status="Click the page to type • select a song, then Play in Shatsu";
                }catch(Exception|LinkageError e){fail();}
            }));
        }catch(Exception|LinkageError e){fail();}
    }
    private void fail(){opening=false;failed=true;status="Browser unavailable • Reload to retry";pageFocus(false);dispose();}
    private void dispose(){attempt++;probing=false;if(audioUpdates!=null){audioUpdates.close();audioUpdates=null;}browser=null;cef=null;var t=transport;transport=null;if(t!=null)t.close();}
    @Override public void tick(){super.tick();long now=System.nanoTime();if(browser!=null&&transport!=null&&!probing&&now-lastProbe>=2_000_000_000L){lastProbe=now;probing=true;long token=attempt;long epoch=io.github.katsuraz.shatsu.browser.AccountProfile.epoch();transport.evaluate(io.github.katsuraz.shatsu.browser.AccountProfile.SCRIPT).whenComplete((raw,error)->minecraft.execute(()->{if(closed||token!=attempt)return;probing=false;if(error==null)io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.BROWSER,raw,epoch);}));}}
    private static boolean match(Class<?>[] types,Object[] args){
        if(types.length!=args.length)return false;
        for(int i=0;i<args.length;i++){
            var t=types[i];if(t.isPrimitive())t=t==int.class?Integer.class:t==boolean.class?Boolean.class:t==float.class?Float.class:t==double.class?Double.class:t;
            if(args[i]==null?types[i].isPrimitive():!t.isInstance(args[i]))return false;
        }return true;
    }
    private static Object call(Object o,String name,Object... args)throws Exception{
        Class<?> type=o instanceof Class<?> c?c:o.getClass();
        for(Method m:type.getMethods())if(m.getName().equals(name)&&match(m.getParameterTypes(),args)){m.trySetAccessible();return m.invoke(o instanceof Class<?>?null:o,args);}
        throw new NoSuchMethodException(name);
    }
    private static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static Object constant(String type,String name)throws Exception{return Class.forName(type).getField(name).get(null);}
    private static Object make(String name,Object... args)throws Exception{
        for(Constructor<?> c:Class.forName(name).getConstructors())if(match(c.getParameterTypes(),args))return c.newInstance(args);
        throw new NoSuchMethodException(name);
    }
    private boolean in(double x,double y){return x>=left+6&&x<right-6&&y>=top+30&&y<bottom-28;}
    private int x(double x){return (int)Math.max(0,Math.min(pxW-1,(x-left-6)*2));}
    private int y(double y){return (int)Math.max(0,Math.min(pxH-1,(y-top-30)*2));}
    private MouseButtonEvent translated(MouseButtonEvent e){return new MouseButtonEvent(x(e.x()),y(e.y()),e.buttonInfo());}
    private void send(Method m,Object... args){
        if(browser==null||m==null)return;
        try{m.invoke(browser,args);}
        catch(Exception|LinkageError e){
            status="Browser input failed • click page to retry";
            if(!inputWarning){inputWarning=true;LOG.warn("Shatsu browser input forwarding failed: {} ({})",m.getName(),e.getClass().getSimpleName());}
        }
    }
    /** SDL text input is separate from Chromium focus in Minecraft 26.3. */
    private void pageFocus(boolean enabled){
        if(!enabled){for(var e:pressedKeys.values())if(!editKey(e,false))send(up,e);pressedKeys.clear();if(pressedMouse!=null)send(release,pressedMouse);pressedMouse=null;down=false;}
        focus=enabled&&browser!=null;
        try{
            if(textManager==null&&focus){
                textManager=minecraft.getClass().getMethod("textInputManager").invoke(minecraft);
                textFocus=textManager.getClass().getMethod("onTextInputFocusChange",Object.class,boolean.class);
            }
            if(textFocus!=null&&(focus||textInputActive)){
                textFocus.invoke(textManager,this,focus);textInputActive=focus;
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){
            if(!inputWarning){inputWarning=true;LOG.warn("Shatsu Minecraft text-input focus unavailable ({})",e.getClass().getSimpleName());}
        }
        if(browser!=null)send(focusMethod,focus);
        if(focus)status=textInputActive?"Keyboard active • Play in Shatsu to return":"Page focused • Minecraft text-input unavailable";
    }
    private void mouseAt(double mx,double my){
        int px=x(mx),py=y(my);
        if(px==lastMouseX&&py==lastMouseY)return;
        lastMouseX=px;lastMouseY=py;send(move,px,py);
    }
    private void nav(String name){if(cef!=null)try{call(cef,name);}catch(Exception e){status="Navigation unavailable";}}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float p){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float p){var pose=g.pose();pose.pushMatrix();pose.scale(viewport.scale(),viewport.scale());try{extractScaled(g,viewport.pixel(mx),viewport.pixel(my),p);}finally{pose.popMatrix();}}
    private void extractScaled(GuiGraphicsExtractor g,int mx,int my,float p){if(entrance==null)entrance=new ScreenMotion(parent);entrance.frame(0);hoverX=mx;hoverY=my;
        g.fillGradient(left,top,right,bottom,bg(),0xff151018);entrance.reveal(g,left,top,right,top+28,accent());
        button(g,left+6,top+5,left+34,"Back");button(g,left+38,top+5,left+66,"Next");button(g,left+70,top+5,left+112,"Reload");
        button(g,right-124,top+5,right-34,"Play in Shatsu");button(g,right-30,top+5,right-6,"×");
        if(browser!=null&&!failed){
            try{
                Object view=texture.invoke(browser);
                if(view!=null){
                    Object pipeline=constant("net.minecraft.client.renderer.RenderPipelines","GUI_TEXTURED");
                    Object sampler=call(call(Class.forName("com.mojang.blaze3d.systems.RenderSystem"),"getSamplerCache"),"getClampToEdge",constant("com.mojang.renderpearl.api.textures.FilterMode","LINEAR"));
                    Object setup=call(Class.forName("net.minecraft.client.gui.render.TextureSetup"),"singleTexture",view,sampler);
                    Object pose=make("org.joml.Matrix3x2f",call(g,"pose"));
                    Object scissor=call(field(g,"scissorStack"),"peek");
                    Object render=make("net.minecraft.client.renderer.state.gui.BlitRenderState",pipeline,setup,pose,left+6,top+30,right-6,bottom-28,0f,1f,0f,1f,-1,scissor);
                    call(field(g,"guiRenderState"),"addGuiElement",render);
                    if(in(mx,my)||down)mouseAt(mx,my);
                }
            }catch(Exception|LinkageError e){fail();}
        }
        var f=protection.view();String flag=!f.enabled()?"Filter OFF":f.scriptRunning()?"Filter active":f.state()==io.github.katsuraz.shatsu.browser.AdProtection.State.UNAVAILABLE?"Filter unavailable":"Filter pending";
        marquee.draw(g,font,Component::literal,flag+" • Account: "+io.github.katsuraz.shatsu.browser.AccountProfile.label(io.github.katsuraz.shatsu.browser.AccountProfile.Source.BROWSER)+" • "+status,left+9,bottom-17,Math.max(10,right-left-20),0xffdac8ed,false,false,entrance.enabled());
    }
    private int hoverX,hoverY;
    private void button(GuiGraphicsExtractor g,int x,int y,int r,String s){
        var style=parent instanceof SearchScreen main?main.chromeStyle():io.github.katsuraz.shatsu.core.MenuStyle.of(bg(),accent(),0xfff5eaff);
        MenuChrome.button(g,font,label->parent instanceof SearchScreen main?main.chromeText(label):Component.literal(label),marquee,style,entrance,new io.github.katsuraz.shatsu.core.PlayerLayout.Rect(x,y,r,y+20),s,hoverX,hoverY,true,false);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){
        e=logical(e);
        if(e.y()>=top+5&&e.y()<top+25&&(e.button()==1||e.button()==0)){
            pageFocus(false);
            if(e.x()>=right-30&&e.x()<right-6){MenuChrome.click(minecraft);onClose();return true;}
            if(e.x()>=right-124&&e.x()<right-34){
                MenuChrome.click(minecraft);try{String id=io.github.katsuraz.shatsu.browser.YoutubeLinks.videoId(String.valueOf(call(cef,"getURL")));if(id.isEmpty()){status="Open a song watch page first";return true;}onClose();play.accept(id);}
                catch(Exception ex){status="No playable video URL";}return true;
            }
            if(e.x()>=left+6&&e.x()<left+34){MenuChrome.click(minecraft);nav("goBack");return true;}
            if(e.x()>=left+38&&e.x()<left+66){MenuChrome.click(minecraft);nav("goForward");return true;}
            if(e.x()>=left+70&&e.x()<left+112){MenuChrome.click(minecraft);if(failed){failed=false;status="Retrying browser…";init();}else nav("reload");return true;}
        }
        if(in(e.x(),e.y())&&browser!=null){pageFocus(true);down=true;lastMouseX=lastMouseY=-1;mouseAt(e.x(),e.y());pressedMouse=translated(e);send(click,pressedMouse,doubled);return true;}
        pageFocus(false);return false;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){e=logical(e);if(down){down=false;pressedMouse=null;send(release,translated(e));return true;}return false;}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){e=logical(e);if(down){mouseAt(e.x(),e.y());return true;}return false;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){x=viewport.logical(x);y=viewport.logical(y);if(in(x,y)){send(wheel,x(x),y(y),vertical);return true;}return false;}
    /** Chromium raw editing keys avoid relying on a character event for deletion. */
    private boolean editKey(KeyEvent e,boolean pressed){int scan=e.key();if(scan!=42&&scan!=76||cef==null)return false;try{var dev=call(cef,"getDevToolsClient");if(dev==null)return false;String name=scan==42?"Backspace":"Delete";int code=scan==42?8:46;int mods=(e.hasShiftDown()?8:0)|(e.hasControlDown()?2:0);var json=new com.google.gson.JsonObject();json.addProperty("type",pressed?"rawKeyDown":"keyUp");json.addProperty("key",name);json.addProperty("code",name);json.addProperty("windowsVirtualKeyCode",code);json.addProperty("modifiers",mods);Object result=call(dev,"executeDevToolsMethod","Input.dispatchKeyEvent",json.toString());if(result instanceof java.util.concurrent.CompletionStage<?> stage)stage.exceptionally(err->{LOG.debug("Browser edit key unavailable",err);return null;});return true;}catch(Exception|LinkageError ex){return false;}}
    @Override public boolean keyPressed(KeyEvent e){if(e.isEscape()){onClose();return true;}if(focus){if(!keySeen){keySeen=true;LOG.info("Shatsu browser received keyboard event");}pressedKeys.put(e.key(),e);if(!editKey(e,true))send(key,e);return true;}return super.keyPressed(e);}
    @Override public boolean keyReleased(KeyEvent e){if(focus){if(pressedKeys.remove(e.key())!=null&&!editKey(e,false))send(up,e);return true;}return super.keyReleased(e);}
    @Override public boolean charTyped(CharacterEvent e){if(focus){if(!charSeen){charSeen=true;LOG.info("Shatsu browser received text-input event");}send(typed,e);return true;}return super.charTyped(e);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void removed(){pageFocus(false);closed=true;dispose();}
}
