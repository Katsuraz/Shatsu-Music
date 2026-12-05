package io.github.katsuraz.shatsu.ui.mixin;

import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.ui.VanillaAlbumChrome;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Tint only neutral black tab-list panels. Team colors, ping icons, player names,
 * hearts and score values keep their vanilla semantics.
 */
@Mixin(PlayerTabOverlay.class)
abstract class AlbumPlayerListMixin {
    @ModifyArg(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"
        ),
        index = 4,
        require = 0
    )
    private int shatsu$playerListBackground(int original) {
        return AlbumSync.backgroundTint(original, VanillaAlbumChrome.style().playerList());
    }
}
