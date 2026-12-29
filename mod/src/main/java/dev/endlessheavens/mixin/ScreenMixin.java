package dev.endlessheavens.mixin;

import dev.endlessheavens.client.screen.HeavenTitleScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The settings and the list of worlds have the same view behind them as the title screen, so nothing jumps. */
@Mixin(Screen.class)
abstract class ScreenMixin {
    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
    private void endlessheavens$view(GuiGraphics g, float partial, CallbackInfo info) {
        if (!HeavenTitleScreen.wanted()) return;
        Screen me = (Screen) (Object) this;
        HeavenTitleScreen.background(g, me.width, me.height, 1, partial);
        info.cancel();
    }
}
