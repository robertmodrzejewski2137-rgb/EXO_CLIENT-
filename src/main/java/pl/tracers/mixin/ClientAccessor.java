package pl.tracers.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftClient.class)
public interface ClientAccessor {
    @Accessor("itemUseCooldown")
    int tracers$getItemUseCooldown();

    @Accessor("itemUseCooldown")
    void tracers$setItemUseCooldown(int ticks);
}
