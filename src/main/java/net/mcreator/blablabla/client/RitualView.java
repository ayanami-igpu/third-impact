package net.mcreator.blablabla.client;

import net.mcreator.blablabla.ThirdImpactMod;
import net.mcreator.blablabla.VesselEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderAvatarEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hides players who are inside a vessel and shows the ritual in third person. */
@Mod.EventBusSubscriber(modid = ThirdImpactMod.MODID, value = Dist.CLIENT)
public final class RitualView {
    /** Camera to return to afterwards, or null while no ritual is being watched. */
    private static CameraType previous;

    private RitualView() {}

    /** Returning true cancels the normal player model. */
    @SubscribeEvent
    public static boolean hideBearer(RenderAvatarEvent.Pre event) {
        var level = Minecraft.getInstance().level;
        if (level == null) return false;
        var player = level.getEntity(event.getState().id);
        return player != null && player.getVehicle() instanceof VesselEntity;
    }

    @SubscribeEvent
    public static void camera(TickEvent.ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        boolean riding = game.player != null && game.player.getVehicle() instanceof VesselEntity;
        if (riding && previous == null) {
            previous = game.options.getCameraType();
            game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!riding && previous != null) {
            game.options.setCameraType(previous);
            previous = null;
        }
    }
}
