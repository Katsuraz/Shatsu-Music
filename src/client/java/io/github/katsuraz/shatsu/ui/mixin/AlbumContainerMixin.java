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

/** Decorate only the verified vanilla background draw, before items, player model and labels. */
@Mixin({InventoryScreen.class,CreativeModeInventoryScreen.class,ContainerScreen.class,CraftingScreen.class,AbstractFurnaceScreen.class,MerchantScreen.class,ItemCombinerScreen.class,EnchantmentScreen.class,CrafterScreen.class,BeaconScreen.class,BrewingStandScreen.class,CartographyTableScreen.class,DispenserScreen.class,GrindstoneScreen.class,HopperScreen.class,LoomScreen.class,ShulkerBoxScreen.class,StonecutterScreen.class})
abstract class AlbumContainerMixin {
    @WrapOperation(method="extractBackground",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"),require=0)
    private void shatsu$container(GuiGraphicsExtractor g,RenderPipeline pipeline,Identifier texture,int x,int y,float u,float v,int w,int h,int tw,int th,Operation<Void> original){
        original.call(g,pipeline,texture,x,y,u,v,w,h,tw,th);
        int color=VanillaAlbumChrome.style().container();
        if(color==0||w<16||h<16||!AlbumSync.container(getClass().getName())||!AlbumSync.containerTexture(texture.toString()))return;
        // Keep the vanilla panel and all semantic slot/recipe layers intact; glaze only its broad surface.
        int left=x+2,top=y+2,right=x+w-2,bottom=y+h-2;
        int body=AlbumSync.glassFill(color,false);
        int shine=AlbumSync.glassShine(color);
        int rim=AlbumSync.glassEdge(color);
        MenuChrome.round(g::fill,left,top,right,bottom,6,body);
        if(shine!=0&&right-left>12&&bottom-top>14)
            g.fillGradient(left+5,top+1,right-5,top+Math.min(9,(bottom-top)/3),shine,0);
        if(rim!=0&&right-left>12&&bottom-top>10){
            MenuChrome.round(g::fill,left+5,bottom-3,right-5,bottom-1,2,rim);
            g.fill(left+6,top+1,right-6,top+2,AlbumSync.glassShine(color));
        }
    }
}
