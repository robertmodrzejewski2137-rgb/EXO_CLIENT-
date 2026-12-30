package pl.tracers.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.TracersMod;

@Mixin(ClientPlayerEntity.class)
public class BlockPushMixin {
    @Inject(method = "pushOutOfBlocks", at = @At("HEAD"), cancellable = true)
    private void tracers$noBlockPush(double x, double z, CallbackInfo ci) {
        if (TracersMod.cfg.npEnabled && TracersMod.cfg.npBlocks) ci.cancel();
    }
}
