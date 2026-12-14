package dev.mobassist;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Built only from vanilla widgets, so no version-specific drawing code is needed. */
final class MenuScreen extends Screen {
    private static final String[] TABS = {"Combat", "Triggerbot", "Aim Assist", "Targeting", "Whitelists", "Settings"};
    private String tab = "Combat", search = "", itemText = "";
    private int page;

    MenuScreen() { super(Component.literal("Mob Assist")); }

    private Button button(String text, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    private EditBox box(int x, int y, int w, String hint, String value) {
        EditBox e = new EditBox(font, x, y, w, 20, Component.literal(hint));
        e.setMaxLength(64);
        e.setValue(value);
        e.setHint(Component.literal(hint));
        return addRenderableWidget(e);
    }

    @Override
    protected void init() {
        int left = width / 2 - 155;
        for (int i = 0; i < TABS.length; i++) {
            String name = TABS[i];
            button(name, left + (i % 3) * 104, 6 + (i / 3) * 22, 102,
                    () -> { tab = name; search = ""; page = 0; rebuildWidgets(); })
                    .active = !name.equals(tab) || !search.isEmpty();
        }
        EditBox find = box(left, 52, 250, "Search settings, press Find", search);
        button("Find", left + 254, 52, 56, () -> { search = find.getValue(); page = 0; rebuildWidgets(); });

        List<Runnable> rows = new ArrayList<>();
        int[] y = {76};
        String query = search.toLowerCase(Locale.ROOT);
        for (Config.Setting s : Config.SETTINGS.values()) {
            boolean show = query.isEmpty() ? s.tab().equals(tab) : s.label().toLowerCase(Locale.ROOT).contains(query);
            if (show) rows.add(() -> setting(s, left, y[0]));
        }
        if (query.isEmpty() && tab.equals("Whitelists")) whitelistRows(rows, left, y);
        if (query.isEmpty() && tab.equals("Settings")) profileRows(rows, left, y);

        int perPage = Math.max(1, (height - 76 - 26) / 22);
        int pages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (Runnable row : rows.subList(page * perPage, Math.min(rows.size(), (page + 1) * perPage))) {
            row.run();
            y[0] += 22;
        }
        int bottom = height - 24;
        button("<", left, bottom, 30, () -> { page--; rebuildWidgets(); }).active = page > 0;
        button(">", left + 34, bottom, 30, () -> { page++; rebuildWidgets(); }).active = page < pages - 1;
        button("Done (profile: " + Config.profile + ")", left + 100, bottom, 210, this::onClose);
    }

    private static String text(Config.Setting s) {
        double v = Config.get(s.key());
        if (s.options() != null) return s.label() + ": " + s.options()[(int) v];
        if (s.isToggle()) return (v > 0.5 ? "[x] " : "[ ] ") + s.label();
        return s.label() + ": " + (s.step() < 1 ? String.format(Locale.ROOT, "%.1f", v) : String.valueOf((int) v));
    }

    private void setting(Config.Setting s, int x, int y) {
        if (s.options() != null || s.isToggle()) {
            // Click to cycle through modes or tick and untick.
            button(text(s), x, y, 264, () -> {
                Config.set(s.key(), (Config.get(s.key()) + 1) % (s.max() + 1));
                rebuildWidgets();
            });
        } else {
            double start = (Config.get(s.key()) - s.min()) / (s.max() - s.min());
            addRenderableWidget(new AbstractSliderButton(x, y, 264, 20, Component.literal(text(s)), start) {
                @Override
                protected void updateMessage() { setMessage(Component.literal(text(s))); }

                @Override
                protected void applyValue() {
                    double raw = s.min() + value * (s.max() - s.min());
                    Config.set(s.key(), Math.round(raw / s.step()) * s.step());
                }
            });
        }
        button("Reset", x + 268, y, 42, () -> { Config.reset(s.key()); rebuildWidgets(); });
    }

    private void whitelistRows(List<Runnable> rows, int x, int[] y) {
        rows.add(() -> {
            EditBox e = box(x, y[0], 160, "minecraft:diamond_sword", itemText);
            e.setResponder(v -> itemText = v);
            button("Add", x + 164, y[0], 44, () -> {
                String id = itemText.trim().toLowerCase(Locale.ROOT);
                if (!id.contains(":")) id = "minecraft:" + id;
                String wanted = id;
                // Only accept ids that exist in the item registry.
                if (BuiltInRegistries.ITEM.keySet().stream().anyMatch(k -> k.toString().equals(wanted))) {
                    Config.items.add(wanted);
                    itemText = "";
                    rebuildWidgets();
                }
            });
            button("Add held", x + 212, y[0], 98, () -> {
                if (minecraft.player == null || minecraft.player.getMainHandItem().isEmpty()) return;
                Config.items.add(BuiltInRegistries.ITEM.getKey(minecraft.player.getMainHandItem().getItem()).toString());
                rebuildWidgets();
            });
        });
        rows.add(() -> {
            for (int i = 0; i < 9; i++) {
                String key = "slot." + i;
                int n = i + 1;
                button(Config.on(key) ? "[" + n + "]" : String.valueOf(n), x + i * 34, y[0], 32,
                        () -> { Config.toggle(key); rebuildWidgets(); });
            }
        });
        for (String id : Config.items) {
            rows.add(() -> button("Remove " + id, x, y[0], 310, () -> { Config.items.remove(id); rebuildWidgets(); }));
        }
    }

    private void profileRows(List<Runnable> rows, int x, int[] y) {
        String[] name = {Config.profile};
        rows.add(() -> box(x, y[0], 310, "Profile name", name[0]).setResponder(v -> name[0] = v));
        rows.add(() -> {
            button("Save as", x, y[0], 153, () -> { Config.profile = Config.clean(name[0]); Config.save(); rebuildWidgets(); });
            button("Load / new", x + 157, y[0], 153, () -> { Config.save(); Config.load(name[0]); rebuildWidgets(); });
        });
        rows.add(() -> button("Reset everything to default", x, y[0], 310, () -> { Config.resetAll(); rebuildWidgets(); }));
    }

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }
}
