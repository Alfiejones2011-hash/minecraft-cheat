package dev.mobassist;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

final class Targets {
    /** Mobs only. Players are never a Mob, so they can never be selected. */
    static boolean valid(LocalPlayer player, Entity e) {
        if (!(e instanceof Mob mob) || !mob.isAlive()) return false;
        if (!Config.on(mob instanceof Enemy ? "target.hostile" : "target.passive")) return false;
        if (Config.on("target.ignoreTeam") && player.isAlliedTo(mob)) return false;
        return !(Config.on("target.ignoreInvisible") && mob.isInvisible());
    }

    /** Distance from the eyes to the closest point of the hitbox. */
    static double distance(LocalPlayer player, Entity e) {
        Vec3 eye = player.getEyePosition();
        var box = e.getBoundingBox();
        double x = Math.max(box.minX, Math.min(eye.x, box.maxX)) - eye.x;
        double y = Math.max(box.minY, Math.min(eye.y, box.maxY)) - eye.y;
        double z = Math.max(box.minZ, Math.min(eye.z, box.maxZ)) - eye.z;
        return Math.sqrt(x * x + y * y + z * z);
    }
}
