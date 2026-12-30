package pl.tracers.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.tracers.AntiTrap;
import java.util.function.Predicate;

@Mixin(ProjectileUtil.class)
public class RaycastMixin {
    // celownik przechodzi przez ukryte obiekty
    @ModifyVariable(method = "raycast", at = @At("HEAD"), argsOnly = true)
    private static Predicate<Entity> tracers$skipHidden(Predicate<Entity> p) {
        return p.and(e -> !AntiTrap.hidden(e));
    }
}
