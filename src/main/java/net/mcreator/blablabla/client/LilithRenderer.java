package net.mcreator.blablabla.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.constant.dataticket.DataTicket;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import net.mcreator.blablabla.LilithEntity;
import net.mcreator.blablabla.ThirdImpactMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public final class LilithRenderer extends GeoEntityRenderer<LilithEntity, LilithRenderer.State> {
    public static final class State extends LivingEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> data = new Reference2ObjectOpenHashMap<>();

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return data;
        }
    }

    private static final class Model extends DefaultedEntityGeoModel<LilithEntity> {
        private static final Identifier TEXTURE = ThirdImpactMod.id("textures/entities/lilithevangelion.png");

        Model() {
            super(ThirdImpactMod.id("lilith"));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return TEXTURE;
        }
    }

    public LilithRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 0.5F;
    }

    @Override
    public State createRenderState(LilithEntity entity, Void relatedObject) {
        return new State();
    }
}
