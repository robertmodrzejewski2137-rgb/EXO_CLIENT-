package pl.tracers;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.Camera;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Etykiety graczy rysowane w 2D na HUD. */
public class NameTags {
    private static final Matrix4f projection = new Matrix4f();
    private static final Quaternionf view = new Quaternionf();
    private static Vec3d camPos;

    /** Zapamiętuje kamerę z renderu świata, żeby HUD mógł rzutować pozycje. */
    public static void capture(Matrix4f proj, Camera camera) {
        projection.set(proj);
        camera.getRotation().conjugate(view);
        camPos = camera.getPos();
    }

    public static void render(DrawContext g, RenderTickCounter counter) {
        Config c = TracersMod.cfg;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.ntEnabled || mc.world == null || mc.player == null || camPos == null) return;
        float delta = counter.getTickDelta(false);

        List<PlayerEntity> players = new ArrayList<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || mc.player.distanceTo(p) > c.ntRange) continue;
            if (!c.ntFriends && c.isFriend(p.getGameProfile().getName())) continue;
            players.add(p);
        }
        // dalsi najpierw, żeby bliżsi byli na wierzchu
        players.sort(Comparator.comparingDouble((PlayerEntity p) -> -mc.player.distanceTo(p)));

        for (PlayerEntity p : players) {
            Vec3d rel = p.getLerpedPos(delta).add(0, p.getHeight() + 0.45, 0).subtract(camPos);
            Vector3f v = view.transform(new Vector3f((float) rel.x, (float) rel.y, (float) rel.z));
            Vector4f clip = projection.transform(new Vector4f(v.x, v.y, v.z, 1));
            if (clip.w <= 0) continue; // za kamerą
            float sx = (clip.x / clip.w + 1) / 2 * g.getScaledWindowWidth();
            float sy = (1 - clip.y / clip.w) / 2 * g.getScaledWindowHeight();
            tag(g, mc, c, p, sx, sy);
        }
    }

    private static void tag(DrawContext g, MinecraftClient mc, Config c, PlayerEntity p, float sx, float sy) {
        TextRenderer tr = mc.textRenderer;
        String name = p.getGameProfile().getName();
        int nameColor = Config.argb(c.isFriend(name) ? c.ntFriendColor : c.ntNameColor) & 0xFFFFFF;
        int accent = Config.argb(c.ntAccentColor) & 0xFFFFFF;
        PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());

        MutableText line = Text.empty();
        Team team = p.getScoreboardTeam();
        if (c.ntRank && team != null) line.append(team.getPrefix());
        if (c.ntUsername) add(line, name, nameColor);
        if (c.ntHealth > 0) {
            float hp = p.getHealth() + p.getAbsorptionAmount();
            float ratio = hp / p.getMaxHealth();
            int color = ratio > 0.6f ? 0x55FF55 : ratio > 0.3f ? 0xFFFF55 : 0xFF5555;
            add(line, c.ntHealth == 1 ? String.format("%.1f", hp) : Math.round(ratio * 100) + "%", color);
        }
        if (c.ntPing && entry != null) add(line, entry.getLatency() + "ms", accent);
        if (c.ntGamemode && entry != null && entry.getGameMode() != null)
            add(line, "[" + switch (entry.getGameMode()) {
                case SURVIVAL -> "S";
                case CREATIVE -> "C";
                case ADVENTURE -> "A";
                case SPECTATOR -> "SP";
            } + "]", accent);
        if (c.ntDistance) add(line, Math.round(mc.player.distanceTo(p)) + "m", accent);

        g.getMatrices().push();
        g.getMatrices().translate(sx, sy, 0);

        int w = tr.getWidth(line);
        if (w > 0) {
            g.getMatrices().push();
            g.getMatrices().scale(c.ntTextScale, c.ntTextScale, 1);
            int x = -w / 2;
            int fill = Config.argb(c.ntFill);
            if (c.ntGlass) {
                fill = (fill & 0xFFFFFF) | (((fill >>> 24) / 2) << 24);
                g.fill(x - 4, -13, x + w + 4, -12, Config.argb(c.ntAccentColor));
            }
            g.fill(x - 4, -12, x + w + 4, 1, fill);
            g.drawTextWithShadow(tr, line, x, -9, 0xFFFFFFFF);
            g.getMatrices().pop();
        }
        float top = -14 * c.ntTextScale;

        if (c.ntItems) {
            List<ItemStack> stacks = new ArrayList<>();
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
                    EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
                ItemStack stack = p.getEquippedStack(s);
                if (!stack.isEmpty()) stacks.add(stack);
            }
            g.getMatrices().push();
            g.getMatrices().translate(0, top, 0);
            g.getMatrices().scale(c.ntItemScale, c.ntItemScale, 1);
            int x = -stacks.size() * 18 / 2;
            for (ItemStack stack : stacks) {
                g.drawItem(stack, x + 1, -18);
                g.drawStackOverlay(tr, stack, x + 1, -18);
                int y = -26;
                if (c.ntDurability && stack.isDamageable()) {
                    int pct = (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage();
                    small(g, tr, pct + "%", x + 9, y, pct > 50 ? 0x55FF55 : pct > 20 ? 0xFFFF55 : 0xFF5555);
                    y -= 6;
                }
                if (c.ntEnchants) {
                    ItemEnchantmentsComponent ench = stack.getEnchantments();
                    for (RegistryEntry<Enchantment> e : ench.getEnchantments()) {
                        String id = e.getKey().map(k -> k.getValue().getPath()).orElse("?");
                        small(g, tr, id.substring(0, Math.min(3, id.length())) + ench.getLevel(e),
                                x + 9, y, 0xFFFFFF);
                        y -= 6;
                    }
                }
                x += 18;
            }
            g.getMatrices().pop();
        }

        if (c.ntEffects) {
            int y = 4;
            g.getMatrices().push();
            g.getMatrices().scale(c.ntEffectScale, c.ntEffectScale, 1);
            for (StatusEffectInstance e : p.getStatusEffects()) {
                Text text = Text.translatable(e.getTranslationKey())
                        .append(" " + (e.getAmplifier() + 1));
                g.drawTextWithShadow(tr, text, -tr.getWidth(text) / 2, y, 0xFFFFFFFF);
                y += 10;
            }
            g.getMatrices().pop();
        }
        g.getMatrices().pop();
    }

    private static void add(MutableText line, String s, int color) {
        if (!line.getString().isEmpty()) line.append(" ");
        line.append(Text.literal(s).withColor(color));
    }

    private static void small(DrawContext g, TextRenderer tr, String s, int cx, int y, int color) {
        g.getMatrices().push();
        g.getMatrices().translate(cx, y, 200);
        g.getMatrices().scale(0.6f, 0.6f, 1);
        g.drawTextWithShadow(tr, s, -tr.getWidth(s) / 2, 0, 0xFF000000 | color);
        g.getMatrices().pop();
    }
}
