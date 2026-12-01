package io.github.katsuraz.shatsu.ui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.ui.VanillaAlbumChrome;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Hud.class)
abstract class AlbumHudMixin {
    @WrapOperation(method="extractItemHotbar",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"),require=0)
    private void shatsu$hotbar(GuiGraphicsExtractor g,RenderPipeline pipeline,Identifier sprite,int x,int y,int w,int h,Operation<Void> original){
        original.call(g,pipeline,sprite,x,y,w,h);
        var style=VanillaAlbumChrome.style();
        if(style.hotbar()==0&&style.selection()==0)return;
        switch(AlbumSync.hotbarSprite(sprite.toString())){
            case 1->{if(style.hotbar()!=0&&w>4&&h>4)g.fill(x+2,y+2,x+w-2,y+h-2,style.hotbar());}
            case 2->{if(style.selection()!=0&&w>4&&h>4)g.outline(x+1,y+1,w-2,h-2,style.selection());}
        }
    }
    @ModifyArg(method="displayScoreboardSidebar",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"),index=4,require=0)
    private int shatsu$scoreboard(int original){return AlbumSync.backgroundTint(original,VanillaAlbumChrome.style().scoreboard());}
}
