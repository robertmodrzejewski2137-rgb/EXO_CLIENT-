package pl.tracers;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.Style;

/** Podmienia twój nick we wszystkim, co gra rysuje (tylko u ciebie). */
public class NameProtect {
    private static final ThreadLocal<String> replaced = new ThreadLocal<>();

    private static String fake() {
        Config c = TracersMod.cfg;
        String n = c.protName.isEmpty() ? "Ukryty" : c.protName;
        return c.protStar ? "\u2726 " + n : n;
    }

    public static String replace(String text) {
        replaced.remove();
        Config c = TracersMod.cfg;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (c == null || !c.protEnabled || mc == null || mc.getSession() == null) return text;
        String real = mc.getSession().getUsername();
        if (real == null || real.isEmpty() || !text.contains(real)) return text;
        String out = text.replace(real, fake());
        replaced.set(out);
        return out;
    }

    /** Koloruje podmieniony nick gradientem (opcjonalnie animowanym). */
    public static CharacterVisitor color(CharacterVisitor visitor) {
        String text = replaced.get();
        if (text == null) return visitor;
        replaced.remove();
        Config c = TracersMod.cfg;
        String fake = fake();
        return (index, style, cp) -> {
            for (int at = text.indexOf(fake); at >= 0; at = text.indexOf(fake, at + fake.length())) {
                if (index >= at && index < at + fake.length()) {
                    double time = c.protRainbow ? System.currentTimeMillis() / 250.0 : 0;
                    float t = (float) (Math.sin(time - (index - at) * 0.6) * 0.5 + 0.5);
                    Style s = style.withColor(mix(Config.rgb(c.protColor), Config.rgb(c.protColor2), t));
                    return visitor.accept(index, s, cp);
                }
            }
            return visitor.accept(index, style, cp);
        };
    }

    static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }
}
