package pl.tracers.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.TracersMod;

@Mixin(Entity.class)
public class EntityPushMixin {
    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void tracers$noEntityPush(Entity other, CallbackInfo ci) {
        Entity me = MinecraftClient.getInstance().player;
        if (TracersMod.cfg.npEnabled && TracersMod.cfg.npEntities && me != null
                && ((Object) this == me || other == me)) ci.cancel();
    }
}
