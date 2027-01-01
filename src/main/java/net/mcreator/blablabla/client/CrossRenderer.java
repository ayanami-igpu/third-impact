package net.mcreator.blablabla.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.blablabla.CrossEntity;
import net.mcreator.blablabla.ThirdImpactMod;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/**
 * Stateless animation: everything is a function of age, so it is frame-rate independent and smooth.
 * 0-10 shockwave, 0-100 light pillar, 4-34 spinning rise, 20-42 arms snap out, then hover and halos.
 */
public final class CrossRenderer extends EntityRenderer<CrossEntity, CrossRenderer.State> {
    public static final class State extends EntityRenderState {
        float yaw;
        int seed;
    }

    private static final Identifier WHITE = ThirdImpactMod.id("textures/entities/white.png");
    private static final int SEGMENTS = 32;
    private static final float[] COS = new float[SEGMENTS + 1];
    private static final float[] SIN = new float[SEGMENTS + 1];
    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            double a = i * Math.PI * 2 / SEGMENTS;
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
    }

    public CrossRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CrossEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yaw = entity.getYRot();
        state.seed = entity.getId();
    }

    // Tall effects must not be culled with the small hitbox.
    protected AABB getBoundingBoxForCulling(CrossEntity entity) {
        return entity.getBoundingBox().inflate(12, 0, 12).expandTowards(0, 46, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        float t = state.ageInTicks;
        boolean near = state.distanceToCameraSq < 64 * 64;

        float rise = easeOutBack(progress(t, 4, 30));
        float arms = easeOutElastic(progress(t, 20, 22));
        float settle = smooth(progress(t, 34, 40));
        float phase = (state.seed % 64) * 0.4F;
        float hover = settle * (0.35F + 0.3F * sin(t * 0.07F + phase));
        float spin = (1F - easeOutCubic(progress(t, 4, 44))) * 1080F + settle * 12F * sin(t * 0.035F + phase);
        float pulse = 0.5F + 0.5F * sin(t * 0.12F + phase);

        // Light pillar: flares, then thins to a faint beam.
        float flare = smooth(progress(t, 0, 8)) * (1F - 0.85F * smooth(progress(t, 30, 70)));
        if (flare > 0.01F) {
            float width = 0.15F + 1.4F * flare;
            int alpha = (int) (110 * flare);
            float turn = t * 6F;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, v) -> {
                beam(p, v, width, alpha);
                beam(p, v, width * 0.4F, Math.min(255, alpha * 2));
            });
            pose.popPose();
        }

        // Double ground shockwave.
        if (t < 30) {
            float a = progress(t, 0, 22);
            float b = progress(t, 7, 22);
            out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, v) -> {
                ring(p, v, 0.05F, 12F * easeOutCubic(a), 1.2F, (int) (200 * (1 - a)));
                ring(p, v, 0.08F, 7F * easeOutCubic(b), 0.5F, (int) (220 * (1 - b)));
            });
        }

        if (rise > 0.001F) {
            pose.pushPose();
            pose.translate(0F, hover, 0F);
            pose.mulPose(Axis.YP.rotationDegrees(-state.yaw + spin));
            pose.mulPose(Axis.ZP.rotationDegrees(settle * 3F * sin(t * 0.05F + phase)));
            float top = 6F * rise;
            float barLow = 4.5F * rise;
            float reach = 1.8F * arms;

            out.submitCustomGeometry(pose, RenderTypes.entitySolid(WHITE), (p, v) -> {
                box(p, v, -0.28F, 0F, -0.28F, 0.28F, top, 0.28F, 89, 252, 133, 255, true);
                if (reach > 0.29F) {
                    box(p, v, -reach, barLow, -0.27F, reach, barLow + 0.42F, 0.27F, 198, 254, 213, 255, true);
                }
            });

            if (near) {
                float g = 0.08F + 0.1F * pulse;
                int alpha = (int) (35 + 35 * pulse);
                out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, v) -> {
                    box(p, v, -0.28F - g, -g, -0.28F - g, 0.28F + g, top + g, 0.28F + g, 60, 255, 130, alpha, false);
                    if (reach > 0.29F) {
                        box(p, v, -reach - g, barLow - g, -0.27F - g, reach + g, barLow + 0.42F + g, 0.27F + g,
                            60, 255, 130, alpha, false);
                    }
                });
            }
            pose.popPose();
        }

        // Two counter-rotating halos.
        if (near && settle > 0.01F) {
            for (int i = 0; i < 2; i++) {
                int direction = i == 0 ? 1 : -1;
                float radius = (i == 0 ? 1.5F : 2.2F) * settle * (1F + 0.06F * sin(t * 0.15F + i * 2F));
                int alpha = (int) (170 * settle);
                pose.pushPose();
                pose.translate(0F, 6.2F + hover + i * 0.15F, 0F);
                pose.mulPose(Axis.YP.rotationDegrees(direction * t * (3F + i)));
                pose.mulPose(Axis.XP.rotationDegrees(direction * 22F));
                out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, v) -> ring(p, v, 0F, radius, 0.14F, alpha));
                pose.popPose();
            }
        }
        super.submit(state, pose, out, camera);
    }

    private static void beam(PoseStack.Pose p, VertexConsumer v, float w, int alpha) {
        // Two crossed planes, both sides, fading to clear at the top.
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? w : 0F;
            float z = i == 0 ? 0F : w;
            glow(p, v, -x, 0, -z, alpha);
            glow(p, v, x, 0, z, alpha);
            glow(p, v, x, 48, z, 0);
            glow(p, v, -x, 48, -z, 0);
            glow(p, v, -x, 48, -z, 0);
            glow(p, v, x, 48, z, 0);
            glow(p, v, x, 0, z, alpha);
            glow(p, v, -x, 0, -z, alpha);
        }
    }

    private static void ring(PoseStack.Pose p, VertexConsumer v, float y, float radius, float width, int alpha) {
        if (alpha <= 0 || radius <= 0.01F) return;
        float inner = Math.max(0F, radius - width);
        for (int i = 0; i < SEGMENTS; i++) {
            float c0 = COS[i], s0 = SIN[i], c1 = COS[i + 1], s1 = SIN[i + 1];
            glow(p, v, c0 * inner, y, s0 * inner, 0);
            glow(p, v, c1 * inner, y, s1 * inner, 0);
            glow(p, v, c1 * radius, y, s1 * radius, alpha);
            glow(p, v, c0 * radius, y, s0 * radius, alpha);
            glow(p, v, c0 * radius, y, s0 * radius, alpha);
            glow(p, v, c1 * radius, y, s1 * radius, alpha);
            glow(p, v, c1 * inner, y, s1 * inner, 0);
            glow(p, v, c0 * inner, y, s0 * inner, 0);
        }
    }

    private static void glow(PoseStack.Pose p, VertexConsumer v, float x, float y, float z, int alpha) {
        v.addVertex(p, x, y, z).setColor(90, 255, 150, alpha);
    }

    private static void box(PoseStack.Pose p, VertexConsumer v, float x0, float y0, float z0, float x1, float y1,
                            float z1, int r, int g, int b, int a, boolean solid) {
        float[][] faces = {
            {x0,y0,z0, x1,y0,z0, x1,y0,z1, x0,y0,z1, 0,-1,0},
            {x0,y1,z1, x1,y1,z1, x1,y1,z0, x0,y1,z0, 0,1,0},
            {x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y1,z0, 0,0,-1},
            {x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1, 0,0,1},
            {x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0, -1,0,0},
            {x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y1,z1, 1,0,0}
        };
        for (float[] f : faces) {
            for (int i = 0; i < 4; i++) {
                VertexConsumer vertex = v.addVertex(p, f[i * 3], f[i * 3 + 1], f[i * 3 + 2]).setColor(r, g, b, a);
                if (solid) {
                    vertex.setUv(i == 1 || i == 2 ? 1 : 0, i > 1 ? 1 : 0).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(0xF000F0).setNormal(p, f[12], f[13], f[14]);
                }
            }
        }
    }

    private static float sin(float x) {
        return (float) Math.sin(x);
    }

    private static float progress(float t, float start, float length) {
        return Math.clamp((t - start) / length, 0F, 1F);
    }

    private static float smooth(float x) {
        return x * x * (3F - 2F * x);
    }

    private static float easeOutCubic(float x) {
        float y = 1F - x;
        return 1F - y * y * y;
    }

    private static float easeOutBack(float x) {
        float y = x - 1F;
        return 1F + 2.70158F * y * y * y + 1.70158F * y * y;
    }

    private static float easeOutElastic(float x) {
        if (x <= 0F) return 0F;
        if (x >= 1F) return 1F;
        return (float) (Math.pow(2, -10 * x) * Math.sin((x * 10 - 0.75) * (2 * Math.PI / 3)) + 1);
    }
}
