package io.github.katsuraz.shatsu.ui.mixin;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(GuiGraphics.class)
public interface GuiBlitInvoker {
    @Invoker("submitBlit")
    void shatsu$blit(RenderPipeline pipeline,GpuTextureView texture,GpuSampler sampler,int x,int y,int r,int b,float u0,float u1,float v0,float v1,int color);
}
