package dev.mobassist;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class MobAssist implements ClientModInitializer {
    private final AimAssist aim = new AimAssist();
    private final Triggerbot trigger = new Triggerbot();

    @Override
    public void onInitializeClient() {
        Config.load(Config.lastProfile());
        KeyMapping menu = Compat.key("key.mobassist.menu", "key.keyboard.right.shift");
        KeyMapping toggleTrigger = Compat.key("key.mobassist.trigger", "key.keyboard.r");
        KeyMapping toggleAim = Compat.key("key.mobassist.aim", "key.keyboard.g");
        KeyMapping holdAim = Compat.key("key.mobassist.aim_hold", "key.keyboard.v");

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) Compat.setScreen(mc, new MenuScreen());
            while (toggleTrigger.consumeClick()) Config.toggle("trigger.enabled");
            while (toggleAim.consumeClick()) Config.toggle("aim.enabled");
            if (!allowed(mc) || Compat.screenOpen(mc)) {
                aim.reset();
                trigger.reset();
                return;
            }
            // Aim first, so the triggerbot sees this tick's rotation.
            aim.tick(mc, holdAim.isDown());
            trigger.tick(mc);
        });
    }

    /** Private single-player worlds only: no servers, no open-to-LAN. */
    static boolean allowed(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.player.isAlive() && !mc.player.isSpectator()
                && mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().isPublished();
    }
}
