package io.github.katsuraz.shatsu.ui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.katsuraz.shatsu.ui.VanillaAlbumChrome;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tint only boss-bar background sprites; the boss-colored progress fill remains vanilla. */
@Mixin(BossHealthOverlay.class)
abstract class AlbumBossBarMixin {
    @WrapOperation(
        method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;I[Lnet/minecraft/resources/Identifier;[Lnet/minecraft/resources/Identifier;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V"
        ),
        require = 0
    )
    private void shatsu$bossBarBackground(
        GuiGraphicsExtractor graphics,
        RenderPipeline pipeline,
        Identifier sprite,
        int spriteWidth,
        int spriteHeight,
        int textureX,
        int textureY,
        int x,
        int y,
        int width,
        int height,
        Operation<Void> original
    ) {
        original.call(graphics, pipeline, sprite, spriteWidth, spriteHeight, textureX, textureY, x, y, width, height);
        String path = sprite.toString();
        int tint = VanillaAlbumChrome.style().bossBar();
        if (tint != 0 && path.contains("boss_bar") && path.endsWith("_background") && width > 4 && height > 2) {
            VanillaAlbumChrome.glassSurface(graphics, x + 1, y + 1, width - 2, height - 2, tint);
        }
    }
}
