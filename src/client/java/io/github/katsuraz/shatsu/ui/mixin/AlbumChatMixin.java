package io.github.katsuraz.shatsu.ui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.ui.VanillaAlbumChrome;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only neutral chat background rectangles receive the decorative glass overlay. */
@Mixin(targets={"net.minecraft.client.gui.components.ChatComponent$DrawingBackgroundGraphicsAccess","net.minecraft.client.gui.components.ChatComponent$DrawingFocusedGraphicsAccess"})
abstract class AlbumChatMixin {
    @WrapOperation(method="fill",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"),require=0)
    private void shatsu$chat(GuiGraphicsExtractor g,int x1,int y1,int x2,int y2,int originalColor,Operation<Void> original){
        int tint=VanillaAlbumChrome.style().chat();
        original.call(g,x1,y1,x2,y2,AlbumSync.backgroundTint(originalColor,tint));
        if(tint!=0&&(originalColor>>>24)!=0&&(originalColor&0xffffff)==0&&x2>x1&&y2>y1)
            VanillaAlbumChrome.glassSurface(g,x1,y1,x2-x1,y2-y1,tint);
    }
}
