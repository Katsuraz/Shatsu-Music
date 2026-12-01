package io.github.katsuraz.shatsu.ui;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.katsuraz.shatsu.artwork.Artwork;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Per-screen bounded texture cache. Upload/release on the client thread only. */
final class ArtworkTextures implements AutoCloseable {
    private static final AtomicLong IDS=new AtomicLong();
    private static final io.github.katsuraz.shatsu.artwork.CoverCache DISK=new io.github.katsuraz.shatsu.artwork.CoverCache(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/covers"));
    private record Prepared(Artwork.Image image,io.github.katsuraz.shatsu.artwork.AlbumPalette palette){}
    private static final LinkedHashMap<String,Prepared> HOT=new LinkedHashMap<>(96,.75f,true);
    private static synchronized Prepared hot(String url){return HOT.get(url);}
    private static synchronized void remember(String url,Prepared image){HOT.put(url,image);while(HOT.size()>96)HOT.remove(HOT.keySet().iterator().next());}
    // Deduplicate concurrent catalog requests across menu, HUD and palette feed.
    // Only bounded artwork workers enter this path, never the client render thread.
    private static final ConcurrentHashMap<String,CompletableFuture<Prepared>> LOADING=new ConcurrentHashMap<>();
    private static Prepared prepareCover(String url) throws Exception {
        Prepared ready=hot(url);if(ready!=null)return ready;
        var mine=new CompletableFuture<Prepared>();
        var existing=LOADING.putIfAbsent(url,mine);
        if(existing!=null)return existing.get();
        try{
            ready=hot(url);
            if(ready==null){Artwork.Image image=DISK.get(url);if(image==null){image=Artwork.download(url);DISK.put(url,image);}
                ready=new Prepared(image,io.github.katsuraz.shatsu.artwork.AlbumPalette.extract(image.pixels()));remember(url,ready);}
            mine.complete(ready);return ready;
        }catch(Exception|Error failure){mine.completeExceptionally(failure);throw failure;}
        finally{LOADING.remove(url,mine);}
    }
    private final Minecraft mc;
    private final ThreadPoolExecutor workers;
    private record Entry(Identifier id,int accent,io.github.katsuraz.shatsu.artwork.AlbumPalette palette){}
    private final LinkedHashMap<String,Entry> entries=new LinkedHashMap<>(64,.75f,true);
    private final Set<String> pending=new HashSet<>();private final Map<String,Long> failed=new HashMap<>();
    private volatile boolean closed;
    private volatile long generation;
    private final int capacity;private final boolean paletteOnly;
    ArtworkTextures(Minecraft mc){this(mc,128,2);}
    ArtworkTextures(Minecraft mc,int capacity,int concurrency){this(mc,capacity,concurrency,false);}
    ArtworkTextures(Minecraft mc,int capacity,int concurrency,boolean paletteOnly){this.mc=mc;this.paletteOnly=paletteOnly;this.capacity=Math.max(4,Math.min(128,capacity));workers=new ThreadPoolExecutor(concurrency,concurrency,15,TimeUnit.SECONDS,new ArrayBlockingQueue<>(24),r->{Thread t=new Thread(r,"Shatsu artwork");t.setDaemon(true);return t;});workers.allowCoreThreadTimeOut(true);}
    void request(String raw){request(raw,false);}
    void requestCover(String raw){request(raw,true);}
    private void request(String raw,boolean catalogCover){
        String url=Artwork.allowed(raw);
        if(closed||url.isEmpty()||entries.containsKey(url)||pending.contains(url)||System.nanoTime()<failed.getOrDefault(url,0L)
            ||pending.size()>=24)return;
        long epoch=generation;pending.add(url);
        if(catalogCover){Prepared cached=hot(url);if(cached!=null){finish(url,epoch,cached);return;}}
        try{workers.execute(()->{
            Prepared completed=null;
            try{if(closed||epoch!=generation)return;if(catalogCover){completed=prepareCover(url);}else{Artwork.Image image=Artwork.download(url);completed=new Prepared(image,io.github.katsuraz.shatsu.artwork.AlbumPalette.extract(image.pixels()));}if(closed||epoch!=generation)return;}catch(Exception ignored){}
            Prepared result=completed;
            mc.execute(()->finish(url,epoch,result));
        });}catch(RejectedExecutionException e){pending.remove(url);}
    }
    private void finish(String url,long epoch,Prepared prepared){
        if(closed||epoch!=generation)return;
        pending.remove(url);
        if(prepared==null){if(failed.size()>=128)failed.clear();failed.put(url,System.nanoTime()+30_000_000_000L);return;}
        if(paletteOnly){
            failed.remove(url);entries.put(url,new Entry(null,prepared.image().accent(),prepared.palette()));
            while(entries.size()>capacity)entries.remove(entries.keySet().iterator().next());return;
        }
        Identifier id=Identifier.fromNamespaceAndPath("shatsu_music","artwork/"+IDS.incrementAndGet());
        NativeImage nativeImage=null;DynamicTexture texture=null;
        try{
            nativeImage=new NativeImage(Artwork.SIZE,Artwork.SIZE,false);
            Artwork.Image image=prepared.image();int[] pixels=image.pixels();
            for(int y=0;y<Artwork.SIZE;y++)for(int x=0;x<Artwork.SIZE;x++)
                nativeImage.setPixel(x,y,pixels[y*Artwork.SIZE+x]);
            texture=new DynamicTexture(()->"Shatsu artwork",nativeImage);
            nativeImage=null; // ownership transferred to texture
            mc.getTextureManager().register(id,texture);
            failed.remove(url);entries.put(url,new Entry(id,image.accent(),prepared.palette()));while(entries.size()>capacity){var first=entries.entrySet().iterator().next();mc.getTextureManager().release(first.getValue().id());entries.remove(first.getKey());}
        }catch(RuntimeException|LinkageError e){
            if(texture!=null)texture.close();else if(nativeImage!=null)nativeImage.close();
            if(failed.size()>=128)failed.clear();failed.put(url,System.nanoTime()+30_000_000_000L);
        }
    }
    /** Reuse decoded catalog covers; no extra network request or per-frame image processing. */
    boolean drawBlur(GuiGraphicsExtractor g,String raw,int x,int y,int r,int b,int alpha){
        String url=Artwork.allowed(raw);if(paletteOnly||closed||url.isEmpty()||r<=x||b<=y)return false;
        String key="blur:"+url;Entry e=entries.get(key);
        if(e==null){
            if(!pending.contains(key)&&pending.size()<24&&System.nanoTime()>=failed.getOrDefault(key,0L)){
                Prepared source=hot(url);if(source==null){requestCover(url);return false;}
                pending.add(key);long epoch=generation;
                try{workers.execute(()->{Prepared done=null;try{if(closed||epoch!=generation)return;done=new Prepared(Artwork.blur(source.image()),source.palette());}catch(Exception ignored){}Prepared result=done;mc.execute(()->finish(key,epoch,result));});}catch(RejectedExecutionException ex){pending.remove(key);}
            }return false;
        }
        int side=Math.max(r-x,b-y);g.enableScissor(x,y,r,b);try{g.blit(RenderPipelines.GUI_TEXTURED,e.id(),x+(r-x-side)/2,y+(b-y-side)/2,0f,0f,side,side,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,(Math.max(0,Math.min(255,alpha))<<24)|0xffffff);}finally{g.disableScissor();}
        return true;
    }
    boolean ready(String url){return entries.containsKey(Artwork.allowed(url));}
    boolean unavailable(String url){String key=Artwork.allowed(url);return !key.isEmpty()&&System.nanoTime()<failed.getOrDefault(key,0L);}
    boolean draw(GuiGraphicsExtractor g,String url,int x,int y,int size){return draw(g,url,x,y,size,255);}
    boolean draw(GuiGraphicsExtractor g,String url,int x,int y,int size,int alpha){
        if(paletteOnly||closed)return false;
        Entry e=entries.get(Artwork.allowed(url));
        if(e==null){requestCover(url);return false;}
        g.blit(RenderPipelines.GUI_TEXTURED,e.id(),x,y,0f,0f,size,size,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,(Math.max(0,Math.min(255,alpha))<<24)|0xffffff);
        return true;
    }
    io.github.katsuraz.shatsu.artwork.AlbumPalette palette(String url){Entry e=entries.get(Artwork.allowed(url));return e==null?null:e.palette();}
    int accent(String url){Entry e=entries.get(Artwork.allowed(url));return e==null?0xffb89be6:e.accent();}
    void clear(){
        generation++;workers.getQueue().clear();pending.clear();failed.clear();
        for(Entry e:entries.values())if(e.id()!=null)mc.getTextureManager().release(e.id());
        entries.clear();
    }
    @Override public void close(){if(closed)return;closed=true;workers.shutdownNow();clear();}
}
