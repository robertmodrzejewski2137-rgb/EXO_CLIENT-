package pl.tracers;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.math.Vec3d;

/** Odczepiona kamera; prawdziwa postać stoi w miejscu. */
public class FreeCam {
    public static boolean active;
    public static float yaw, pitch;
    private static Vec3d pos = Vec3d.ZERO, prev = Vec3d.ZERO;
    private static ClientPlayerEntity owner;

    public static void toggle(MinecraftClient mc) {
        if (active) stop(mc); else start(mc);
    }

    private static void start(MinecraftClient mc) {
        if (mc.player == null) return;
        owner = mc.player;
        pos = prev = mc.player.getEyePos();
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        mc.player.input = new Input(); // postać nie dostaje klawiszy
        active = true;
    }

    public static void stop(MinecraftClient mc) {
        if (!active) return;
        active = false;
        if (mc.player != null) mc.player.input = new KeyboardInput(mc.options);
        owner = null;
    }

    public static void tick(MinecraftClient mc) {
        if (!active) return;
        // respawn, zmiana świata, śmierć albo (opcjonalnie) obrażenia wyłączają kamerę
        if (mc.player == null || mc.player != owner || !mc.player.isAlive()
                || (TracersMod.cfg.fcStopOnDamage && mc.player.hurtTime > 0)) {
            stop(mc);
            return;
        }
        // bez kopania i klikania z ciała, którego nie widzisz z bliska
        for (KeyBinding k : new KeyBinding[]{mc.options.attackKey, mc.options.useKey}) {
            while (k.wasPressed()) { }
            k.setPressed(false);
        }
        prev = pos;
        if (mc.currentScreen != null) return;

        double f = axis(mc.options.forwardKey, mc.options.backKey);
        double s = axis(mc.options.leftKey, mc.options.rightKey);
        double u = axis(mc.options.jumpKey, mc.options.sneakKey);
        double speed = TracersMod.cfg.fcSpeed * (mc.options.sprintKey.isPressed() ? 2 : 1);
        double rad = Math.toRadians(yaw);
        Vec3d move = new Vec3d(-Math.sin(rad) * f + Math.cos(rad) * s, u,
                Math.cos(rad) * f + Math.sin(rad) * s);
        if (move.lengthSquared() > 0) pos = pos.add(move.normalize().multiply(speed));
    }

    private static int axis(KeyBinding plus, KeyBinding minus) {
        return (plus.isPressed() ? 1 : 0) - (minus.isPressed() ? 1 : 0);
    }

    public static Vec3d pos(float delta) {
        return prev.lerp(pos, delta);
    }
}
