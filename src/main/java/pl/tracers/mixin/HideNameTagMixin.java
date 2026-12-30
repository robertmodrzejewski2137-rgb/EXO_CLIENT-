package pl.tracers.mixin;

import net.minecraft.client.render.entity.PlayerEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.TracersMod;

/** Chowa zwykłe nicki, żeby nie dublowały się z naszymi. */
@Mixin(PlayerEntityRenderer.class)
public class HideNameTagMixin {
    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void tracers$hideLabel(CallbackInfo ci) {
        if (TracersMod.cfg.ntEnabled) ci.cancel();
    }
}
