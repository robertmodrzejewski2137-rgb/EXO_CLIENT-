package pl.tracers;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticlesMode;

/** Prawdziwe FPS: gra po prostu renderuje mniej. Stare ustawienia wracają po wyłączeniu. */
public class FpsBoost {
    public static void toggle(MinecraftClient mc) {
        Config c = TracersMod.cfg;
        var o = mc.options;
        if (!c.fpsBoost) {
            c.fpsBackup = new int[]{
                    o.getCloudRenderMode().getValue().ordinal(), o.getParticles().getValue().ordinal(),
                    o.getEntityShadows().getValue() ? 1 : 0, o.getEnableVsync().getValue() ? 1 : 0,
                    o.getMaxFps().getValue(), o.getViewDistance().getValue(),
                    o.getSimulationDistance().getValue(), o.getBiomeBlendRadius().getValue()};
            o.getCloudRenderMode().setValue(CloudRenderMode.OFF);
            // przy MINIMAL znikają też cząsteczki hitów
            o.getParticles().setValue(c.hitEnabled && c.hitParticles ? ParticlesMode.DECREASED : ParticlesMode.MINIMAL);
            o.getEntityShadows().setValue(false);
            o.getEnableVsync().setValue(false);
            o.getMaxFps().setValue(260); // 260 = bez limitu
            o.getViewDistance().setValue(Math.min(c.fpsViewDist, o.getViewDistance().getValue()));
            o.getSimulationDistance().setValue(5);
            o.getBiomeBlendRadius().setValue(0);
            c.fpsBoost = true;
        } else {
            int[] b = c.fpsBackup;
            if (b != null && b.length == 8) {
                o.getCloudRenderMode().setValue(CloudRenderMode.values()[b[0]]);
                o.getParticles().setValue(ParticlesMode.values()[b[1]]);
                o.getEntityShadows().setValue(b[2] == 1);
                o.getEnableVsync().setValue(b[3] == 1);
                o.getMaxFps().setValue(b[4]);
                o.getViewDistance().setValue(b[5]);
                o.getSimulationDistance().setValue(b[6]);
                o.getBiomeBlendRadius().setValue(b[7]);
            }
            c.fpsBoost = false;
        }
        o.write();
        c.save();
    }

    /** Dalekie byty (poza graczami) nie są rysowane. */
    public static boolean culled(Entity e) {
        Config c = TracersMod.cfg;
        MinecraftClient mc = MinecraftClient.getInstance();
        return c.fpsBoost && c.fpsCull && mc.player != null && e != mc.player && !(e instanceof PlayerEntity)
                && mc.player.squaredDistanceTo(e) > (double) c.fpsEntityDist * c.fpsEntityDist;
    }
}
