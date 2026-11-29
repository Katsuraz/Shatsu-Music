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
    private final Minecraft mc;
    private final ThreadPoolExecutor workers=new ThreadPoolExecutor(3,3,0,TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(24),r->{Thread t=new Thread(r,"Shatsu artwork");t.setDaemon(true);return t;});
    private record Entry(Identifier id,int accent,io.github.katsuraz.shatsu.artwork.AlbumPalette palette){}
    private final LinkedHashMap<String,Entry> entries=new LinkedHashMap<>(64,.75f,true);
    private final Set<String> pending=new HashSet<>();private final Map<String,Long> failed=new HashMap<>();
    private boolean closed;
    private long generation;
    ArtworkTextures(Minecraft mc){this.mc=mc;workers.setKeepAliveTime(15,TimeUnit.SECONDS);workers.allowCoreThreadTimeOut(true);}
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
            try{Artwork.Image image=catalogCover?DISK.get(url):null;if(image==null){image=Artwork.download(url);if(catalogCover)DISK.put(url,image);}completed=new Prepared(image,io.github.katsuraz.shatsu.artwork.AlbumPalette.extract(image.pixels()));if(catalogCover)remember(url,completed);}catch(Exception ignored){}
            Prepared result=completed;
            mc.execute(()->finish(url,epoch,result));
        });}catch(RejectedExecutionException e){pending.remove(url);}
    }
    private void finish(String url,long epoch,Prepared prepared){
        if(closed||epoch!=generation)return;
        pending.remove(url);
        if(prepared==null){if(failed.size()>=128)failed.clear();failed.put(url,System.nanoTime()+30_000_000_000L);return;}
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
            entries.put(url,new Entry(id,image.accent(),prepared.palette()));while(entries.size()>128){var first=entries.entrySet().iterator().next();mc.getTextureManager().release(first.getValue().id());entries.remove(first.getKey());}
        }catch(RuntimeException|LinkageError e){
            if(texture!=null)texture.close();else if(nativeImage!=null)nativeImage.close();
            if(failed.size()>=128)failed.clear();failed.put(url,System.nanoTime()+30_000_000_000L);
        }
    }
    boolean ready(String url){return entries.containsKey(url);}
    boolean draw(GuiGraphicsExtractor g,String url,int x,int y,int size){return draw(g,url,x,y,size,255);}
    boolean draw(GuiGraphicsExtractor g,String url,int x,int y,int size,int alpha){
        Entry e=entries.get(url);
        if(e==null){request(url);return false;}
        g.blit(RenderPipelines.GUI_TEXTURED,e.id(),x,y,0f,0f,size,size,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,(Math.max(0,Math.min(255,alpha))<<24)|0xffffff);
        return true;
    }
    io.github.katsuraz.shatsu.artwork.AlbumPalette palette(String url){Entry e=entries.get(url);return e==null?null:e.palette();}
    int accent(String url){Entry e=entries.get(url);return e==null?0xffb89be6:e.accent();}
    void clear(){
        generation++;workers.getQueue().clear();pending.clear();failed.clear();
        for(Entry e:entries.values())mc.getTextureManager().release(e.id());
        entries.clear();
    }
    @Override public void close(){if(closed)return;closed=true;workers.shutdownNow();clear();}
}
