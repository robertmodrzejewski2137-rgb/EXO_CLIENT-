package pl.tracers;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import java.util.*;
import java.util.function.*;

public class TracersScreen extends Screen {
    private static final int W = 470, H = 258, COL = 170, ROW = 18;
    private static final int ACCENT = 0xFF8B5CF6, TEXT = 0xFFE5E5EF, FIELD = 0xFF2A2638;
    private final Config c = TracersMod.cfg;
    private final List<Item> items = new ArrayList<>();
    private Item dragging, focused;
    private Item binding;
    private static int tab;
    private static final String[] TABS = {"Tracers", "Fast Place", "No Push", "Anti Trap", "Slot Lock", "Znajomi", "Free Cam", "Name Tags",
            "Name Protect", "Hity", "Item ESP", "Perły", "Anty Kostka", "FPS Boost", "Self Destruct"};
    private static final int[] PAGES = {0, 1, 2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 15, 14};
    private final float[] tabHover = new float[TABS.length];
    private long lastFrame = System.currentTimeMillis();
    private String search = "";
    private int scroll;
    private boolean confirmPanic;
    private String newFriend = "";

    private abstract class Item {
        int col, row, page;
        boolean drag;
        float hover;
        String label;
        int x() { return (width - W) / 2 + 12 + col * (COL + 16); }
        int y() { return (height - H) / 2 + 58 + row * ROW; }
        boolean over(double mx, double my) { return mx >= x() && mx < x() + COL && my >= y() && my < y() + ROW; }
        abstract void draw(DrawContext g);
        void click(double mx) { }
        void key(int key) { }
        void type(char ch) { }
    }

    public TracersScreen() { super(Text.literal("Exo Client")); }

    private void add(int col, int row, String label, Item i) {
        i.col = col; i.row = row; i.label = label; items.add(i);
    }

    private Item toggle(BooleanSupplier get, Consumer<Boolean> set) {
        return new Item() {
            void draw(DrawContext g) {
                boolean on = get.getAsBoolean();
                int bx = x() + COL - 24, by = y() + 3;
                round(g, bx, by, 24, 12, on ? ACCENT : FIELD);
                round(g, bx + (on ? 14 : 2), by + 2, 8, 8, 0xFFFFFFFF);
            }
            void click(double mx) { set.accept(!get.getAsBoolean()); }
        };
    }

    private Item slider(float min, float max, Supplier<Float> get, Consumer<Float> set, String fmt) {
        return new Item() {
            { drag = true; }
            void draw(DrawContext g) {
                int sx = x() + 72, sw = 60;
                int k = sx + (int) ((get.get() - min) / (max - min) * sw);
                g.fill(sx, y() + 8, sx + sw, y() + 10, FIELD);
                g.fill(sx, y() + 8, k, y() + 10, ACCENT);
                round(g, k - 3, y() + 5, 8, 8, ACCENT);
                g.drawText(textRenderer, String.format(fmt, get.get()), sx + sw + 10, y() + 5, TEXT, false);
            }
            void click(double mx) {
                double t = Math.max(0, Math.min(1, (mx - x() - 72) / 60.0));
                set.accept((float) (min + t * (max - min)));
            }
        };
    }

    private Item hex(Supplier<String> get, Consumer<String> set) {
        return hex(get, set, 6);
    }

    private Item hex(Supplier<String> get, Consumer<String> set, int max) {
        return new Item() {
            void draw(DrawContext g) {
                round(g, x() + COL - 72, y() + 2, 72, 14, focused == this ? 0xFF453D63 : FIELD);
                round(g, x() + COL - 69, y() + 5, 8, 8, 0xFF000000 | Config.rgb(get.get()));
                g.drawText(textRenderer, "#" + get.get(), x() + COL - 56, y() + 5, TEXT, false);
            }
            void click(double mx) { set.accept(""); }
            void type(char ch) {
                if (get.get().length() < max && Character.digit(ch, 16) >= 0)
                    set.accept(get.get() + Character.toUpperCase(ch));
            }
        };
    }

