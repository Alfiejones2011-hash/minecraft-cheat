package dev.mobassist;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

final class AimAssist {
    private double yawVel, pitchVel;

    void reset() { yawVel = pitchVel = 0; }

    void tick(Minecraft mc, boolean keyHeld) {
        if (!Config.on("aim.enabled") || (Config.on("aim.needKey") && !keyHeld)) { reset(); return; }
        LocalPlayer p = mc.player;
        Entity target = pick(mc);
        if (target == null) { reset(); return; }

        float[] err = angles(p, target);
        boolean smooth = Config.get("aim.mode") == 1;
        String m = smooth ? "smooth." : "direct.";
        double strength = Config.get(m + "strength") / 100;
        double speed = Config.get(m + "speed") / 100;
        double yaw = err[0] * strength, pitch = err[1] * strength;

        if (smooth) {
            // Ease towards the target, limiting how fast the turn rate may change.
            yawVel = approach(yawVel, yaw / Config.get(m + "factor"));
            pitchVel = approach(pitchVel, pitch / Config.get(m + "factor"));
            yaw = yawVel;
            pitch = pitchVel;
        }
        yaw = clamp(yaw, Math.min(Math.abs(err[0]), Config.get(m + "h") * speed));
        pitch = clamp(pitch, Math.min(Math.abs(err[1]), Config.get(m + "v") * speed));

        // Cap the combined rotation for this tick.
        double length = Math.hypot(yaw, pitch), max = Config.get(m + "max");
        if (length > max) { yaw *= max / length; pitch *= max / length; }

        p.setYRot((float) (p.getYRot() + yaw));
        p.setXRot((float) clamp(p.getXRot() + pitch, 90));
    }

    private static double approach(double current, double wanted) {
        boolean speedingUp = Math.abs(wanted) > Math.abs(current);
        double step = Config.get(speedingUp ? "smooth.accel" : "smooth.decel");
        return current + clamp(wanted - current, step);
    }

    private static double clamp(double v, double limit) { return Math.max(-limit, Math.min(limit, v)); }

    /** Yaw and pitch still needed to look at the middle of the hitbox. */
    private static float[] angles(LocalPlayer p, Entity e) {
        Vec3 d = e.getBoundingBox().getCenter().subtract(p.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new float[] { Mth.wrapDegrees(yaw - p.getYRot()), pitch - p.getXRot() };
    }

    private Entity pick(Minecraft mc) {
        LocalPlayer p = mc.player;
        double range = Config.get("aim.range"), fov = Config.get("aim.fov");
        int priority = (int) Config.get("aim.priority");
        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!Targets.valid(p, e)) continue;
            double dist = Targets.distance(p, e);
            float[] a = angles(p, e);
            double angle = Math.hypot(a[0], a[1]);
            if (dist > range || angle > fov / 2) continue;
            if (Config.on("aim.visible") && !p.hasLineOfSight(e)) continue;
            double health = ((LivingEntity) e).getHealth();
            double both = dist / range + angle / (fov / 2);
            double score = switch (priority) { // lower wins
                case 0 -> dist;
                case 1 -> health;
                case 2 -> -health;
                case 3 -> angle;
                case 4 -> both;
                default -> both + 0.5 * health / ((LivingEntity) e).getMaxHealth() - (e instanceof Enemy ? 1 : 0);
            };
            if (score < bestScore) { best = e; bestScore = score; }
        }
        return best;
    }
}
