package net.mcreator.blablabla.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.blablabla.LilithEntity;
import net.mcreator.blablabla.ThirdImpactMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

public final class LilithRenderer extends HumanoidMobRenderer<LilithEntity, LilithRenderer.State, LilithRenderer.Model> {
    public static final class State extends HumanoidRenderState {
        float awaken;
    }

    public static final class Model extends HumanoidModel<State> {
        Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(State state) {
            super.setupAnim(state);
            float k = state.awaken;
            if (k <= 0F) return;
            float t = state.ageInTicks;
            // Arms flung wide with a travelling wave, head thrown back, legs trailing.
            rightArm.xRot = mix(rightArm.xRot, 0.35F * sin(t * 0.23F), k);
            leftArm.xRot = mix(leftArm.xRot, 0.35F * sin(t * 0.23F + 2F), k);
            rightArm.zRot = mix(rightArm.zRot, 1.9F + 0.45F * sin(t * 0.17F), k);
            leftArm.zRot = mix(leftArm.zRot, -1.9F - 0.45F * sin(t * 0.17F + 1F), k);
            head.xRot = mix(head.xRot, -0.7F + 0.15F * sin(t * 0.11F), k);
            head.zRot = mix(head.zRot, 0.3F * sin(t * 0.19F), k);
            rightLeg.xRot = mix(rightLeg.xRot, 0.2F + 0.2F * sin(t * 0.13F), k);
            leftLeg.xRot = mix(leftLeg.xRot, 0.2F + 0.2F * sin(t * 0.13F + 1.6F), k);
        }

        private static float mix(float a, float b, float k) {
            return a + (b - a) * k;
        }

        private static float sin(float x) {
            return (float) Math.sin(x);
        }
    }

    private static final Identifier TEXTURE = ThirdImpactMod.id("textures/entities/lilithevangelion.png");

    public LilithRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LilithEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.awaken = entity.awaken(partialTick);
    }

    @Override
    protected void scale(State state, PoseStack pose) {
        // Model space points down, so negative Y lifts her.
        float k = state.awaken;
        pose.translate(0F, -k * (0.45F + 0.08F * (float) Math.sin(state.ageInTicks * 0.08F)), 0F);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }
}
