package net.mcreator.blablabla;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class LilithEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> AWAKE =
        SynchedEntityData.defineId(LilithEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> RECEIVING =
        SynchedEntityData.defineId(LilithEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RECEIVE = RawAnimation.begin().thenPlayAndHold("receive");
    private static final RawAnimation IMPACT = RawAnimation.begin().thenLoop("impact");

    /** How far away she notices someone carrying Adam and turns to them. */
    private static final double NOTICE_RANGE = 16;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    /** The approach in progress, or null. Not saved: a reload simply cancels it. */
    private Ritual ritual;

    private static final int SEQUENCE_TICKS = 200;
    private static final double WAVE_RADIUS = 64;

    /** Ticks since the ritual began, or -1. */
    private int sequence = -1;

    public LilithEntity(EntityType<? extends LilithEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.MAX_HEALTH, 300)
            .add(Attributes.SCALE, 6.0) // as big as a Giant
            .add(Attributes.STEP_HEIGHT, 2.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.ATTACK_DAMAGE, 3)
            .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AWAKE, false);
        builder.define(RECEIVING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (ritual != null) runRitual(server);
        else if (sequence < 0 && !entityData.get(AWAKE)) faceBearer(server);
        if (sequence >= 0) runSequence(server);
        if ((tickCount + getId()) % 20 == 0) {
            entityData.set(AWAKE, ImpactState.get(server).active());
        }
    }

    /** Stops and turns toward the nearest Adam carrier, so the two can stand face to face. */
    private void faceBearer(ServerLevel level) {
        ServerPlayer nearest = null;
        double best = NOTICE_RANGE * NOTICE_RANGE;
        for (ServerPlayer player : level.players()) {
            double distance = player.distanceToSqr(this);
            if (distance < best && !player.isSpectator() && AdamCarrier.carries(player)) {
                nearest = player;
                best = distance;
            }
        }
        if (nearest != null) face(nearest.getX(), nearest.getZ());
    }

    private void face(double x, double z) {
        getNavigation().stop();
        float yaw = (float) Math.toDegrees(Math.atan2(getX() - x, z - getZ()));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void runRitual(ServerLevel level) {
        getNavigation().stop();
        setYRot(yBodyRot);
        setYHeadRot(yBodyRot);
        Ritual.Result result = ritual.tick(level);
        if (result == Ritual.Result.RUNNING) return;
        ritual = null;
        entityData.set(RECEIVING, false);
        if (result == Ritual.Result.MERGED && ImpactState.set(level, true)) {
            sequence = 0;
            ImpactState.get(level).holdForWave(level, SEQUENCE_TICKS);
            entityData.set(AWAKE, true);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        boolean adam = player.getItemInHand(hand).is(ThirdImpactMod.DNA_2.get());
        if (level() instanceof ServerLevel server && player instanceof ServerPlayer user) {
            if (adam && !AdamCarrier.carries(user)) AdamCarrier.absorb(user, hand);
            if (hand == InteractionHand.MAIN_HAND) tryRitual(server, user);
        }
        return adam || AdamCarrier.carries(player) ? InteractionResult.SUCCESS : super.mobInteract(player, hand);
    }

    private void tryRitual(ServerLevel level, ServerPlayer player) {
        String refusal = null;
        if (!AdamCarrier.carries(player)) {
            refusal = "Lilith is waiting for Adam.";
        } else if (ImpactState.get(level).active()) {
            refusal = "Third Impact has already begun.";
        } else if (ritual != null || sequence >= 0) {
            return;
        } else if (!Ritual.faceToFace(this, player)) {
            refusal = "Look at Lilith, face to face.";
        }
        if (refusal != null) {
            player.sendSystemMessage(Component.literal(refusal).withStyle(ChatFormatting.DARK_RED), true);
            return;
        }
        face(player.getX(), player.getZ());
        ritual = Ritual.begin(level, this, player);
        entityData.set(RECEIVING, true);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (ritual != null) {
            ritual.cancel();
            ritual = null;
        }
        super.remove(reason);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<LilithEntity>("main", 10, test -> {
            LilithEntity lilith = test.animatable();
            if (lilith.entityData.get(AWAKE)) return test.setAndContinue(IMPACT);
            if (lilith.entityData.get(RECEIVING)) return test.setAndContinue(RECEIVE);
            return test.setAndContinue(test.isMoving() ? WALK : IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    /** 10 seconds: contact, ascension, then a wave from Lilith that crucifies everything it passes. */
    private void runSequence(ServerLevel level) {
        if (!ImpactState.get(level).active()) { // slept or switched off
            sequence = -1;
            return;
        }
        getNavigation().stop();
        int t = sequence++;
        if (t == 0) {
            title(level, "THIRD IMPACT", "Adam has returned to Lilith");
        } else if (t == 40) {
            title(level, "", "The souls are gathering...");
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(this) < WAVE_RADIUS * WAVE_RADIUS) {
                    player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
                }
            }
        }
        if (t < 40) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 7, getZ(), 12, 2, 5, 2, 0.15);
        } else if (t % 5 == 0) {
            double radius = (t - 40 + 5) * WAVE_RADIUS / (SEQUENCE_TICKS - 40);
            for (int i = 0; i < 48; i++) {
                double angle = i * Math.PI / 24;
                level.sendParticles(ParticleTypes.END_ROD, true, true,
                    getX() + Math.cos(angle) * radius, getY() + 1, getZ() + Math.sin(angle) * radius,
                    2, 0.2, 1.0, 0.2, 0.02);
            }
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(radius),
                    e -> ThirdImpactMod.isTarget(e) && e.distanceToSqr(this) <= radius * radius)) {
                ThirdImpactMod.crucify(target, level);
            }
            if (t % 20 == 0) {
                double angle = random.nextDouble() * Math.PI * 2;
                LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
                bolt.setVisualOnly(true);
                bolt.snapTo(getX() + Math.cos(angle) * radius, getY(), getZ() + Math.sin(angle) * radius);
                level.addFreshEntity(bolt);
            }
        }
        if (sequence >= SEQUENCE_TICKS) {
            sequence = -1;
            title(level, "", "The world is one. Sleep to wake from it.");
        }
    }

    private static void title(ServerLevel level, String main, String sub) {
        for (ServerPlayer player : level.players()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal(sub).withStyle(ChatFormatting.GOLD)));
            player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal(main).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)));
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (ritual != null || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.FALL) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypes.EXPLOSION)
                || source.is(DamageTypes.PLAYER_EXPLOSION) || source.is(DamageTypes.TRIDENT)
                || source.is(DamageTypes.FALLING_ANVIL) || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL)
                || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.getDirectEntity() instanceof AreaEffectCloud) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return false;
    }
}
