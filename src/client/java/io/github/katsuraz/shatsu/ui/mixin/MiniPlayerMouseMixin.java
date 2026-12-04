package io.github.katsuraz.shatsu.ui.mixin;

import io.github.katsuraz.shatsu.ui.MiniPlayerHud;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Routes mouse input only while the owner explicitly releases the gameplay cursor for Shatsu. */
@Mixin(MouseHandler.class)
abstract class MiniPlayerMouseMixin {
    @Inject(method = "handleAccumulatedMovement()V", at = @At("HEAD"))
    private void shatsu$markMouseHookReady(CallbackInfo ci) {
        MiniPlayerHud.markInputHookReady();
    }

    @Inject(method = "onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V",
        at = @At("HEAD"), cancellable = true)
    private void shatsu$miniPlayerButton(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (MiniPlayerHud.interceptMouseButton(button, action)) ci.cancel();
    }

    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
    private void shatsu$miniPlayerScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (MiniPlayerHud.interceptMouseScroll(horizontal, vertical)) ci.cancel();
    }
}
