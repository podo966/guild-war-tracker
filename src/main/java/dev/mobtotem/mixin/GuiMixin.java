package dev.mobtotem.mixin;

import dev.mobtotem.Hud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 바닐라 HUD를 다 그린 뒤 토템 카운터를 덧그린다. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void mobtotem$render(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Hud.render(graphics);
    }
}
