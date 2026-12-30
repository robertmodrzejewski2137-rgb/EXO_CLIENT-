package pl.tracers.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.tracers.TracersMod;

@Mixin(PlayerEntity.class)
public class FluidPushMixin {
    @Inject(method = "isPushedByFluids", at = @At("HEAD"), cancellable = true)
    private void tracers$noFluidPush(CallbackInfoReturnable<Boolean> cir) {
        if (TracersMod.cfg.npEnabled && TracersMod.cfg.npFluids
                && (Object) this == MinecraftClient.getInstance().player) cir.setReturnValue(false);
    }
}
