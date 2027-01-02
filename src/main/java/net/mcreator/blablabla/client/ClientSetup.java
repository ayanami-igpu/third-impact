package net.mcreator.blablabla.client;

import net.mcreator.blablabla.ThirdImpactMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ThirdImpactMod.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ThirdImpactMod.CROSS.get(), CrossRenderer::new);
        event.registerEntityRenderer(ThirdImpactMod.LILITH.get(), LilithRenderer::new);
        event.registerEntityRenderer(ThirdImpactMod.VESSEL.get(), VesselRenderer::new);
    }
}
