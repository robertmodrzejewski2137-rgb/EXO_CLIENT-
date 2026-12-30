package pl.tracers.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.tracers.TracersMod;

/** Q / Ctrl+Q bez otwartego ekwipunku. */
@Mixin(ClientPlayerEntity.class)
public class DropSlotMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void tracers$lockDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity p = (ClientPlayerEntity) (Object) this;
        if (!TracersMod.cfg.isLocked(p.getInventory().selectedSlot)) return;
        if (TracersMod.cfg.slNotifications)
            p.sendMessage(Text.literal("§cSlot zablokowany"), true);
        cir.setReturnValue(false);
    }
}
