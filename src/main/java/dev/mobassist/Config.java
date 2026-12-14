package dev.mobassist;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Every setting is declared once here; the menu and the saved files are built from this list. */
final class Config {
    record Setting(String tab, String key, String label, double def, double min, double max,
                   double step, String[] options) {
        boolean isToggle() { return options == null && step == 0; }
    }

    static final Map<String, Setting> SETTINGS = new LinkedHashMap<>();
    private static final Map<String, Double> values = new HashMap<>();
    static final Set<String> items = new TreeSet<>();
    static String profile = "default";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final class Data { Map<String, Double> values; Set<String> items; }

    private static void bool(String tab, String key, String label, boolean def) {
        SETTINGS.put(key, new Setting(tab, key, label, def ? 1 : 0, 0, 1, 0, null));
    }
    private static void num(String tab, String key, String label, double def, double min, double max, double step) {
        SETTINGS.put(key, new Setting(tab, key, label, def, min, max, step, null));
    }
    private static void choice(String tab, String key, String label, int def, String... options) {
        SETTINGS.put(key, new Setting(tab, key, label, def, 0, options.length - 1, 1, options));
    }

    static {
        bool("Combat", "trigger.enabled", "Triggerbot", false);
        bool("Combat", "aim.enabled", "Aim Assist", false);

        String t = "Triggerbot";
        choice(t, "trigger.mode", "Attack mode", 2, "Regular", "Crit only", "Smart crit");
        num(t, "trigger.charge", "Regular charge %", 100, 50, 100, 1);
        num(t, "trigger.critCharge", "Crit charge %", 90, 50, 100, 1);
        num(t, "trigger.delay", "Attack delay (ticks)", 0, 0, 20, 1);
        num(t, "trigger.range", "Regular range", 3, 1, 6, 0.1);
        num(t, "trigger.critRange", "Crit range", 3, 1, 6, 0.1);
        num(t, "trigger.critOnlyRange", "Crit-only range", 0, 0, 6, 0.1);
        bool(t, "trigger.weaponOnly", "Weapons only", true);
        bool(t, "trigger.visible", "Require visible", true);

        String a = "Aim Assist";
        choice(a, "aim.mode", "Aim maths", 1, "Direct", "Smooth");
        choice(a, "aim.priority", "Priority", 5, "Closest", "Lowest health", "Highest health",
                "Smallest FOV", "Distance + FOV", "Smart");
        num(a, "aim.fov", "FOV", 90, 10, 360, 5);
        num(a, "aim.range", "Range", 4.5, 1, 8, 0.5);
        bool(a, "aim.needKey", "Only while key held", false);
        bool(a, "aim.visible", "Require visible", true);
        for (String m : new String[] {"direct", "smooth"}) {
            String n = m.equals("direct") ? "Direct: " : "Smooth: ";
            boolean d = m.equals("direct");
            num(a, m + ".speed", n + "speed %", 100, 10, 200, 5);
            num(a, m + ".h", n + "horizontal", d ? 60 : 12, 1, 180, 1);
            num(a, m + ".v", n + "vertical", d ? 60 : 8, 1, 90, 1);
            num(a, m + ".max", n + "max per tick", d ? 90 : 15, 1, 180, 1);
            num(a, m + ".strength", n + "strength %", d ? 100 : 70, 5, 100, 5);
        }
        num(a, "smooth.factor", "Smooth: factor", 3, 1, 10, 0.5);
        num(a, "smooth.accel", "Smooth: acceleration", 3, 0.5, 30, 0.5);
        num(a, "smooth.decel", "Smooth: deceleration", 6, 0.5, 30, 0.5);

        bool("Targeting", "target.hostile", "Hostile mobs", true);
        bool("Targeting", "target.passive", "Other mobs", false);
        bool("Targeting", "target.ignoreTeam", "Ignore teammates", true);
        bool("Targeting", "target.ignoreInvisible", "Ignore invisible", true);

        bool("Whitelists", "list.items", "Item whitelist", false);
        bool("Whitelists", "list.slots", "Hotbar whitelist", false);
        for (int i = 0; i < 9; i++) bool("Slots", "slot." + i, "Slot " + (i + 1), true);
        resetAll();
    }

    static double get(String key) { return values.get(key); }
    static boolean on(String key) { return get(key) > 0.5; }

    static void set(String key, double v) {
        Setting s = SETTINGS.get(key);
        if (s == null || !Double.isFinite(v)) return;
        values.put(key, Math.max(s.min(), Math.min(s.max(), v)));
    }

    static void toggle(String key) { set(key, on(key) ? 0 : 1); save(); }
    static void reset(String key) { set(key, SETTINGS.get(key).def()); }

    static void resetAll() {
        SETTINGS.keySet().forEach(Config::reset);
        items.clear();
    }

    private static Path file(String name) {
        return FabricLoader.getInstance().getConfigDir().resolve("mobassist").resolve(name + ".json");
    }

    static String clean(String name) {
        String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        return s.isEmpty() ? "default" : s;
    }

    static void save() {
        Data d = new Data();
        d.values = values;
        d.items = items;
        try {
            Files.createDirectories(file(profile).getParent());
            Files.writeString(file(profile), GSON.toJson(d));
            Files.writeString(file(profile).resolveSibling("active.txt"), profile);
        } catch (IOException e) {
            System.err.println("[mobassist] save failed: " + e);
        }
    }

    /** The profile used last session. */
    static String lastProfile() {
        try {
            return Files.readString(file("x").resolveSibling("active.txt")).trim();
        } catch (IOException e) {
            return "default";
        }
    }

    /** Switches profile. A missing file gives a fresh profile with defaults. */
    static boolean load(String name) {
        profile = clean(name);
        resetAll();
        if (!Files.exists(file(profile))) return false;
        try {
            Data d = GSON.fromJson(Files.readString(file(profile)), Data.class);
            if (d != null && d.values != null) d.values.forEach((k, v) -> { if (v != null) set(k, v); });
            if (d != null && d.items != null) items.addAll(d.items);
            return true;
        } catch (IOException | RuntimeException e) {
            System.err.println("[mobassist] load failed: " + e);
            return false;
        }
    }
}
