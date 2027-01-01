package net.mcreator.blablabla;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class DnaItem extends Item {
    public DnaItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            boolean on = !ImpactState.get(server).active();
            if (on) ImpactState.set(server, true);
            else ImpactState.endNow(server);
            ImpactState.announce(server, "Third impact = " + (on ? "True" : "False"),
                on ? ChatFormatting.GREEN : ChatFormatting.RED);
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
        }
        return InteractionResult.SUCCESS;
    }
}
