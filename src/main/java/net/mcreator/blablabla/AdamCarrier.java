package net.mcreator.blablabla;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Remembers which players carry Adam inside them. Kept through death and relogging. */
public final class AdamCarrier {
    private static final String KEY = "blablabla_adam";
    /** Forge copies this sub-tag to the new player on respawn. */
    private static final String PERSISTED = "PlayerPersisted";

    private AdamCarrier() {}

    static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompoundOrEmpty(PERSISTED);
        root.put(PERSISTED, persisted);
        return persisted;
    }

    public static boolean carries(Player player) {
        return data(player).getBooleanOr(KEY, false);
    }

    static void release(Player player) {
        data(player).remove(KEY);
    }

    /** Moves the Adam in this hand into the player. */
    static void absorb(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (carries(player)) {
            player.sendSystemMessage(Component.literal("Adam already dwells within you."), true);
            return;
        }
        data(player).putBoolean(KEY, true);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(),
                40, 0.3, 0.6, 0.3, 0.05);
        }
        player.sendSystemMessage(Component.literal("Adam now dwells within you. Stand face to face with Lilith.")
            .withStyle(ChatFormatting.GOLD));
    }
}
