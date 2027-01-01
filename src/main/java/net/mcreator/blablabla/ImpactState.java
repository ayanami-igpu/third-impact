package net.mcreator.blablabla;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Per-dimension on/off switch. Server only, so no custom networking is needed. */
public final class ImpactState extends SavedData {
    private static final Codec<ImpactState> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.BOOL.fieldOf("thirdimpact").forGetter(ImpactState::active),
        Codec.LONG.optionalFieldOf("aftermath_end", -1L).forGetter(s -> s.aftermathEnd),
        Codec.LONG.optionalFieldOf("cleared_at", -1L).forGetter(s -> s.clearedAt)
    ).apply(i, ImpactState::new));

    private static final SavedDataType<ImpactState> TYPE = new SavedDataType<ImpactState>(
        ThirdImpactMod.id("impact"), () -> new ImpactState(false, -1L, -1L), CODEC, null);

    public static final long AFTERMATH_TICKS = 7 * 24000L;

    private boolean active;
    /** Overworld clock time when the aftermath ends, or -1 if there is none. */
    private long aftermathEnd;
    /** Game time of the last clean-up. Crosses made before it remove themselves. */
    private long clearedAt;
    /** Not saved: while Lilith's wave runs, only the wave converts mobs. */
    private long waveEnd;

    private ImpactState(boolean active, long aftermathEnd, long clearedAt) {
        this.active = active;
        this.aftermathEnd = aftermathEnd;
        this.clearedAt = clearedAt;
    }

    /** Total overworld day time, which includes the nights skipped by sleeping. */
    private static long clock(ServerLevel level) {
        var overworld = level.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
        return level.getServer().clockManager().getInstance(overworld).totalTicks();
    }

    public void holdForWave(ServerLevel level, int ticks) {
        waveEnd = level.getGameTime() + ticks;
    }

    public boolean waveRunning(ServerLevel level) {
        return level.getGameTime() < waveEnd;
    }

    public boolean clears(long born) {
        return !active && born >= 0 && born <= clearedAt;
    }

    /** Ends the impact and starts the 7 day aftermath from the given clock time. */
    public static void end(ServerLevel level, long from) {
        if (set(level, false)) {
            get(level).aftermathEnd = from + AFTERMATH_TICKS;
        }
    }

    /** Runs the aftermath: falling ash, then the clean-up. Call once every 10 ticks. */
    public static void tickAftermath(ServerLevel level) {
        ImpactState state = get(level);
        if (state.active || state.aftermathEnd < 0) return;
        if (clock(level) >= state.aftermathEnd) {
            state.aftermathEnd = -1;
            state.clearedAt = level.getGameTime();
            state.setDirty();
            announce(level, "The traces of Third Impact have faded.", ChatFormatting.GRAY);
            return;
        }
        for (ServerPlayer player : level.players()) {
            level.sendParticles(ParticleTypes.CRIMSON_SPORE,
                player.getX(), player.getY() + 3, player.getZ(), 12, 8, 4, 8, 0);
        }
    }

    public static ImpactState get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean active() {
        return active;
    }

    /** Returns false if nothing changed, which stops the music from stacking. */
    public static boolean set(ServerLevel level, boolean value) {
        ImpactState state = get(level);
        if (state.active == value) return false;
        state.active = value;
        if (value) state.aftermathEnd = -1;
        state.setDirty();
        for (ServerPlayer player : level.players()) {
            if (value) {
                player.connection.send(new ClientboundSoundEntityPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ThirdImpactMod.IMPACT_SOUND.get()),
                    SoundSource.MUSIC, player, 1F, 1F, level.getRandom().nextLong()));
            } else {
                player.connection.send(new ClientboundStopSoundPacket(
                    ThirdImpactMod.id("stoppls"), SoundSource.MUSIC));
            }
        }
        return true;
    }

    public static void endNow(ServerLevel level) {
        end(level, clock(level));
    }

    public static void announce(ServerLevel level, String text, ChatFormatting color) {
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(text).withStyle(color), false);
    }
}
