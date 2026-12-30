package pl.tracers.mixin;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.tracers.AntiTrap;

@Mixin(EntityRenderDispatcher.class)
public class HideEntityMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void tracers$hide(Entity e, Frustum f, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (AntiTrap.hidden(e) || pl.tracers.FpsBoost.culled(e)) cir.setReturnValue(false);
    }
}
