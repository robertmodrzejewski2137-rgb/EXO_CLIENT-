package pl.tracers.mixin;

import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.FreeCam;

@Mixin(GameRenderer.class)
public class FreeCamHandMixin {
    @Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
    private void tracers$hideHand(CallbackInfo ci) {
        if (FreeCam.active) ci.cancel();
    }
}
