package dev.mobassist;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class Triggerbot {
    private int waited;

    void reset() { waited = 0; }

    void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!Config.on("trigger.enabled") || p.isUsingItem() || !holdingAllowed(p)) { reset(); return; }

        Entity target = underCrosshair(mc);
        if (target == null) { reset(); return; }
        // Fixed delay after a target enters the crosshair.
        if (waited++ < Config.get("trigger.delay")) return;

        double dist = Targets.distance(p, target);
        float charge = p.getAttackStrengthScale(0.5f);
        int mode = (int) Config.get("trigger.mode"); // 0 regular, 1 crit, 2 smart

        boolean crit = canCrit(p) && dist <= Config.get("trigger.critRange")
                && charge * 100 >= Config.get("trigger.critCharge");
        boolean regular = dist <= Config.get("trigger.range")
                && charge * 100 >= Config.get("trigger.charge");

        boolean attack = switch (mode) {
            case 0 -> regular;
            case 1 -> crit;
            // Smart: hold while rising (a crit is coming) or inside crit-only range.
            default -> crit || (regular && !(!p.onGround() && p.getDeltaMovement().y > 0)
                    && dist > Config.get("trigger.critOnlyRange"));
        };
        if (attack) {
            mc.gameMode.attack(p, target);
            Compat.swing(p);
        }
    }

    private static boolean canCrit(LocalPlayer p) {
        return p.fallDistance > 0 && !p.onGround() && !p.onClimbable() && !p.isInWater()
                && !p.hasEffect(MobEffects.BLINDNESS) && !p.isPassenger() && !p.isSprinting();
    }

    private static boolean holdingAllowed(LocalPlayer p) {
        String id = BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString();
        boolean weapon = id.endsWith("_sword") || id.endsWith("_axe") || id.endsWith("_spear")
                || id.equals("minecraft:mace") || id.equals("minecraft:trident");
        if (Config.on("trigger.weaponOnly") && !weapon) return false;
        // The two whitelists are independent; when both are on, both must pass.
        if (Config.on("list.items") && !Config.items.contains(id)) return false;
        return !Config.on("list.slots") || Config.on("slot." + p.getInventory().getSelectedSlot());
    }

    /** Nearest valid mob whose hitbox the look ray crosses, never beyond vanilla reach. */
    private static Entity underCrosshair(Minecraft mc) {
        LocalPlayer p = mc.player;
        double reach = p.entityInteractionRange();
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getViewVector(1f).scale(reach));
        Entity best = null;
        double bestDist = reach;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!Targets.valid(p, e)) continue;
            var hit = e.getBoundingBox().clip(eye, end);
            if (hit.isEmpty() && !e.getBoundingBox().contains(eye)) continue;
            if (Config.on("trigger.visible") && !p.hasLineOfSight(e)) continue;
            double d = hit.map(eye::distanceTo).orElse(0.0);
            if (d <= bestDist) { best = e; bestDist = d; }
        }
        return best;
    }
}
