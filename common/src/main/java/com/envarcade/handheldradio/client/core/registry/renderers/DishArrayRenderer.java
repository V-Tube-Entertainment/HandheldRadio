package com.envarcade.handheldradio.client.core.registry.renderers;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlock;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.ClientSimpleRadioApi;
import com.envarcade.handheldradio.radio.RadioArrayTransmitter;
import com.envarcade.handheldradio.routers.Router;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.joml.Math;
import org.joml.Vector3f;

/**
 * Draws a complete dish array as one parabolic dish, with its feed held at the focal point.
 *
 * <p>Typed to any block entity, rather than just the array, so that {@link #getRenderBoundingBox} matches the method
 * NeoForge adds to renderers. Common code cannot name that one to override it.
 */
public class DishArrayRenderer implements BlockEntityRenderer<BlockEntity> {
    private static final ResourceLocation TEXTURE = CommonSimpleRadio.id("textures/entity/dish_array.png");

    private static final int SEGMENTS = 32;
    private static final int STRUTS = 4;
    private static final float BASE = 0.34f;
    private static final float THICKNESS = 0.05f;

    public DishArrayRenderer(BlockEntityRendererProvider.Context context) {}

    /** Quads in the space of a dish that points up. */
    private record Mesh(VertexConsumer consumer, PoseStack.Pose pose, int light, int overlay) {
        private void vertex(Vector3f at, Vector3f normal, float u, float v) {
            consumer.addVertex(pose, at.x, at.y, at.z).setColor(1f, 1f, 1f, 1f).setUv(u / 64f, v / 64f)
                    .setOverlay(overlay).setLight(light).setNormal(pose, normal.x, normal.y, normal.z);
        }

        /** Corners go anticlockwise as seen from the front, with v running from the first to the second. Texture coordinates are in pixels. */
        private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1, float v1) {
            Vector3f normal = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b)).normalize();
            vertex(a, normal, u0, v0);
            vertex(b, normal, u0, v1);
            vertex(c, normal, u1, v1);
            vertex(d, normal, u1, v0);
        }

        /** A square beam between two points. */
        private void beam(Vector3f from, Vector3f to, float width, float u, float v) {
            Vector3f along = new Vector3f(to).sub(from).normalize();
            Vector3f side = (Math.abs(along.y) > 0.99f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).cross(along).normalize(width / 2);
            Vector3f up = new Vector3f(along).cross(side).normalize(width / 2);
            Vector3f[] corners = {
                    new Vector3f(side).add(up), new Vector3f(up).sub(side), new Vector3f(side).add(up).negate(), new Vector3f(side).sub(up)
            };
            for (int i = 0; i < 4; i++) {
                Vector3f one = corners[i], two = corners[(i + 1) % 4];
                quad(new Vector3f(from).add(one), new Vector3f(from).add(two), new Vector3f(to).add(two), new Vector3f(to).add(one), u, v, u + 16, v + 4);
            }
            quad(new Vector3f(to).add(corners[0]), new Vector3f(to).add(corners[1]), new Vector3f(to).add(corners[2]), new Vector3f(to).add(corners[3]), u, v, u + 4, v + 4);
            quad(new Vector3f(from).add(corners[3]), new Vector3f(from).add(corners[2]), new Vector3f(from).add(corners[1]), new Vector3f(from).add(corners[0]), u, v, u + 4, v + 4);
        }
    }

    private static Vector3f onDish(float radius, float curve, int segment, float raise) {
        float angle = (float) (segment * 2 * Math.PI / SEGMENTS);
        return new Vector3f(radius * Math.cos(angle), BASE + curve * radius * radius + raise, radius * Math.sin(angle));
    }

    @Override
    public void render(BlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        if (!(blockEntity instanceof DishArrayBlockEntity array) || array.size == 0) return;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        Router router = array.id == null ? null : ClientSimpleRadioApi.getInstance().getRouter(array.id, "RadioArrayTransmitter");
        if (router instanceof RadioArrayTransmitter transmitter && transmitter.tilt != null) poseStack.mulPose(transmitter.tilt);
        poseStack.mulPose(array.getBlockState().getValue(DishArrayBlock.FACING).getRotation());
        poseStack.translate(0f, -0.5f, 0f);
        Mesh mesh = new Mesh(buffer.getBuffer(RenderType.entityCutout(TEXTURE)), poseStack.last(), light, overlay);

        float radius = array.size / 2f - 0.02f;
        float curve = 0.22f * array.size / (radius * radius);

        // Each ring is half a block wide. The texture holds a panel of two rings by four segments.
        int rings = array.size;
        for (int ring = 0; ring < rings; ring++) {
            float inner = radius * ring / rings, outer = radius * (ring + 1) / rings;
            float v = (ring % 2) * 16;
            for (int i = 0; i < SEGMENTS; i++) {
                float u = (i % 4) * 8;
                mesh.quad(onDish(inner, curve, i + 1, THICKNESS), onDish(outer, curve, i + 1, THICKNESS), onDish(outer, curve, i, THICKNESS), onDish(inner, curve, i, THICKNESS), u + 8, v, u, v + 16);
                mesh.quad(onDish(outer, curve, i + 1, 0), onDish(inner, curve, i + 1, 0), onDish(inner, curve, i, 0), onDish(outer, curve, i, 0), 40 + u, v + 16, 32 + u, v);
            }
        }
        for (int i = 0; i < SEGMENTS; i++) {
            mesh.quad(onDish(radius, curve, i, THICKNESS), onDish(radius, curve, i + 1, THICKNESS), onDish(radius, curve, i + 1, 0), onDish(radius, curve, i, 0), 0, 32, 4, 34);
        }

        // A parabola gathers everything at this height, so that is where the feed goes.
        float focus = BASE + 1 / (4 * curve);
        float scale = 0.7f + array.size * 0.1f;
        for (int i = 0; i < STRUTS; i++) {
            int segment = SEGMENTS / STRUTS * i + SEGMENTS / STRUTS / 2;
            mesh.beam(onDish(radius * 0.7f, curve, segment, 0), new Vector3f(0, focus + 0.1f * scale, 0), 0.06f * scale, 0, 36);
        }
        mesh.beam(new Vector3f(0, focus - 0.12f * scale, 0), new Vector3f(0, focus + 0.16f * scale, 0), 0.24f * scale, 0, 40);

        // The tube running through it glows while there is a catalyst to power it.
        Mesh tube = array.catalyst == null ? mesh : new Mesh(mesh.consumer, mesh.pose, LightTexture.FULL_BRIGHT, overlay);
        tube.beam(new Vector3f(0, focus - 0.26f * scale, 0), new Vector3f(0, focus + 0.3f * scale, 0), 0.16f * scale, 0, 44);

        poseStack.popPose();
    }

    /** Implements the extension NeoForge has for culling. It would otherwise go by the middle block alone. */
    public AABB getRenderBoundingBox(BlockEntity blockEntity) {
        double reach = blockEntity instanceof DishArrayBlockEntity array ? array.size / 2d + 1 : 1;
        return AABB.ofSize(blockEntity.getBlockPos().getCenter(), reach * 2, reach * 2, reach * 2);
    }

    @Override
    public boolean shouldRenderOffScreen(BlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
