package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.ContextPlaylists;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import java.util.*;
/** Client-side activity intent sampled from actual game interactions. */
public final class MusicContext {
    private long mining,combat,building;private String world="",biome="",activity="Exploring";
    public void register(){
        AttackBlockCallback.EVENT.register((p,w,h,pos,dir)->{if(p==Minecraft.getInstance().player)mining=System.nanoTime();return InteractionResult.PASS;});
        AttackEntityCallback.EVENT.register((p,w,h,e,hit)->{if(p==Minecraft.getInstance().player)combat=System.nanoTime();return InteractionResult.PASS;});
        UseBlockCallback.EVENT.register((p,w,h,hit)->{if(p==Minecraft.getInstance().player&&p.getItemInHand(h).getItem() instanceof net.minecraft.world.item.BlockItem)building=System.nanoTime();return InteractionResult.PASS;});
    }
    public void sample(Minecraft mc,long now){
        if(mc.level==null||mc.player==null){world=biome="";activity="Exploring";mining=combat=building=0;return;}
        var server=mc.getCurrentServer();var local=mc.getSingleplayerServer();world=local!=null?"World: "+local.getWorldData().getLevelName():server!=null?"Server: "+server.ip:"Dimension: "+mc.level.dimension().identifier();
        biome="Biome: "+mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k->k.identifier().toString()).orElse("unknown");
        activity=now-combat<15_000_000_000L&&combat!=0?"Combat":now-mining<12_000_000_000L&&mining!=0?"Mining":now-building<12_000_000_000L&&building!=0?"Building":"Exploring";
    }
    public List<String> active(){return world.isEmpty()?List.of():List.of("Activity: "+activity,biome,world);}
    public List<String> editable(){var out=new ArrayList<String>();if(!world.isEmpty())out.add(world);if(!biome.isEmpty())out.add(biome);for(String a:List.of("Exploring","Mining","Building","Combat"))out.add("Activity: "+a);return out;}
}
