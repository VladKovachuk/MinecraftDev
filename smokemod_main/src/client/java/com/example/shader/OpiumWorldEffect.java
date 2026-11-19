package com.example.shader;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.Vec3d;

/** World-space terrain breathing and temporary client-only block apparitions. */
public final class OpiumWorldEffect {
    private static float strength;
    private static float time;
    private static Vec3d anchor;
    private static int cycle = -1;
    private static net.minecraft.entity.LivingEntity apparition;
    private static net.minecraft.client.world.ClientWorld apparitionWorld;
    private static Vec3d apparitionPosition;

    static {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var client = MinecraftClient.getInstance();
            if (strength < 0.2f || client.player == null || client.world == null || context.consumers() == null) return;
            if (apparitionWorld != client.world) {
                apparitionWorld = client.world;
                apparition = null;
                cycle = -1;
            }
            int currentCycle = (int)(time / 9);
            if (cycle != currentCycle || anchor == null) {
                cycle = currentCycle;
                anchor = client.player.getPos();
                // Create render-only entities, never insert them into the client or server world.
                net.minecraft.entity.EntityType<?>[] types = {
                        net.minecraft.entity.EntityType.ENDERMAN,
                        net.minecraft.entity.EntityType.CREEPER,
                        net.minecraft.entity.EntityType.SPIDER,
                        net.minecraft.entity.EntityType.SHEEP
                };
                apparition = (net.minecraft.entity.LivingEntity) types[Math.floorMod(cycle, types.length)].create(client.world);
                Vec3d direction = Vec3d.fromPolar(0, client.player.getYaw() + (cycle % 2 == 0 ? 32 : -32));
                Vec3d candidate = anchor.add(direction.multiply(6));
                var hit = client.world.raycast(new net.minecraft.world.RaycastContext(
                        candidate.add(0, 3, 0), candidate.add(0, -5, 0),
                        net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                        net.minecraft.world.RaycastContext.FluidHandling.NONE, client.player));
                if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) {
                    apparition = null;
                } else {
                    apparitionPosition = hit.getPos();
                    if (apparition != null) {
                        apparition.setPosition(apparitionPosition);
                        if (!client.world.isSpaceEmpty(apparition, apparition.getBoundingBox())) apparition = null;
                    }
                }
            }
            float phase = time % 9;
            if (apparition != null && phase > 0.5f && phase < 6.5f) {
                float envelope = Math.min(1, Math.min((phase - 0.5f) / 0.8f, (6.5f - phase) / 0.8f));
                float scale = envelope * (0.95f + 0.08f * (float)Math.sin(time * 1.5));
                Vec3d offset = apparitionPosition.subtract(context.camera().getPos());
                float yaw = (float)Math.toDegrees(Math.atan2(
                        -(client.player.getX() - apparitionPosition.x),
                        client.player.getZ() - apparitionPosition.z));
                apparition.setYaw(yaw);
                apparition.prevYaw = yaw;
                apparition.bodyYaw = apparition.prevBodyYaw = yaw;
                apparition.headYaw = apparition.prevHeadYaw = yaw;
                apparition.age = (int)(time * 20);
                var matrices = context.matrixStack();
                matrices.push();
                matrices.translate(offset.x, offset.y, offset.z);
                matrices.scale(scale, scale, scale);
                client.getEntityRenderDispatcher().getRenderer(apparition).render(apparition,
                        yaw, context.tickDelta(), matrices, context.consumers(),
                        net.minecraft.client.render.WorldRenderer.getLightmapCoordinates(client.world, apparition.getBlockPos()));
                matrices.pop();
            }
            if (phase > 4) return;
            float size = (float)Math.sin(phase / 4 * Math.PI) * strength * 0.6f;
            Vec3d camera = context.camera().getPos();
            var matrices = context.matrixStack();
            for (int i = 0; i < 3; i++) {
                double angle = cycle * 2.4 + i * 2.094;
                Vec3d position = anchor.add(Math.cos(angle)*4, 1.3 + Math.sin(time+i)*0.4, Math.sin(angle)*4);
                matrices.push();
                matrices.translate(position.x-camera.x, position.y-camera.y, position.z-camera.z);
                matrices.scale(size, size, size);
                matrices.translate(-0.5, -0.5, -0.5);
                client.getBlockRenderManager().renderBlockAsEntity(Blocks.AMETHYST_BLOCK.getDefaultState(),
                        matrices, context.consumers(), 15728880, OverlayTexture.DEFAULT_UV);
                matrices.pop();
            }
        });
    }

    public static void update(float value, float seconds) {
        strength = value;
        time += seconds;
        if (value <= 0) {
            time = 0;
            anchor = null;
            cycle = -1;
            apparition = null;
            apparitionWorld = null;
        }
        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        ShaderProgram[] programs = {GameRenderer.getRenderTypeSolidProgram(),
                GameRenderer.getRenderTypeCutoutProgram(), GameRenderer.getRenderTypeCutoutMippedProgram(),
                GameRenderer.getRenderTypeTranslucentProgram()};
        for (ShaderProgram program : programs) {
            if (program == null) continue;
            var amount = program.getUniform("Opium");
            var clock = program.getUniform("TripTime");
            var position = program.getUniform("CameraPosition");
            if (amount != null) amount.set(value);
            if (clock != null) clock.set(time);
            if (position != null) position.set((float)camera.x, (float)camera.y, (float)camera.z);
        }
    }
}
