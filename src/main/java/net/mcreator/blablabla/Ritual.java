package net.mcreator.blablabla;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * One player's approach to Lilith, driven tick by tick on the server:
 * 0-40 she bows, 40-110 the bearer rises to her chest, 110-150 the bearer merges into her.
 */
final class Ritual {
    private static final int RISE_AT = 40, MERGE_AT = 110, END_AT = 150;
    private static final double CHEST_HEIGHT = 6.0;
    private static final String RETURN = "blablabla_return";

    enum Result { RUNNING, MERGED, CANCELLED }

    private final ServerPlayer player;
    private final VesselEntity vessel;
    private final Vec3 start, hover, chest;
    private int time;

    private Ritual(ServerPlayer player, VesselEntity vessel, Vec3 start, Vec3 hover, Vec3 chest) {
        this.player = player;
        this.vessel = vessel;
        this.start = start;
        this.hover = hover;
        this.chest = chest;
    }

    /** True if they are in front of her and looking at her. Only the horizontal angle matters. */
    static boolean faceToFace(LilithEntity lilith, ServerPlayer player) {
        Vec3 toPlayer = player.position().subtract(lilith.position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, lilith.yBodyRot).dot(toPlayer) > 0.85
            && Vec3.directionFromRotation(0, player.getYRot()).dot(toPlayer) < -0.85;
    }

    static Ritual begin(ServerLevel level, LilithEntity lilith, ServerPlayer player) {
        Vec3 start = player.position();
        Vec3 front = start.subtract(lilith.position()).multiply(1, 0, 1).normalize();
        Vec3 chest = lilith.position().add(front.scale(0.9)).add(0, CHEST_HEIGHT, 0);
        Vec3 hover = chest.add(front.scale(3));
        float yaw = (float) Math.toDegrees(Math.atan2(front.x, -front.z));

        VesselEntity vessel = new VesselEntity(ThirdImpactMod.VESSEL.get(), level);
        vessel.setOwnerId(player.getId());
        vessel.snapTo(start.x, start.y, start.z, yaw, 0);
        level.addFreshEntity(vessel);

        var saved = AdamCarrier.data(player);
        saved.putDouble(RETURN + "x", start.x);
        saved.putDouble(RETURN + "y", start.y);
        saved.putDouble(RETURN + "z", start.z);
        player.stopRiding();
        player.setYRot(yaw);
        player.setXRot(0);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, END_AT + 20, 4, false, false));
        player.startRiding(vessel, true, true); // forced: works while sneaking too
        player.sendSystemMessage(Component.literal("Lilith reaches out to the Adam within you..."), true);
        return new Ritual(player, vessel, start, hover, chest);
    }

    Result tick(ServerLevel level) {
        if (!player.isAlive() || player.hasDisconnected() || player.level() != level || !vessel.isAlive()) {
            cancel();
            return Result.CANCELLED;
        }
        int t = time++;
        if (t >= END_AT) {
            level.sendParticles(ParticleTypes.END_ROD, chest.x, chest.y + 1, chest.z, 250, 0.4, 0.8, 0.4, 0.6);
            AdamCarrier.release(player);
            cancel();
            return Result.MERGED;
        }
        Vec3 pos = start;
        if (t >= MERGE_AT) {
            if (t == MERGE_AT) vessel.startMerging();
            pos = hover.lerp(chest, ease((t - MERGE_AT) / (double) (END_AT - MERGE_AT)));
        } else if (t >= RISE_AT) {
            pos = start.lerp(hover, ease((t - RISE_AT) / (double) (MERGE_AT - RISE_AT)));
        }
        vessel.setPos(pos.x, pos.y, pos.z);
        if (player.getVehicle() != vessel) player.startRiding(vessel, true, true);
        if (t % 4 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1, pos.z, 6, 0.5, 0.8, 0.5, 0.02);
        }
        return Result.RUNNING;
    }

    /** Removes the vessel and puts the player back on the ground where they started. */
    void cancel() {
        vessel.discard();
        if (!player.hasDisconnected()) restore(player);
    }

    /** Also run at login, in case the game closed in the middle of a ritual. */
    static void restore(ServerPlayer player) {
        var saved = AdamCarrier.data(player);
        if (saved.getDouble(RETURN + "y").isEmpty()) return;
        double x = saved.getDoubleOr(RETURN + "x", player.getX());
        double y = saved.getDoubleOr(RETURN + "y", player.getY());
        double z = saved.getDoubleOr(RETURN + "z", player.getZ());
        for (String axis : new String[] {"x", "y", "z"}) saved.remove(RETURN + axis);
        // A vessel reloaded with the player still blocks dismounting, so remove it first.
        if (player.getVehicle() instanceof VesselEntity left) left.discard();
        player.stopRiding();
        player.teleportTo(x, y, z);
        player.resetFallDistance();
    }

    private static double ease(double x) {
        return x * x * (3 - 2 * x);
    }
}
