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
    private final Minecraft mc;
    private final ThreadPoolExecutor workers=new ThreadPoolExecutor(3,3,0,TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(24),r->{Thread t=new Thread(r,"Shatsu artwork");t.setDaemon(true);return t;});
    private record Entry(Identifier id,int accent){}
    private final LinkedHashMap<String,Entry> entries=new LinkedHashMap<>(64,.75f,true);
    private final Set<String> pending=new HashSet<>();private final Map<String,Long> failed=new HashMap<>();
    private boolean closed;
    private long generation;
    ArtworkTextures(Minecraft mc){this.mc=mc;}
    void request(String raw){
        String url=Artwork.allowed(raw);
        if(closed||url.isEmpty()||entries.containsKey(url)||pending.contains(url)||System.nanoTime()<failed.getOrDefault(url,0L)
            ||pending.size()>=24)return;
        long epoch=generation;pending.add(url);
        try{workers.execute(()->{
            Artwork.Image image=null;
            try{image=Artwork.download(url);}catch(Exception ignored){}
            Artwork.Image completed=image;
            mc.execute(()->finish(url,epoch,completed));
        });}catch(RejectedExecutionException e){pending.remove(url);}
    }
    private void finish(String url,long epoch,Artwork.Image image){
        if(closed||epoch!=generation)return;
        pending.remove(url);
        if(image==null){if(failed.size()>=128)failed.clear();failed.put(url,System.nanoTime()+30_000_000_000L);return;}
        Identifier id=Identifier.fromNamespaceAndPath("shatsu_music","artwork/"+IDS.incrementAndGet());
        NativeImage nativeImage=null;DynamicTexture texture=null;
        try{
            nativeImage=new NativeImage(Artwork.SIZE,Artwork.SIZE,false);
            int[] pixels=image.pixels();
            for(int y=0;y<Artwork.SIZE;y++)for(int x=0;x<Artwork.SIZE;x++)
                nativeImage.setPixel(x,y,pixels[y*Artwork.SIZE+x]);
            texture=new DynamicTexture(()->"Shatsu artwork",nativeImage);
            nativeImage=null; // ownership transferred to texture
            mc.getTextureManager().register(id,texture);
            entries.put(url,new Entry(id,image.accent()));while(entries.size()>128){var first=entries.entrySet().iterator().next();mc.getTextureManager().release(first.getValue().id());entries.remove(first.getKey());}
        }catch(RuntimeException|LinkageError e){
            if(texture!=null)texture.close();else if(nativeImage!=null)nativeImage.close();
            if(failed.size()>=128)failed.clear();failed.put(url,System.nanoTime()+30_000_000_000L);
        }
    }
    boolean draw(GuiGraphicsExtractor g,String url,int x,int y,int size){
        Entry e=entries.get(url);
        if(e==null){request(url);return false;}
        g.blit(RenderPipelines.GUI_TEXTURED,e.id(),x,y,0f,0f,size,size,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,Artwork.SIZE,0xffffffff);
        return true;
    }
    int accent(String url){Entry e=entries.get(url);return e==null?0xffb89be6:e.accent();}
    void clear(){
        generation++;workers.getQueue().clear();pending.clear();failed.clear();
        for(Entry e:entries.values())mc.getTextureManager().release(e.id());
        entries.clear();
    }
    @Override public void close(){if(closed)return;closed=true;workers.shutdownNow();clear();}
}
