package net.mcreator.blablabla;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Temporary stand-in for the player during the ritual. The player rides it (unseen), and it is drawn
 * with the player's skin so it can play GeckoLib animations. Lilith moves it.
 */
public final class VesselEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> OWNER =
        SynchedEntityData.defineId(VesselEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MERGING =
        SynchedEntityData.defineId(VesselEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation ASCEND = RawAnimation.begin().thenPlayAndHold("ascend");
    private static final RawAnimation MERGE = RawAnimation.begin().thenPlayAndHold("merge");

    /** Longer than any ritual, so an orphaned vessel cannot trap its rider. */
    private static final int MAX_AGE = 200;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public VesselEntity(EntityType<? extends VesselEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public int ownerId() {
        return entityData.get(OWNER);
    }

    void setOwnerId(int id) {
        entityData.set(OWNER, id);
    }

    void startMerging() {
        entityData.set(MERGING, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(MERGING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > MAX_AGE) discard();
    }

    /** Kept out of chunk saves. The type itself must stay serializable or it cannot be ridden. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<VesselEntity>("main", 5,
            test -> test.setAndContinue(test.animatable().entityData.get(MERGING) ? MERGE : ASCEND)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
