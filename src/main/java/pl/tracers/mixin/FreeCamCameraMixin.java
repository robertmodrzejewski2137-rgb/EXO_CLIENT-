package pl.tracers.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.FreeCam;

@Mixin(Camera.class)
public abstract class FreeCamCameraMixin {
    @Shadow private boolean thirdPerson;
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void tracers$freeCam(BlockView area, Entity focused, boolean third, boolean inverse,
                                 float delta, CallbackInfo ci) {
        if (!FreeCam.active) return;
        Vec3d p = FreeCam.pos(delta);
        setRotation(FreeCam.yaw, FreeCam.pitch);
        setPos(p.x, p.y, p.z);
        thirdPerson = true; // żeby było widać własną postać
    }
}
