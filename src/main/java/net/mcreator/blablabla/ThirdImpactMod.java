package net.mcreator.blablabla;

import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ThirdImpactMod.MODID)
public final class ThirdImpactMod {
    public static final String MODID = "blablabla";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);

    public static final RegistryObject<SoundEvent> IMPACT_SOUND = sound("stoppls");
    public static final RegistryObject<SoundEvent> SONG = sound("plsstop");

    public static final RegistryObject<EntityType<CrossEntity>> CROSS = ENTITIES.register("cross",
        () -> EntityType.Builder.<CrossEntity>of(CrossEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.8F).fireImmune().clientTrackingRange(10)
            .updateInterval(Integer.MAX_VALUE) // it never moves: no movement packets
            .build(ENTITIES.key("cross")));

    public static final RegistryObject<EntityType<LilithEntity>> LILITH = ENTITIES.register("lilith",
        () -> EntityType.Builder.<LilithEntity>of(LilithEntity::new, MobCategory.MONSTER)
            .sized(0.6F, 1.8F).fireImmune().clientTrackingRange(10)
            .build(ENTITIES.key("lilith")));

    public static final RegistryObject<EntityType<VesselEntity>> VESSEL = ENTITIES.register("vessel",
        () -> EntityType.Builder.<VesselEntity>of(VesselEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.8F).passengerAttachments(0.0F).fireImmune().noSave().noSummon()
            .clientTrackingRange(10).updateInterval(1)
            .build(ENTITIES.key("vessel")));

    public static final RegistryObject<Item> DNA = ITEMS.register("dna",
        () -> new DnaItem(glowing("dna")));
    public static final RegistryObject<Item> DNA_2 = ITEMS.register("dna_2",
        () -> new AdamItem(glowing("dna_2")));
    public static final RegistryObject<Item> CROSS_EGG = ITEMS.register("cross_spawn_egg",
        () -> new SpawnEggItem(new Item.Properties().setId(ITEMS.key("cross_spawn_egg")).spawnEgg(CROSS.get())));
    public static final RegistryObject<Item> LILITH_EGG = ITEMS.register("lilith_spawn_egg",
        () -> new SpawnEggItem(new Item.Properties().setId(ITEMS.key("lilith_spawn_egg")).spawnEgg(LILITH.get())));

    public ThirdImpactMod(FMLJavaModLoadingContext context) {
        var bus = context.getModBusGroup();
        SOUNDS.register(bus);
        ENTITIES.register(bus);
        ITEMS.register(bus);

        EntityAttributeCreationEvent.BUS.addListener(ThirdImpactMod::attributes);
        BuildCreativeModeTabContentsEvent.BUS.addListener(ThirdImpactMod::tabs);
        LivingEvent.LivingTickEvent.BUS.addListener(ThirdImpactMod::onLivingTick);
        SleepFinishedTimeEvent.BUS.addListener(ThirdImpactMod::onSleepFinished);
        TickEvent.LevelTickEvent.Post.BUS.addListener(ThirdImpactMod::onLevelTick);
        EntityMountEvent.BUS.addListener(ThirdImpactMod::onMount);
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(ThirdImpactMod::onLogin);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private static Item.Properties glowing(String name) {
        return new Item.Properties().setId(ITEMS.key(name)).stacksTo(1).fireResistant()
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(LILITH.get(), LilithEntity.createAttributes().build());
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(CROSS_EGG);
            event.accept(LILITH_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(DNA);
            event.accept(DNA_2);
        }
    }

    /** Waking up ends the impact in every dimension. The aftermath counts from that morning. */
    private static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel slept)) return;
        boolean ended = false;
        for (ServerLevel level : slept.getServer().getAllLevels()) {
            if (ImpactState.get(level).active()) {
                ImpactState.end(level, event.getNewTime());
                ended = true;
            }
        }
        if (ended) {
            ImpactState.announce(slept, "The world is normal again... but the scars will last 7 days.",
                ChatFormatting.GOLD);
        }
    }

    /** The bearer cannot sneak out of the vessel while it exists. Returning true cancels the event. */
    private static boolean onMount(EntityMountEvent event) {
        return event.isDismounting() && !event.getLevel().isClientSide()
            && event.getEntityBeingMounted() instanceof VesselEntity vessel && vessel.isAlive()
            && event.getEntityMounting().isAlive();
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Ritual.restore(player);
    }

    private static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level() instanceof ServerLevel level && level.getGameTime() % 10 == 0) {
            ImpactState.tickAftermath(level);
        }
    }

    /** Most crosses allowed nearby before hostile mobs vanish without leaving one. */
    private static final int MAX_NEARBY_CROSSES = 8;

    /** Cheapest test first. Each target is checked once a second, offset by id, so they fall in a wave. */
    private static void onLivingTick(LivingEvent.LivingTickEvent event) {
        var target = event.getEntity();
        boolean villager = target instanceof Villager;
        // Bosses are spared so the game can still be progressed. Lilith is not an Enemy.
        boolean hostile = target instanceof Enemy
            && !(target instanceof EnderDragon) && !(target instanceof WitherBoss);
        if (!(villager || hostile)
                || !(target.level() instanceof ServerLevel level)
                || (target.tickCount + target.getId()) % 20 != 0
                || !target.isAlive()
                || !ImpactState.get(level).active()
                || ImpactState.get(level).waveRunning(level)) {
            return;
        }
        crucify(target, level);
    }

    static boolean isTarget(LivingEntity target) {
        return target.isAlive() && (target instanceof Villager || target instanceof Enemy
            && !(target instanceof EnderDragon) && !(target instanceof WitherBoss));
    }

    static void crucify(LivingEntity target, ServerLevel level) {
        boolean villager = target instanceof Villager;
        // Hostile mobs keep respawning, so limit their crosses to avoid endless build-up and lag.
        if (villager || level.getEntitiesOfClass(CrossEntity.class, target.getBoundingBox().inflate(24))
                .size() < MAX_NEARBY_CROSSES) {
            CrossEntity cross = new CrossEntity(CROSS.get(), level);
            cross.snapTo(target.getX(), target.getY(), target.getZ(), level.getRandom().nextFloat() * 360F, 0F);
            cross.markFromImpact(level.getGameTime());
            level.addFreshEntity(cross);
        }
        target.discard();
    }
}
