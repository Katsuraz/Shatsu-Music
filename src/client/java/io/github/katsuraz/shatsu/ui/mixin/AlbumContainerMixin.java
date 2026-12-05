package io.github.katsuraz.shatsu.ui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.ui.VanillaAlbumChrome;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Decorate only the verified vanilla background draw, before items, player model and labels. */
@Mixin({InventoryScreen.class,CreativeModeInventoryScreen.class,ContainerScreen.class,CraftingScreen.class,AbstractFurnaceScreen.class,MerchantScreen.class,ItemCombinerScreen.class,EnchantmentScreen.class,CrafterScreen.class,BeaconScreen.class,BrewingStandScreen.class,CartographyTableScreen.class,DispenserScreen.class,GrindstoneScreen.class,HopperScreen.class,LoomScreen.class,ShulkerBoxScreen.class,StonecutterScreen.class})
abstract class AlbumContainerMixin {
    private static final Logger LOGGER=LoggerFactory.getLogger("Shatsu/MinecraftUI");
    private static final Set<String> LOGGED=ConcurrentHashMap.newKeySet();
    @WrapOperation(method="extractBackground",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"),require=0)
    private void shatsu$container(GuiGraphicsExtractor g,RenderPipeline pipeline,Identifier texture,int x,int y,float u,float v,int w,int h,int tw,int th,Operation<Void> original){
        original.call(g,pipeline,texture,x,y,u,v,w,h,tw,th);
        int color=VanillaAlbumChrome.style().container();
        String screen=getClass().getName(),textureId=texture.toString();
        if(LOGGED.add(screen+"|"+textureId))LOGGER.info("Minecraft container draw hook reached: screen={}, texture={}, materialAlpha={}",screen,textureId,color>>>24);
        if(color==0||w<16||h<16||!AlbumSync.container(screen)||!AlbumSync.containerTexture(textureId))return;
        // Keep the vanilla panel and all semantic slot/recipe layers intact; glaze only its broad surface.
        int left=x+2,top=y+2,right=x+w-2,bottom=y+h-2;
        int body=AlbumSync.glassFill(color,false);
        int shine=AlbumSync.glassShine(color);
        int rim=AlbumSync.glassEdge(color);
        round(g,left,top,right,bottom,6,body);
        if(shine!=0&&right-left>12&&bottom-top>14)
            g.fillGradient(left+5,top+1,right-5,top+Math.min(9,(bottom-top)/3),shine,0);
        if(rim!=0&&right-left>12&&bottom-top>10){
            round(g,left+5,bottom-3,right-5,bottom-1,2,rim);
            g.fill(left+6,top+1,right-6,top+2,AlbumSync.glassShine(color));
        }
    }
    private static void round(GuiGraphicsExtractor g,int x,int y,int right,int bottom,int radius,int color){
        if(right<=x||bottom<=y)return;
        int r=Math.max(0,Math.min(radius,Math.min((right-x)/2,(bottom-y)/2)));
        g.fill(x,y+r,right,bottom-r,color);
        for(int i=0;i<r;i++){
            int inset=(int)Math.ceil(r-Math.sqrt(Math.max(0,r*r-(r-i-.5)*(r-i-.5))));
            g.fill(x+inset,y+i,right-inset,y+i+1,color);
            g.fill(x+inset,bottom-i-1,right-inset,bottom-i,color);
        }
    }

}
