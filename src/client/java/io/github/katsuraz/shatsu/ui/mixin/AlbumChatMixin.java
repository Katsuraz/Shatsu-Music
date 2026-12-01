package io.github.katsuraz.shatsu.ui.mixin;

import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.ui.VanillaAlbumChrome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Chat's drawing-access fill is separate from message tag/indicator drawing. */
@Mixin(targets={"net.minecraft.client.gui.components.ChatComponent$DrawingBackgroundGraphicsAccess","net.minecraft.client.gui.components.ChatComponent$DrawingFocusedGraphicsAccess"})
abstract class AlbumChatMixin {
    @ModifyArg(method="fill",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"),index=4,require=0)
    private int shatsu$chat(int original){return AlbumSync.backgroundTint(original,VanillaAlbumChrome.style().chat());}
}
