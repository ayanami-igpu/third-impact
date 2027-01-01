package net.mcreator.blablabla;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A bare Entity instead of a mob: no AI, physics, attributes or collision checks. /kill removes it. */
public final class CrossEntity extends Entity {
    /** Game time of creation by the impact; -1 for spawn eggs and commands, which never expire. */
    private long born = -1;

    public CrossEntity(EntityType<? extends CrossEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        born = input.getLongOr("born", -1L);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putLong("born", born);
    }

    public void markFromImpact(long gameTime) {
        born = gameTime;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public void tick() {
        // The animation is computed from the age on the client. The server only checks for expiry.
        if (level() instanceof ServerLevel server && (tickCount + getId()) % 100 == 0
                && ImpactState.get(server).clears(born)) {
            discard();
        }
    }
}
