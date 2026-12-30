package pl.tracers;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Efekty trafień, Item ESP, tor pereł i Anty Kostka. */
public class Extras {
    private static long hitTime;
    private static final Deque<int[]> clicks = new ArrayDeque<>(); // {slot, przycisk hotbara}
    private static boolean restoring, saveWasDown, restoreWasDown;
    private static int wait, steps;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
            if (world.isClient) onHit(player, target);
            return ActionResult.PASS;
        });
        HudRenderCallback.EVENT.register((g, counter) -> marker(g));
        HudRenderCallback.EVENT.register((g, counter) -> sword(g));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Extras::render);
        ClientTickEvents.END_CLIENT_TICK.register(Extras::tick);
    }

    public static void reset() {
        restoring = false;
        clicks.clear();
        hitTime = 0;
    }

    private static void onHit(PlayerEntity player, Entity target) {
        Config c = TracersMod.cfg;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.hitEnabled || player != mc.player || !(target instanceof LivingEntity)) return;
        if (c.noFriendDamage && target instanceof PlayerEntity p && c.isFriend(p.getGameProfile().getName())) return;
        if (c.hitParticles) {
            var type = switch (c.hitStyle) {
                case 1 -> ParticleTypes.ENCHANTED_HIT;
                case 2 -> ParticleTypes.HEART;
                case 3 -> ParticleTypes.TOTEM_OF_UNDYING;
                default -> ParticleTypes.CRIT;
            };
            for (int i = 0; i < c.hitAmount; i++) mc.particleManager.addEmitter(target, type);
        }
        if (c.hitSound) mc.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.6f);
        hitTime = System.currentTimeMillis();
    }

    private static void marker(DrawContext g) {
        Config c = TracersMod.cfg;
        long age = System.currentTimeMillis() - hitTime;
        if (!c.hitEnabled || !c.hitMarker || age > 300) return;
        int color = (int) (255 * (1 - age / 300f)) << 24 | Config.rgb(c.hitColor);
        if ((color >>> 24) < 8) return;
        int x = g.getScaledWindowWidth() / 2, y = g.getScaledWindowHeight() / 2;
        int off = 3 + (int) (age / 60);
        for (int i = off; i < off + 4; i++) {
            g.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            g.fill(x - i - 1, y + i, x - i, y + i + 1, color);
            g.fill(x + i, y - i - 1, x + i + 1, y - i, color);
            g.fill(x - i - 1, y - i - 1, x - i, y - i, color);
        }
    }

    private static final Pattern BONUS = Pattern.compile("Dodatkowe obra\u017cenia\\s+(-?\\d+)%");

    /** Procenciarz: dodatkowe obrażenia z opisu miecza gracza, na którego celujesz. */
    private static void sword(DrawContext g) {
        Config c = TracersMod.cfg;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.swordHud || mc.player == null || mc.options.hudHidden) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof PlayerEntity p)) return;
        ItemStack s = p.getMainHandStack();
        LoreComponent lore = s.get(DataComponentTypes.LORE);
        if (!s.isIn(ItemTags.SWORDS) || lore == null) return;
        for (Text line : lore.lines()) {
            Matcher m = BONUS.matcher(line.getString());
            if (!m.find()) continue;
            int pct;
            try {
                pct = Integer.parseInt(m.group(1));
            } catch (NumberFormatException e) {
                return;
            }
            Formatting color = pct <= 0 ? Formatting.RED : pct <= 9 ? Formatting.GRAY
                    : pct <= 29 ? Formatting.WHITE : pct <= 44 ? Formatting.YELLOW : Formatting.GOLD;
            g.drawCenteredTextWithShadow(mc.textRenderer, Text.literal(pct + "%").formatted(color),
                    g.getScaledWindowWidth() / 2, g.getScaledWindowHeight() / 2 + 18, 0xFFFFFFFF);
            return;
        }
    }

    // ---------- rysowanie w świecie ----------

    private static BufferBuilder buf;
    private static MatrixStack.Entry entry;

    private static void line(Vec3d a, Vec3d b, int color) {
        if (buf == null) buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);
        Vec3d n = b.subtract(a).normalize();
        for (Vec3d v : new Vec3d[]{a, b})
            buf.vertex(entry, (float) v.x, (float) v.y, (float) v.z).color(0xFF000000 | color)
               .normal(entry, (float) n.x, (float) n.y, (float) n.z);
    }

    private static void box(Box b, int color) {
        double[] x = {b.minX, b.maxX}, y = {b.minY, b.maxY}, z = {b.minZ, b.maxZ};
        for (int i = 0; i < 2; i++)
            for (int j = 0; j < 2; j++) {
                line(new Vec3d(x[0], y[i], z[j]), new Vec3d(x[1], y[i], z[j]), color);
                line(new Vec3d(x[i], y[0], z[j]), new Vec3d(x[i], y[1], z[j]), color);
                line(new Vec3d(x[i], y[j], z[0]), new Vec3d(x[i], y[j], z[1]), color);
            }
    }

    private static void render(WorldRenderContext ctx) {
        Config c = TracersMod.cfg;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        if (!c.espEnabled && !c.pearlHeld && !c.pearlFlying) return;

        Camera camera = ctx.camera();
        Vec3d cam = camera.getPos();
        float delta = ctx.tickCounter().getTickDelta(false);
        Vec3d start = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
        entry = ctx.matrixStack().peek();
        buf = null;

        for (Entity e : mc.world.getEntities()) {
            if (c.espEnabled && e instanceof ItemEntity item
                    && c.espItems.contains(Registries.ITEM.getId(item.getStack().getItem()).toString())) {
                Vec3d p = e.getLerpedPos(delta).subtract(cam);
                int color = Config.rgb(c.espColor);
                box(new Box(p.x - 0.2, p.y, p.z - 0.2, p.x + 0.2, p.y + 0.4, p.z + 0.2), color);
                if (c.espTracer) line(start, p.add(0, 0.2, 0), color);
            }
            if (c.pearlFlying && e instanceof EnderPearlEntity)
                path(mc, e, e.getPos(), e.getVelocity(), cam, e.getLerpedPos(delta));
        }

        if (c.pearlHeld && (mc.player.getMainHandStack().isOf(Items.ENDER_PEARL)
                || mc.player.getOffHandStack().isOf(Items.ENDER_PEARL))) {
            Vec3d from = mc.player.getLerpedPos(delta)
                    .add(0, mc.player.getStandingEyeHeight() - 0.1, 0);
            Vec3d move = mc.player.getMovement();
            Vec3d vel = Vec3d.fromPolar(mc.player.getPitch(delta), mc.player.getYaw(delta)).multiply(1.5)
                    .add(move.x, mc.player.isOnGround() ? 0 : move.y, move.z);
            path(mc, mc.player, from, vel, cam, from);
        }
        if (buf == null) return;

        Fog fog = RenderSystem.getShaderFog();
        RenderSystem.setShaderFog(Fog.DUMMY);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.lineWidth(2.0f);
        RenderSystem.setShader(ShaderProgramKeys.RENDERTYPE_LINES);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.lineWidth(1.0f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderFog(fog);
    }

    /** Symulacja lotu perły jak w grze: grawitacja, opór, ruch. */
    private static void path(MinecraftClient mc, Entity owner, Vec3d pos, Vec3d vel, Vec3d cam, Vec3d drawFrom) {
        int color = Config.rgb(TracersMod.cfg.pearlColor);
        Vec3d shown = drawFrom;
        for (int i = 0; i < 200; i++) {
            double drag = mc.world.getFluidState(BlockPos.ofFloored(pos)).isIn(FluidTags.WATER) ? 0.8 : 0.99;
            vel = vel.add(0, -0.03, 0).multiply(drag);
            Vec3d next = pos.add(vel);
            HitResult hit = mc.world.raycast(new RaycastContext(pos, next,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, owner));
            boolean done = hit.getType() != HitResult.Type.MISS;
            if (done) next = hit.getPos();
            line(shown.subtract(cam), next.subtract(cam), color);
            if (done) {
                Vec3d p = next.subtract(cam);
                box(new Box(p.x - 0.3, p.y - 0.05, p.z - 0.3, p.x + 0.3, p.y + 0.05, p.z + 0.3), color);
                return;
            }
            pos = shown = next;
            if (pos.y < mc.world.getBottomY() - 64) return;
        }
    }

    // ---------- Anty Kostka ----------

    private static String keyOf(ItemStack s) {
        return s.isEmpty() ? "" : Registries.ITEM.getId(s.getItem()) + "|" + s.getName().getString();
    }

    private static void say(MinecraftClient mc, String msg) {
        if (mc.player != null) mc.player.sendMessage(Text.literal(msg), true);
    }

    public static void saveLayout(MinecraftClient mc) {
        if (mc.player == null) return;
        List<String> list = new ArrayList<>();
        for (int i = 0; i < 36; i++) list.add(keyOf(mc.player.getInventory().getStack(i)));
        TracersMod.cfg.kostkaLayout = list;
        TracersMod.cfg.save();
        say(mc, "\u00a7aAnty Kostka: układ zapisany");
    }

    public static void restore(MinecraftClient mc) {
        if (mc.player == null) return;
        if (TracersMod.cfg.kostkaLayout.size() != 36) {
            say(mc, "\u00a7cAnty Kostka: najpierw zapisz układ");
            return;
        }
        clicks.clear();
        restoring = true;
        steps = wait = 0;
    }

    private static int slotId(int inv) { return inv < 9 ? 36 + inv : inv; }

    /** Dokłada do kolejki jedną zamianę; false gdy nie ma już nic do zrobienia. */
    private static boolean plan(MinecraftClient mc) {
        Config c = TracersMod.cfg;
        List<String> want = c.kostkaLayout;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) {
            if (want.get(i).isEmpty() || c.isLocked(i) || want.get(i).equals(keyOf(inv.getStack(i)))) continue;
            for (int j = 0; j < 36; j++) {
                String have = keyOf(inv.getStack(j));
                if (j == i || c.isLocked(j) || !have.equals(want.get(i)) || have.equals(want.get(j))) continue;
                if (i < 9) clicks.add(new int[]{slotId(j), i});
                else if (j < 9) clicks.add(new int[]{slotId(i), j});
                else {
                    int tmp = 8;
                    while (tmp >= 0 && c.isLocked(tmp)) tmp--;
                    if (tmp < 0) return false;
                    for (int s : new int[]{i, j, i}) clicks.add(new int[]{slotId(s), tmp});
                }
                return true;
            }
        }
        return false;
    }

    private static void tick(MinecraftClient mc) {
        Config c = TracersMod.cfg;
        boolean save = down(mc, c.kostkaSaveKey), back = down(mc, c.kostkaKey);
        if (save && !saveWasDown) saveLayout(mc);
        if (back && !restoreWasDown) restore(mc);
        saveWasDown = save;
        restoreWasDown = back;

        if (!restoring) return;
        if (mc.player == null || mc.interactionManager == null
                || mc.player.currentScreenHandler != mc.player.playerScreenHandler
                || !mc.player.currentScreenHandler.getCursorStack().isEmpty()) {
            restoring = false;
            clicks.clear();
            return;
        }
        if (wait-- > 0) return;
        if (clicks.isEmpty() && (++steps > 40 || !plan(mc))) {
            restoring = false;
            say(mc, "\u00a7aAnty Kostka: gotowe");
            return;
        }
        int[] k = clicks.poll();
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, k[0], k[1], SlotActionType.SWAP, mc.player);
        wait = c.kostkaDelay;
    }

    private static boolean down(MinecraftClient mc, int key) {
        return mc.currentScreen == null && key > GLFW.GLFW_KEY_UNKNOWN && key > 0
                && InputUtil.isKeyPressed(mc.getWindow().getHandle(), key);
    }
}
