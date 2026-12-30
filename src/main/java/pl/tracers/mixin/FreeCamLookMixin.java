package pl.tracers.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.FreeCam;

/** Mysz obraca kamerę zamiast postaci. */
@Mixin(Entity.class)
public class FreeCamLookMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void tracers$look(double dx, double dy, CallbackInfo ci) {
        if (!FreeCam.active || (Object) this != MinecraftClient.getInstance().player) return;
        FreeCam.yaw += (float) dx * 0.15f;
        FreeCam.pitch = Math.max(-90, Math.min(90, FreeCam.pitch + (float) dy * 0.15f));
        ci.cancel();
    }
}
