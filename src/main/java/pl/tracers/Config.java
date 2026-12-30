package pl.tracers;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

public class Config {
    public boolean enabled = false, players = true, friends = true, monsters = false;
    public boolean stem = true, distanceColor = false, holdMode = false, noJumpDelay = false, notifications = true;
    public boolean fpEnabled = false, fpBlocksOnly = false, fpHoldMode = false, fpNotifications = true;
    public int fpCooldown = 1, fpKey = 0;
    public boolean npEnabled = false, npEntities = true, npFluids = true, npBlocks = true;
    public boolean npHoldMode = false, npNotifications = true;
    public int npKey = 0;
    public boolean atEnabled = false, atStands = true, atMinecarts = true, atBoats = true;
    public boolean atFrames = false, atItems = false, atHoldMode = false, atNotifications = true;
    public int atKey = 0;
    public boolean slEnabled = false, slNotifications = true;
    public int slMask = 1, slKey = 0; // bit 0 = slot 1
    public boolean noFriendDamage = true, frMiddle = true, frNotifications = true;
    public boolean invMove = true;
    public boolean nbEnabled = true, nbMove = false;
    public boolean fcStopOnDamage = true;
    public int fcKey = 295; // F6
    public float fcSpeed = 0.5f;
    public boolean ntEnabled = false, ntGlass = false, ntFriends = true;
    public boolean ntRank = true, ntItems = true, ntEnchants = false, ntDurability = true, ntEffects = true;
    public boolean ntPing = true, ntGamemode = false, ntUsername = true, ntDistance = true;
    public boolean ntOnRelease = false, ntNotifications = true;
    public int ntHealth = 0, ntRange = 256, ntKey = 78; // 0 off, 1 liczba, 2 procent; N
    public float ntTextScale = 1.0f, ntItemScale = 0.9f, ntEffectScale = 0.7f;
    public String ntNameColor = "FFFFFF", ntFriendColor = "BE6EFF", ntFill = "000000CD", ntAccentColor = "FFFFFFAA";
    public float width = 1.0f;
    public int maxDistance = 256;
    public int pos = 1; // 0 dół, 1 środek, 2 góra
    public String playerColor = "FF0000", friendColor = "8000FF", monsterColor = "FFAA00";
    public String friendNames = "";
    public int key = 86; // V
    // Name Protect
    public boolean protEnabled = false, protRainbow = true, protStar = true;
    public String protName = "Ukryty", protColor = "8B5CF6", protColor2 = "22D3EE";
    // Hity
    public boolean hitEnabled = false, hitParticles = true, hitSound = true, hitMarker = true;
    public int hitStyle = 0, hitAmount = 2;
    public String hitColor = "FFFFFF";
    // Item ESP
    public boolean espEnabled = false, espTracer = true;
    public String espColor = "00FFD0";
    public java.util.List<String> espItems = new java.util.ArrayList<>();
    // Perły
    public boolean pearlHeld = false, pearlFlying = false;
    public String pearlColor = "C040FF";
    // FPS Boost
    public boolean fpsBoost = false, fpsCull = true;
    public int fpsEntityDist = 48, fpsViewDist = 8;
    public int[] fpsBackup; // ustawienia gry sprzed boosta
    // Procenciarz
    public boolean swordHud = true;
    // Anty Kostka
    public java.util.List<String> kostkaLayout = new java.util.ArrayList<>();
    public int kostkaSaveKey = 0, kostkaKey = 0, kostkaDelay = 2;

    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("exoclient.json"); }
    private static Path oldPath() { return FabricLoader.getInstance().getConfigDir().resolve("tracers.json"); }

    public static Config load() {
        try {
            Config c = new GsonBuilder().create().fromJson(Files.readString(Files.exists(path()) ? path() : oldPath()), Config.class);
            if (c != null) return c;
        } catch (Exception ignored) { }
        return new Config();
    }

    public void save() {
        if (Panic.active) return; // po self destruct nic nie nadpisujemy
        try { Files.writeString(path(), new GsonBuilder().setPrettyPrinting().create().toJson(this)); }
        catch (Exception e) { e.printStackTrace(); }
    }

    public static int rgb(String hex) {
        try { return Integer.parseInt(hex, 16) & 0xFFFFFF; } catch (Exception e) { return 0xFFFFFF; }
    }

    /** index = indeks w ekwipunku, pasek to 0-8 */
    public boolean isLocked(int index) {
        return slEnabled && index >= 0 && index < 9 && (slMask & (1 << index)) != 0;
    }

    public java.util.List<String> friendList() {
        java.util.List<String> list = new java.util.ArrayList<>();
        for (String s : friendNames.split("[, ]+")) if (!s.isEmpty()) list.add(s);
        return list;
    }

    public void addFriend(String name) {
        if (name.isEmpty() || isFriend(name)) return;
        friendNames = String.join(",", friendList()) + "," + name;
        save();
    }

    public void removeFriend(String name) {
        java.util.List<String> list = friendList();
        list.removeIf(s -> s.equalsIgnoreCase(name));
        friendNames = String.join(",", list);
        save();
    }

    /** RRGGBB albo RRGGBBAA -> ARGB */
    public static int argb(String hex) {
        try {
            long v = Long.parseLong(hex, 16);
            if (hex.length() == 8) return (int) ((v >>> 8) | ((v & 0xFF) << 24));
            return 0xFF000000 | (int) v;
        } catch (Exception e) { return 0xFFFFFFFF; }
    }

    public boolean isFriend(String name) {
        for (String s : friendNames.split("[, ]+")) if (s.equalsIgnoreCase(name)) return true;
        return false;
    }
}
