package io.github.katsuraz.shatsu.audio;
import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.extensibility.*;
import org.objectweb.asm.tree.ClassNode;
import java.util.*;

public final class PhysicsMixinGate implements IMixinConfigPlugin {
    public static boolean compatible(){
        var loader=FabricLoader.getInstance();
        return !loader.isModLoaded("kangetsulyrics")&&loader.getModContainer("sound_physics_remastered")
            .map(m->m.getMetadata().getVersion().getFriendlyString().equals("1.5.4+26.3")).orElse(false);
    }
    public static String reason(){var loader=FabricLoader.getInstance();if(loader.isModLoaded("kangetsulyrics"))return "Kangetsu coexistence (native capture reserved)";return loader.getModContainer("sound_physics_remastered").map(m->"Unsupported SPR: "+m.getMetadata().getVersion().getFriendlyString()).orElse("Sound Physics not installed");}
    public void onLoad(String p){}
    public String getRefMapperConfig(){return null;}
    public boolean shouldApplyMixin(String target,String mixin){return compatible();}
    public void acceptTargets(Set<String> mine,Set<String> others){}
    public List<String> getMixins(){return null;}
    public void preApply(String target,ClassNode node,String mixin,IMixinInfo info){}
    public void postApply(String target,ClassNode node,String mixin,IMixinInfo info){}
}
