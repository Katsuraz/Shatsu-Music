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
        // Inset avoids coloring the transparent outer corners of vanilla sprites.
        g.fill(x+2,y+2,x+w-2,y+h-2,color);
    }
}
