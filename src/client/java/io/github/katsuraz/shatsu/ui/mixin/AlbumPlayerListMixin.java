package io.github.katsuraz.shatsu.ui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.ui.VanillaAlbumChrome;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Glass treatment is restricted to neutral black tab-list background fills.
 * Team colors, ping icons, player names, hearts and score values keep vanilla semantics.
 */
@Mixin(PlayerTabOverlay.class)
abstract class AlbumPlayerListMixin {
    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"
        ),
        require = 0
    )
    private void shatsu$playerListBackground(
        GuiGraphicsExtractor graphics,int x1,int y1,int x2,int y2,int originalColor,
        Operation<Void> original
    ) {
        int tint=VanillaAlbumChrome.style().playerList();
        original.call(graphics,x1,y1,x2,y2,AlbumSync.backgroundTint(originalColor,tint));
        if(tint!=0&&(originalColor>>>24)!=0&&(originalColor&0xffffff)==0&&x2>x1&&y2>y1){
            VanillaAlbumChrome.glassSurface(graphics,x1,y1,x2-x1,y2-y1,tint);
        }
    }
}
