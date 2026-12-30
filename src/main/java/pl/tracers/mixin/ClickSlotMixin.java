package pl.tracers.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.TracersMod;

/** Wyrzucanie z poziomu ekwipunku: Q nad slotem i kliknięcie poza okno. */
@Mixin(ClientPlayerInteractionManager.class)
public class ClickSlotMixin {
    @Unique private final ItemStack[] tracers$before = new ItemStack[9];
    @Unique private ItemStack tracers$cursorBefore = ItemStack.EMPTY;
    @Unique private boolean tracers$cursorLocked; // item na kursorze wzięty z zablokowanego slotu

    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void tracers$beforeClick(int syncId, int slotId, int button, SlotActionType type,
                                     PlayerEntity player, CallbackInfo ci) {
        ScreenHandler h = player.currentScreenHandler;
        if (type == SlotActionType.THROW && slotId >= 0 && slotId < h.slots.size()) {
            Slot s = h.slots.get(slotId);
            if (s.inventory == player.getInventory() && TracersMod.cfg.isLocked(s.getIndex())) {
                ci.cancel();
                return;
            }
        }
        if (slotId == -999 && type == SlotActionType.PICKUP
                && tracers$cursorLocked && !h.getCursorStack().isEmpty()) {
            ci.cancel();
            return;
        }
        tracers$cursorBefore = h.getCursorStack().copy();
        for (int i = 0; i < 9; i++) tracers$before[i] = player.getInventory().getStack(i).copy();
    }

    @Inject(method = "clickSlot", at = @At("TAIL"))
    private void tracers$afterClick(int syncId, int slotId, int button, SlotActionType type,
                                    PlayerEntity player, CallbackInfo ci) {
        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        if (cursor.isEmpty() || !ItemStack.areItemsAndComponentsEqual(cursor, tracers$cursorBefore))
            tracers$cursorLocked = false;
        if (cursor.isEmpty()) return;
        for (int i = 0; i < 9; i++) {
            ItemStack old = tracers$before[i], now = player.getInventory().getStack(i);
            if (!TracersMod.cfg.isLocked(i) || old.isEmpty()) continue;
            boolean taken = !ItemStack.areItemsAndComponentsEqual(old, now) || now.getCount() < old.getCount();
            if (taken && ItemStack.areItemsAndComponentsEqual(old, cursor)) tracers$cursorLocked = true;
        }
    }
}
