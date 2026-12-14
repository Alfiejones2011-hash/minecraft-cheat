package dev.mobassist;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

/** The only code that differs between Minecraft versions. */
final class Compat {
    static KeyMapping key(String id, String defaultKey) {
        int code = InputConstants.getKey(defaultKey).getValue();
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(id, code, KeyMapping.Category.MISC));
    }

    static void setScreen(Minecraft mc, Screen screen) { mc.setScreen(screen); }

    static boolean screenOpen(Minecraft mc) { return mc.screen != null; }

    static void swing(LocalPlayer player) {
        player.swing(InteractionHand.MAIN_HAND);
    }
}
