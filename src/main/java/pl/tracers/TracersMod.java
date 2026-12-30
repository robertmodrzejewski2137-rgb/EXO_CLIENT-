package pl.tracers;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class TracersMod implements ClientModInitializer {
    public static Config cfg;
    private boolean wasDown, fpWasDown, npWasDown, atWasDown, slWasDown, midWasDown, fcWasDown, ntWasDown;

    @Override
    public void onInitializeClient() {
        cfg = Config.load();
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("Exo Client - otwórz menu", GLFW.GLFW_KEY_RIGHT_ALT, "Exo Client"));

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (cfg.noJumpDelay && mc.player != null)
                ((pl.tracers.mixin.JumpAccessor) mc.player).tracers$setJumpingCooldown(0);
        });

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (!cfg.fpEnabled || mc.player == null) return;
            if (cfg.fpBlocksOnly && !(mc.player.getMainHandStack().getItem() instanceof net.minecraft.item.BlockItem)
                    && !(mc.player.getOffHandStack().getItem() instanceof net.minecraft.item.BlockItem)) return;
            pl.tracers.mixin.ClientAccessor a = (pl.tracers.mixin.ClientAccessor) mc;
            if (a.tracers$getItemUseCooldown() > cfg.fpCooldown) a.tracers$setItemUseCooldown(cfg.fpCooldown);
        });

        // Inventory Move: przy otwartym ekwipunku gra nie czyta klawiszy, więc robimy to sami
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (!cfg.invMove || mc.player == null
                    || !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen)) return;
            var o = mc.options;
            for (KeyBinding k : new KeyBinding[]{o.forwardKey, o.backKey, o.leftKey, o.rightKey, o.jumpKey, o.sprintKey}) {
                if (k == o.sprintKey && o.getSprintToggled().getValue()) continue;
                InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(k);
                if (bound.getCategory() == InputUtil.Type.KEYSYM)
                    k.setPressed(InputUtil.isKeyPressed(mc.getWindow().getHandle(), bound.getCode()));
            }
        });

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (!cfg.nbEnabled || mc.player == null) return;
            mc.player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS);
            mc.player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.DARKNESS);
            mc.player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.NAUSEA);
            if (!cfg.nbMove) return;
            mc.player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.LEVITATION);
            mc.player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS);
            // spowolnienie siedzi też w atrybucie prędkości przysłanym przez serwer
            var speed = mc.player.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(net.minecraft.util.Identifier.ofVanilla("effect.slowness"));
        });

        ClientTickEvents.START_CLIENT_TICK.register(FreeCam::tick);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) if (!Panic.active) mc.setScreen(new TracersScreen());
            boolean down = mc.currentScreen == null && cfg.key > 0
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), cfg.key);
            if (down != wasDown) {
                if (cfg.holdMode) set(mc, down);
                else if (down) set(mc, !cfg.enabled);
                wasDown = down;
            }

            boolean fpDown = mc.currentScreen == null && cfg.fpKey > 0
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), cfg.fpKey);
            if (fpDown != fpWasDown) {
                if (cfg.fpHoldMode || fpDown) {
                    cfg.fpEnabled = cfg.fpHoldMode ? fpDown : !cfg.fpEnabled;
                    cfg.save();
                    if (cfg.fpNotifications && mc.player != null)
                        mc.player.sendMessage(Text.literal("Fast Place: " + (cfg.fpEnabled ? "§aWŁ" : "§cWYŁ")), true);
                }
                fpWasDown = fpDown;
            }

            boolean npDown = mc.currentScreen == null && cfg.npKey > 0
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), cfg.npKey);
            if (npDown != npWasDown) {
                if (cfg.npHoldMode || npDown) {
                    cfg.npEnabled = cfg.npHoldMode ? npDown : !cfg.npEnabled;
                    cfg.save();
                    if (cfg.npNotifications && mc.player != null)
                        mc.player.sendMessage(Text.literal("No Push: " + (cfg.npEnabled ? "§aWŁ" : "§cWYŁ")), true);
                }
                npWasDown = npDown;
            }

            boolean atDown = mc.currentScreen == null && cfg.atKey > 0
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), cfg.atKey);
            if (atDown != atWasDown) {
                if (cfg.atHoldMode || atDown) {
                    cfg.atEnabled = cfg.atHoldMode ? atDown : !cfg.atEnabled;
                    cfg.save();
                    if (cfg.atNotifications && mc.player != null)
                        mc.player.sendMessage(Text.literal("Anti Trap: " + (cfg.atEnabled ? "§aWŁ" : "§cWYŁ")), true);
                }
                atWasDown = atDown;
            }

            boolean midDown = mc.currentScreen == null && GLFW.glfwGetMouseButton(
                    mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
            if (midDown && !midWasDown && cfg.frMiddle && mc.player != null
                    && mc.targetedEntity instanceof PlayerEntity p) {
                String name = p.getGameProfile().getName();
                boolean was = cfg.isFriend(name);
                if (was) cfg.removeFriend(name); else cfg.addFriend(name);
                if (cfg.frNotifications)
                    mc.player.sendMessage(Text.literal((was ? "§cUsunięto znajomego: " : "§aDodano znajomego: ") + name), true);
            }
            midWasDown = midDown;

            boolean fcDown = mc.currentScreen == null && cfg.fcKey > 0
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), cfg.fcKey);
            if (fcDown && !fcWasDown) FreeCam.toggle(mc);
            fcWasDown = fcDown;

            boolean ntDown = mc.currentScreen == null && cfg.ntKey > 0
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), cfg.ntKey);
            if (ntDown != ntWasDown) {
                if (ntDown != cfg.ntOnRelease) {
                    cfg.ntEnabled = !cfg.ntEnabled;
                    cfg.save();
                    if (cfg.ntNotifications && mc.player != null)
                        mc.player.sendMessage(Text.literal("Name Tags: " + (cfg.ntEnabled ? "§aWŁ" : "§cWYŁ")), true);
                }
                ntWasDown = ntDown;
            }

            boolean slDown = mc.currentScreen == null && cfg.slKey > 0
                    && InputUtil.isKeyPressed(mc.getWindow().getHandle(), cfg.slKey);
            if (slDown != slWasDown) {
                if (slDown) {
                    cfg.slEnabled = !cfg.slEnabled;
                    cfg.save();
                    if (cfg.slNotifications && mc.player != null)
                        mc.player.sendMessage(Text.literal("Slot Lock: " + (cfg.slEnabled ? "§aWŁ" : "§cWYŁ")), true);
                }
                slWasDown = slDown;
            }
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(this::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx -> NameTags.capture(ctx.projectionMatrix(), ctx.camera()));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(NameTags::render);
        Extras.init();
    }

    private void set(MinecraftClient mc, boolean on) {
        cfg.enabled = on;
        cfg.save();
        if (cfg.notifications && mc.player != null)
            mc.player.sendMessage(Text.literal("Tracers: " + (on ? "§aWŁ" : "§cWYŁ")), true);
    }

    private void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!cfg.enabled || mc.world == null || mc.player == null) return;

        Camera camera = ctx.camera();
        Vec3d cam = camera.getPos();
        float delta = ctx.tickCounter().getTickDelta(false);
        Vec3d start = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
        MatrixStack.Entry entry = ctx.matrixStack().peek();
        BufferBuilder buf = null;

        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player) continue;
            float d = mc.player.distanceTo(e);
            if (d > cfg.maxDistance) continue;

            int color;
            if (e instanceof PlayerEntity p) {
                boolean friend = cfg.isFriend(p.getGameProfile().getName());
                if (friend ? !cfg.friends : !cfg.players) continue;
                color = Config.rgb(friend ? cfg.friendColor : cfg.playerColor);
                if (cfg.distanceColor && !friend)
                    color = d < 15 ? 0xFF0000 : d < 40 ? 0xFFFF00 : 0x00FF00;
            } else if (cfg.monsters && e instanceof Monster) {
                color = Config.rgb(cfg.monsterColor);
            } else continue;

            if (buf == null) buf = Tessellator.getInstance()
                    .begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);

            Vec3d feet = e.getLerpedPos(delta).subtract(cam);
            line(buf, entry, start, feet.add(0, e.getHeight() * cfg.pos / 2.0, 0), color);
            if (cfg.stem) line(buf, entry, feet, feet.add(0, e.getHeight(), 0), color);
        }
        if (buf == null) return;

        Fog fog = RenderSystem.getShaderFog();
        RenderSystem.setShaderFog(Fog.DUMMY); // dalekie linie nie bledną
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.lineWidth(cfg.width);
        RenderSystem.setShader(ShaderProgramKeys.RENDERTYPE_LINES);
        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.lineWidth(1.0f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderFog(fog);
    }

    private void line(BufferBuilder buf, MatrixStack.Entry m, Vec3d a, Vec3d b, int c) {
        Vec3d n = b.subtract(a).normalize();
        for (Vec3d v : new Vec3d[]{a, b})
            buf.vertex(m, (float) v.x, (float) v.y, (float) v.z)
               .color(0xFF000000 | c)
               .normal(m, (float) n.x, (float) n.y, (float) n.z);
    }
}