    private Item keybind(Supplier<Integer> get, Consumer<Integer> set) {
        return new Item() {
            void draw(DrawContext g) {
                String s = binding == this ? "..." : get.get() <= 0 ? "brak"
                        : InputUtil.fromKeyCode(get.get(), 0).getLocalizedText().getString();
                round(g, x() + COL - 72, y() + 2, 72, 14, binding == this ? ACCENT : FIELD);
                g.drawCenteredTextWithShadow(textRenderer, s, x() + COL - 36, y() + 5, TEXT);
            }
            void click(double mx) { binding = this; }
            void key(int k) {
                if (binding != this) return;
                set.accept(k == 256 ? 0 : k); // ESC usuwa klawisz
                binding = null;
            }
        };
    }

    @Override
    protected void init() {
        items.clear();
        add(0, 0, "Włączone", toggle(() -> c.enabled, v -> c.enabled = v));
        add(0, 1, "Gracze", toggle(() -> c.players, v -> c.players = v));
        add(0, 2, "Znajomi", toggle(() -> c.friends, v -> c.friends = v));
        add(0, 3, "Potwory", toggle(() -> c.monsters, v -> c.monsters = v));
        add(0, 4, "Grubość", slider(0.5f, 6f, () -> c.width, v -> c.width = Math.round(v * 2) / 2f, "%.1f"));
        add(0, 5, "Zasięg", slider(16, 256, () -> (float) c.maxDistance, v -> c.maxDistance = Math.round(v), "%.0f"));
        add(0, 6, "Słupek", toggle(() -> c.stem, v -> c.stem = v));
        add(0, 7, "Cel linii", new Item() {
            void draw(DrawContext g) {
                String s = new String[]{"Dół", "Środek", "Góra"}[c.pos];
                round(g, x() + COL - 56, y() + 2, 56, 14, FIELD);
                g.drawCenteredTextWithShadow(textRenderer, s, x() + COL - 28, y() + 5, TEXT);
            }
            void click(double mx) { c.pos = (c.pos + 1) % 3; }
        });
        add(0, 8, "No Jump Delay", toggle(() -> c.noJumpDelay, v -> c.noJumpDelay = v));
        add(1, 0, "Kolor wg dystansu", toggle(() -> c.distanceColor, v -> c.distanceColor = v));
        add(1, 1, "Gracz", hex(() -> c.playerColor, v -> c.playerColor = v));
        add(1, 2, "Znajomy", hex(() -> c.friendColor, v -> c.friendColor = v));
        add(1, 3, "Potwór", hex(() -> c.monsterColor, v -> c.monsterColor = v));
        add(1, 4, "Tylko gdy trzymam", toggle(() -> c.holdMode, v -> c.holdMode = v));
        add(1, 5, "Powiadomienia", toggle(() -> c.notifications, v -> c.notifications = v));
        add(1, 6, "Klawisz", keybind(() -> c.key, v -> c.key = v));
        add(1, 7, "Inventory Move", toggle(() -> c.invMove, v -> c.invMove = v));

        int first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.fpEnabled, v -> c.fpEnabled = v));
        add(0, 1, "Tryb", new Item() {
            void draw(DrawContext g) {
                round(g, x() + COL - 72, y() + 2, 72, 14, FIELD);
                g.drawCenteredTextWithShadow(textRenderer, c.fpBlocksOnly ? "Bloki" : "Wszystko", x() + COL - 36, y() + 5, TEXT);
            }
            void click(double mx) { c.fpBlocksOnly = !c.fpBlocksOnly; }
        });
        add(0, 2, "Cooldown", slider(0, 4, () -> (float) c.fpCooldown, v -> c.fpCooldown = Math.round(v), "%.0f"));
        add(1, 0, "Tylko gdy trzymam", toggle(() -> c.fpHoldMode, v -> c.fpHoldMode = v));
        add(1, 1, "Powiadomienia", toggle(() -> c.fpNotifications, v -> c.fpNotifications = v));
        add(1, 2, "Klawisz", keybind(() -> c.fpKey, v -> c.fpKey = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 1;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.npEnabled, v -> c.npEnabled = v));
        add(0, 1, "Moby i gracze", toggle(() -> c.npEntities, v -> c.npEntities = v));
        add(0, 2, "Woda i lawa", toggle(() -> c.npFluids, v -> c.npFluids = v));
        add(0, 3, "Bloki", toggle(() -> c.npBlocks, v -> c.npBlocks = v));
        add(1, 0, "Tylko gdy trzymam", toggle(() -> c.npHoldMode, v -> c.npHoldMode = v));
        add(1, 1, "Powiadomienia", toggle(() -> c.npNotifications, v -> c.npNotifications = v));
        add(1, 2, "Klawisz", keybind(() -> c.npKey, v -> c.npKey = v));
        add(0, 5, "No Bad Effects", toggle(() -> c.nbEnabled, v -> c.nbEnabled = v));
        add(0, 6, "+ spowolnienie/lewitacja", toggle(() -> c.nbMove, v -> c.nbMove = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 2;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.atEnabled, v -> c.atEnabled = v));
        add(0, 1, "Stojaki na zbroję", toggle(() -> c.atStands, v -> c.atStands = v));
        add(0, 2, "Wagoniki", toggle(() -> c.atMinecarts, v -> c.atMinecarts = v));
        add(0, 3, "Łódki", toggle(() -> c.atBoats, v -> c.atBoats = v));
        add(0, 4, "Ramki i obrazy", toggle(() -> c.atFrames, v -> c.atFrames = v));
        add(0, 5, "Leżące przedmioty", toggle(() -> c.atItems, v -> c.atItems = v));
        add(1, 0, "Tylko gdy trzymam", toggle(() -> c.atHoldMode, v -> c.atHoldMode = v));
        add(1, 1, "Powiadomienia", toggle(() -> c.atNotifications, v -> c.atNotifications = v));
        add(1, 2, "Klawisz", keybind(() -> c.atKey, v -> c.atKey = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 3;

        first = items.size();
        for (int s = 0; s < 9; s++) {
            int bit = 1 << s;
            add(0, s, "Slot " + (s + 1), toggle(() -> (c.slMask & bit) != 0,
                    v -> c.slMask = v ? c.slMask | bit : c.slMask & ~bit));
        }
        add(1, 0, "Włączone", toggle(() -> c.slEnabled, v -> c.slEnabled = v));
        add(1, 1, "Powiadomienia", toggle(() -> c.slNotifications, v -> c.slNotifications = v));
        add(1, 2, "Klawisz", keybind(() -> c.slKey, v -> c.slKey = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 4;

        first = items.size();
        add(0, 0, "Wpisz nick i Enter:", new Item() {
            void draw(DrawContext g) { }
        });
        add(0, 1, "", new Item() {
            void draw(DrawContext g) {
                round(g, x(), y() + 1, COL, 15, focused == this ? 0xFF453D63 : FIELD);
                g.drawText(textRenderer, focused == this ? newFriend + "_" : newFriend, x() + 4, y() + 5, TEXT, false);
            }
            void type(char ch) {
                if (newFriend.length() < 17 && (Character.isLetterOrDigit(ch) || ch == '_' || ch == '.'))
                    newFriend += ch;
            }
            void key(int key) {
                if (key == 259 && !newFriend.isEmpty()) newFriend = newFriend.substring(0, newFriend.length() - 1);
                if (key == 257 || key == 335) { c.addFriend(newFriend); newFriend = ""; }
            }
        });
        for (int n = 0; n < 12; n++) { // lista: kliknięcie usuwa
            int idx = n;
            add(n < 7 ? 0 : 1, n < 7 ? n + 2 : n - 3, "", new Item() {
                void draw(DrawContext g) {
                    List<String> list = c.friendList();
                    if (idx >= list.size()) return;
                    g.drawText(textRenderer, list.get(idx), x() + 4, y() + 5, TEXT, false);
                    g.drawText(textRenderer, "✕", x() + COL - 10, y() + 5, 0xFFFF5555, false);
                }
                void click(double mx) {
                    List<String> list = c.friendList();
                    if (idx < list.size() && mx >= x() + COL - 16) c.removeFriend(list.get(idx));
                }
            });
        }
        add(1, 0, "No Friend Damage", toggle(() -> c.noFriendDamage, v -> c.noFriendDamage = v));
        add(1, 1, "Środkowy przycisk", toggle(() -> c.frMiddle, v -> c.frMiddle = v));
        add(1, 2, "Powiadomienia", toggle(() -> c.frNotifications, v -> c.frNotifications = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 5;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> FreeCam.active, v -> FreeCam.toggle(client)));
        add(0, 1, "Szybkość", slider(0.1f, 3f, () -> c.fcSpeed, v -> c.fcSpeed = Math.round(v * 10) / 10f, "%.1f"));
        add(1, 0, "Wyłącz po obrażeniach", toggle(() -> c.fcStopOnDamage, v -> c.fcStopOnDamage = v));
        add(1, 1, "Klawisz", keybind(() -> c.fcKey, v -> c.fcKey = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 6;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.ntEnabled, v -> c.ntEnabled = v));
        add(0, 1, "Styl", button(() -> c.ntGlass ? "Glass" : "Vanilla", () -> c.ntGlass = !c.ntGlass));
        add(0, 2, "Znajomi", toggle(() -> c.ntFriends, v -> c.ntFriends = v));
        add(0, 3, "Zasięg", slider(16, 256, () -> (float) c.ntRange, v -> c.ntRange = Math.round(v), "%.0f"));
        add(0, 4, "Ranga", toggle(() -> c.ntRank, v -> c.ntRank = v));
        add(0, 5, "Nick", toggle(() -> c.ntUsername, v -> c.ntUsername = v));
        add(0, 6, "Życie", button(() -> new String[]{"Wył", "Liczba", "Procent"}[c.ntHealth],
                () -> c.ntHealth = (c.ntHealth + 1) % 3));
        add(0, 7, "Ping", toggle(() -> c.ntPing, v -> c.ntPing = v));
        add(0, 8, "Tryb gry", toggle(() -> c.ntGamemode, v -> c.ntGamemode = v));
        add(1, 0, "Dystans", toggle(() -> c.ntDistance, v -> c.ntDistance = v));
        add(1, 1, "Itemy", toggle(() -> c.ntItems, v -> c.ntItems = v));
        add(1, 2, "Enchanty", toggle(() -> c.ntEnchants, v -> c.ntEnchants = v));
        add(1, 3, "Wytrzymałość", toggle(() -> c.ntDurability, v -> c.ntDurability = v));
        add(1, 4, "Efekty", toggle(() -> c.ntEffects, v -> c.ntEffects = v));
        add(1, 6, "", button(() -> "Wygląd >", () -> tab = 8));
        for (int i = first; i < items.size(); i++) items.get(i).page = 7;

        first = items.size();
        add(0, 0, "Tekst", slider(0.5f, 2f, () -> c.ntTextScale, v -> c.ntTextScale = Math.round(v * 10) / 10f, "%.1f"));
        add(0, 1, "Itemy", slider(0.5f, 2f, () -> c.ntItemScale, v -> c.ntItemScale = Math.round(v * 10) / 10f, "%.1f"));
        add(0, 2, "Efekty", slider(0.5f, 2f, () -> c.ntEffectScale, v -> c.ntEffectScale = Math.round(v * 10) / 10f, "%.1f"));
        add(0, 3, "Kolor nicku", hex(() -> c.ntNameColor, v -> c.ntNameColor = v));
        add(0, 4, "Kolor znajomego", hex(() -> c.ntFriendColor, v -> c.ntFriendColor = v));
        add(0, 5, "Tło", hex(() -> c.ntFill, v -> c.ntFill = v, 8));
        add(0, 6, "Akcent", hex(() -> c.ntAccentColor, v -> c.ntAccentColor = v, 8));
        add(1, 0, "Po puszczeniu", toggle(() -> c.ntOnRelease, v -> c.ntOnRelease = v));
        add(1, 1, "Powiadomienia", toggle(() -> c.ntNotifications, v -> c.ntNotifications = v));
        add(1, 2, "Klawisz", keybind(() -> c.ntKey, v -> c.ntKey = v));
        add(1, 6, "", button(() -> "< Wróć", () -> tab = 7));
        for (int i = first; i < items.size(); i++) items.get(i).page = 8;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.protEnabled, v -> c.protEnabled = v));
        add(0, 1, "Nowy nick", text(() -> c.protName, v -> c.protName = v));
        add(0, 2, "Gwiazdka", toggle(() -> c.protStar, v -> c.protStar = v));
        add(1, 0, "Animowany gradient", toggle(() -> c.protRainbow, v -> c.protRainbow = v));
        add(1, 1, "Kolor 1", hex(() -> c.protColor, v -> c.protColor = v));
        add(1, 2, "Kolor 2", hex(() -> c.protColor2, v -> c.protColor2 = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 9;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.hitEnabled, v -> c.hitEnabled = v));
        add(0, 1, "Cząsteczki", toggle(() -> c.hitParticles, v -> c.hitParticles = v));
        add(0, 2, "Styl", button(() -> new String[]{"Kryt", "Magia", "Serca", "Totem"}[c.hitStyle],
                () -> c.hitStyle = (c.hitStyle + 1) % 4));
        add(0, 3, "Ilość", slider(1, 5, () -> (float) c.hitAmount, v -> c.hitAmount = Math.round(v), "%.0f"));
        add(1, 0, "Dźwięk", toggle(() -> c.hitSound, v -> c.hitSound = v));
        add(1, 1, "Hitmarker", toggle(() -> c.hitMarker, v -> c.hitMarker = v));
        add(1, 2, "Kolor", hex(() -> c.hitColor, v -> c.hitColor = v));
        add(0, 5, "Procenciarz", toggle(() -> c.swordHud, v -> c.swordHud = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 10;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.espEnabled, v -> c.espEnabled = v));
        add(0, 1, "Linie", toggle(() -> c.espTracer, v -> c.espTracer = v));
        add(1, 0, "Kolor", hex(() -> c.espColor, v -> c.espColor = v));
        add(1, 1, "Szukaj", text(() -> search, v -> { search = v; scroll = 0; }));
        for (int i = first; i < items.size(); i++) items.get(i).page = 11;

        first = items.size();
        add(0, 0, "Tor mojej perły", toggle(() -> c.pearlHeld, v -> c.pearlHeld = v));
        add(0, 1, "Tor lecących pereł", toggle(() -> c.pearlFlying, v -> c.pearlFlying = v));
        add(1, 0, "Kolor", hex(() -> c.pearlColor, v -> c.pearlColor = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 12;

        first = items.size();
        add(0, 0, "Zapisz układ", button(() -> "Zapisz", () -> Extras.saveLayout(client)));
        add(0, 1, "Przywróć układ", button(() -> "Przywróć", () -> Extras.restore(client)));
        add(0, 2, "Odstęp (ticki)", slider(0, 8, () -> (float) c.kostkaDelay, v -> c.kostkaDelay = Math.round(v), "%.0f"));
        add(1, 0, "Klawisz zapisu", keybind(() -> c.kostkaSaveKey, v -> c.kostkaSaveKey = v));
        add(1, 1, "Klawisz przywrócenia", keybind(() -> c.kostkaKey, v -> c.kostkaKey = v));
        for (int i = first; i < items.size(); i++) items.get(i).page = 13;

        first = items.size();
        add(0, 0, "Włączone", toggle(() -> c.fpsBoost, v -> FpsBoost.toggle(client)));
        add(0, 1, "Max chunki", slider(2, 16, () -> (float) c.fpsViewDist, v -> c.fpsViewDist = Math.round(v), "%.0f"));
        add(1, 0, "Ukryj dalekie byty", toggle(() -> c.fpsCull, v -> c.fpsCull = v));
        add(1, 1, "Od ilu kratek", slider(16, 128, () -> (float) c.fpsEntityDist, v -> c.fpsEntityDist = Math.round(v), "%.0f"));
        add(0, 3, "Chunki: ustaw przed włączeniem.", new Item() { void draw(DrawContext g) { } });
        for (int i = first; i < items.size(); i++) items.get(i).page = 15;

        first = items.size();
        add(0, 0, "Wyłącz wszystko", button(() -> confirmPanic ? "Na pewno?" : "Destruct", () -> {
            if (confirmPanic) Panic.run(client); else confirmPanic = true;
        }));
        add(0, 2, "Klient wróci po restarcie gry.", new Item() { void draw(DrawContext g) { } });
        for (int i = first; i < items.size(); i++) items.get(i).page = 14;
    }

    private Item text(Supplier<String> get, Consumer<String> set) {
        return new Item() {
            void draw(DrawContext g) {
                round(g, x() + COL - 90, y() + 2, 90, 14, focused == this ? 0xFF453D63 : FIELD);
                String s = textRenderer.trimToWidth(get.get(), 76);
                g.drawText(textRenderer, focused == this ? s + "_" : s, x() + COL - 86, y() + 5, TEXT, false);
            }
            void type(char ch) {
                if (get.get().length() < 16 && (Character.isLetterOrDigit(ch) || ch == '_' || ch == ' '))
                    set.accept(get.get() + ch);
            }
            void key(int k) {
                if (k == 259 && !get.get().isEmpty()) set.accept(get.get().substring(0, get.get().length() - 1));
            }
        };
    }

    // ---------- siatka wyboru itemów (Item ESP) ----------
    private static final int CELL = 18, GRID_COLS = 24, GRID_ROWS = 7;

    private int gridX() { return (width - W) / 2 + 19; }
    private int gridY() { return (height - H) / 2 + 58 + 2 * ROW + 4; }

    private List<net.minecraft.item.Item> found() {
        String q = search.toLowerCase(Locale.ROOT).trim();
        List<net.minecraft.item.Item> out = new ArrayList<>();
        for (net.minecraft.item.Item it : net.minecraft.registry.Registries.ITEM) {
            if (it == net.minecraft.item.Items.AIR) continue;
            String id = net.minecraft.registry.Registries.ITEM.getId(it).toString();
            if (q.isEmpty() || id.contains(q) || it.getName().getString().toLowerCase(Locale.ROOT).contains(q))
                out.add(it);
        }
        // wybrane na górze
        out.sort(Comparator.comparing((net.minecraft.item.Item it) ->
                !c.espItems.contains(net.minecraft.registry.Registries.ITEM.getId(it).toString())));
        return out;
    }

    private net.minecraft.item.Item cell(List<net.minecraft.item.Item> list, double mx, double my) {
        if (mx < gridX() || my < gridY()) return null;
        int col = (int) (mx - gridX()) / CELL, row = (int) (my - gridY()) / CELL;
        int idx = (row + scroll) * GRID_COLS + col;
        return col < GRID_COLS && row < GRID_ROWS && idx < list.size() ? list.get(idx) : null;
    }

    private void drawGrid(DrawContext g, int mx, int my) {
        List<net.minecraft.item.Item> list = found();
        for (int n = 0; n < GRID_COLS * GRID_ROWS; n++) {
            int idx = scroll * GRID_COLS + n;
            if (idx >= list.size()) break;
            net.minecraft.item.Item it = list.get(idx);
            int x = gridX() + n % GRID_COLS * CELL, y = gridY() + n / GRID_COLS * CELL;
            boolean on = c.espItems.contains(net.minecraft.registry.Registries.ITEM.getId(it).toString());
            if (on) round(g, x, y, CELL, CELL, ACCENT);
            else if (cell(list, mx, my) == it) round(g, x, y, CELL, CELL, 0xFF453D63);
            g.drawItem(it.getDefaultStack(), x + 1, y + 1);
        }
        net.minecraft.item.Item hovered = cell(list, mx, my);
        if (hovered != null) g.drawTooltip(textRenderer, hovered.getName(), mx, my);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (tab != 11) return false;
        int max = Math.max(0, (found().size() + GRID_COLS - 1) / GRID_COLS - GRID_ROWS);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical)));
        return true;
    }

    /** pozycje zakładek w dwóch rzędach: {x, y, szerokość} */
    private int[][] tabBoxes() {
        int left = (width - W) / 2 + 12, top = (height - H) / 2;
        int[][] out = new int[TABS.length][];
        int x = left, y = top + 22;
        for (int i = 0; i < TABS.length; i++) {
            int w = textRenderer.getWidth(TABS[i]);
            if (x + w > left + W - 24) { x = left; y += 14; }
            out[i] = new int[]{x, y, w};
            x += w + 12;
        }
        return out;
    }

    private static float ease(float now, boolean on, float dt) {
        return now + ((on ? 1 : 0) - now) * Math.min(1, dt * 14);
    }

    private Item button(Supplier<String> text, Runnable action) {
        return new Item() {
            void draw(DrawContext g) {
                round(g, x() + COL - 72, y() + 2, 72, 14, FIELD);
                g.drawCenteredTextWithShadow(textRenderer, text.get(), x() + COL - 36, y() + 5, TEXT);
            }
            void click(double mx) { action.run(); }
        };
    }

    private static void round(DrawContext g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        renderBackground(g, mx, my, delta);
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        int x = (width - W) / 2, y = (height - H) / 2;

        // pulsująca ramka i panel
        float pulse = (float) (Math.sin(now / 600.0) * 0.5 + 0.5);
        int glow = NameProtect.mix(0x8B5CF6, 0x22D3EE, pulse);
        round(g, x - 2, y - 2, W + 4, H + 4, 0x50000000 | glow);
        round(g, x, y, W, H, 0xF0171520);
        // unoszące się drobinki
        for (int i = 0; i < 28; i++) {
            int px = x + 6 + (i * 83 + (int) (Math.sin(now / 900.0 + i) * 8) + 8) % (W - 12);
            int py = y + H - 4 - (int) ((now / (40 + i % 5 * 12) + i * 47) % (H - 8));
            g.fill(px, py, px + 1, py + 1, 0x50000000 | glow);
        }
        // tytuł z falującym gradientem
        String title = "✦ Exo Client";
        int tx = x + 12;
        for (int i = 0; i < title.length(); i++) {
            String ch = title.substring(i, i + 1);
            float t = (float) (Math.sin(now / 300.0 - i * 0.5) * 0.5 + 0.5);
            g.drawText(textRenderer, ch, tx, y + 8, 0xFF000000 | NameProtect.mix(0x8B5CF6, 0x22D3EE, t), false);
            tx += textRenderer.getWidth(ch);
        }

        int[][] boxes = tabBoxes();
        for (int i = 0; i < TABS.length; i++) {
            int[] t = boxes[i];
            boolean active = tab == PAGES[i] || (PAGES[i] == 7 && tab == 8);
            boolean over = mx >= t[0] - 6 && mx < t[0] + t[2] + 6 && my >= t[1] - 3 && my < t[1] + 11;
            tabHover[i] = ease(tabHover[i], over || active, dt);
            int lift = over ? 1 : 0;
            g.drawText(textRenderer, TABS[i], t[0], t[1] - lift, active || over ? 0xFF000000 | glow : TEXT, false);
            int half = (int) (t[2] * tabHover[i] / 2);
            if (half > 0) g.fill(t[0] + t[2] / 2 - half, t[1] + 9, t[0] + t[2] / 2 + half, t[1] + 10, 0xFF000000 | glow);
        }
        g.fill(x + 12, y + 50, x + W - 12, y + 51, 0xFF000000 | glow);

        for (Item i : items) {
            if (i.page != tab) continue;
            i.hover = ease(i.hover, i.over(mx, my), dt);
            int alpha = (int) (i.hover * 60);
            if (alpha > 3) {
                round(g, i.x() - 4, i.y(), COL + 8, ROW, alpha << 24 | glow);
                int h = (int) (ROW / 2 * i.hover);
                g.fill(i.x() - 4, i.y() + ROW / 2 - h, i.x() - 2, i.y() + ROW / 2 + h, 0xFF000000 | glow);
            }
            g.drawText(textRenderer, i.label, i.x() + Math.round(i.hover * 3), i.y() + 5, TEXT, false);
            i.draw(g);
        }
        if (tab == 11) drawGrid(g, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        focused = null;
        binding = null;
        int[][] boxes = tabBoxes();
        for (int i = 0; i < TABS.length; i++) {
            int[] t = boxes[i];
            if (mx >= t[0] - 6 && mx < t[0] + t[2] + 6 && my >= t[1] - 3 && my < t[1] + 11) {
                tab = PAGES[i];
                confirmPanic = false;
                return true;
            }
        }
        if (tab == 11) {
            net.minecraft.item.Item it = cell(found(), mx, my);
            if (it != null) {
                String id = net.minecraft.registry.Registries.ITEM.getId(it).toString();
                if (!c.espItems.remove(id)) c.espItems.add(id);
                return true;
            }
        }
        for (Item i : items) if (i.page == tab && i.over(mx, my)) {
            focused = dragging = i;
            i.click(mx);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragging != null && dragging.drag) dragging.click(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) { dragging = null; return true; }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding != null) {
            binding.key(key);
            return true;
        }
        if (focused != null) focused.key(key);
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char ch, int mods) {
        if (focused != null) focused.type(ch);
        return true;
    }

    @Override
    public void removed() { c.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
