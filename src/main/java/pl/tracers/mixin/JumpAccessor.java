package pl.tracers.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface JumpAccessor {
    @Accessor("jumpingCooldown")
    void tracers$setJumpingCooldown(int ticks);
}
