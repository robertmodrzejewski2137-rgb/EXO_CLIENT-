package pl.tracers;

import net.minecraft.client.MinecraftClient;

/** Self destruct: wyłącza wszystko do restartu gry. Zapisany config zostaje bez zmian. */
public class Panic {
    public static boolean active;

    public static void run(MinecraftClient mc) {
        Config c = TracersMod.cfg;
        c.save();
        active = true;
        FreeCam.stop(mc);
        Extras.reset();
        c.enabled = c.noJumpDelay = c.fpEnabled = c.npEnabled = c.atEnabled = c.slEnabled = false;
        c.noFriendDamage = c.frMiddle = c.invMove = c.nbEnabled = c.ntEnabled = false;
        c.protEnabled = c.hitEnabled = c.espEnabled = c.pearlHeld = c.pearlFlying = false;
        c.key = c.fpKey = c.npKey = c.atKey = c.slKey = c.fcKey = c.ntKey = 0;
        c.kostkaKey = c.kostkaSaveKey = 0;
        c.fpsCull = c.swordHud = false;
        mc.setScreen(null);
    }
}
