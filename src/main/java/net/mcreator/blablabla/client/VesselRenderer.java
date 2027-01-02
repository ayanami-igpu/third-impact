package net.mcreator.blablabla.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import net.mcreator.blablabla.ThirdImpactMod;
import net.mcreator.blablabla.VesselEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Draws the vessel with its owner's skin on the same rig as Lilith. */
public final class VesselRenderer extends GeoEntityRenderer<VesselEntity, VesselRenderer.State> {
    public static final class State extends LivingEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> data = new Reference2ObjectOpenHashMap<>();
        Identifier skin;

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return data;
        }
    }

    private static final class Model extends DefaultedEntityGeoModel<VesselEntity> {
        /** Used until the owner is known on this client. */
        private static final Identifier FALLBACK = ThirdImpactMod.id("textures/entities/white.png");

        Model() {
            super(ThirdImpactMod.id("vessel"));
            withAltModel(ThirdImpactMod.id("lilith"));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return state instanceof State vessel && vessel.skin != null ? vessel.skin : FALLBACK;
        }
    }

    public VesselRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
    }

    @Override
    public State createRenderState(VesselEntity entity, Void relatedObject) {
        return new State();
    }

    @Override
    public void extractRenderState(VesselEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.skin = entity.level().getEntity(entity.ownerId()) instanceof AbstractClientPlayer owner
            ? owner.getSkin().body().texturePath() : null;
        // A plain Entity has no body rotation, so the living defaults are filled in here.
        state.scale = 0.9375F;
        state.bodyRot = entity.getYRot();
    }
}
