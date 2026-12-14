package dev.mobassist;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

/** The only code that differs between Minecraft versions. */
final class Compat {
    static KeyMapping key(String id, String defaultKey) {
        int code = InputConstants.getKey(defaultKey).getValue();
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(id, code, KeyMapping.Category.MISC));
    }

    static void setScreen(Minecraft mc, Screen screen) { mc.gui.setScreen(screen); }

    static boolean screenOpen(Minecraft mc) { return mc.gui.screen() != null; }

    static void swing(LocalPlayer player) {
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }
}
