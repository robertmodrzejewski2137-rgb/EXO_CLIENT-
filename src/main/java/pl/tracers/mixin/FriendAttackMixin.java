package pl.tracers.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.TracersMod;

/** No Friend Damage: nie wysyła ataku na znajomego. */
@Mixin(ClientPlayerInteractionManager.class)
public class FriendAttackMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void tracers$noFriendDamage(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (TracersMod.cfg.noFriendDamage && target instanceof PlayerEntity p
                && TracersMod.cfg.isFriend(p.getGameProfile().getName())) ci.cancel();
    }
}
