package com.example.shader;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

/** Ephemeral, local sensory events, anchored to the world for each episode. */
public final class TripHallucinations {
    private static float strength;
    private static int ticks;
    private static Vec3d anchor;
    private static boolean vanished;
    private static net.minecraft.client.world.ClientWorld world;
    private static final java.util.Map<Integer, net.minecraft.entity.LivingEntity> doubles = new java.util.HashMap<>();

    public static net.minecraft.entity.LivingEntity replacement(net.minecraft.entity.LivingEntity entity) {
        var client = MinecraftClient.getInstance();
        if (strength < 0.4f || client.player == null || !(entity instanceof net.minecraft.entity.mob.MobEntity)
                || world == null || world.getEntityById(entity.getId()) != entity || ticks % 400 > 60
                || entity.squaredDistanceTo(client.player) > 225 || entity.squaredDistanceTo(client.player) < 9) return null;
        var copy = doubles.computeIfAbsent(entity.getId(), id ->
                (net.minecraft.entity.LivingEntity)(entity instanceof net.minecraft.entity.passive.SheepEntity
                        ? net.minecraft.entity.EntityType.CREEPER : net.minecraft.entity.EntityType.ENDERMAN).create(world));
        if (copy == null) return null;
        copy.setPosition(entity.getPos());
        copy.headYaw = entity.headYaw;
        copy.prevHeadYaw = entity.prevHeadYaw;
        copy.bodyYaw = entity.bodyYaw;
        copy.prevBodyYaw = entity.prevBodyYaw;
        copy.age = entity.age;
        return copy;
    }

    static {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world != world) { world = client.world; ticks = 0; anchor = null; doubles.clear(); }
            if (strength < 0.2f || client.player == null || client.world == null) {
                ticks = 0;
                anchor = null;
                doubles.clear();
                return;
            }
            if (client.isPaused()) return;
            ticks++;
            if (ticks % 400 == 61) doubles.clear();
            int phase = ticks % 180;
            if (phase == 1 || anchor == null) {
                Vec3d direction = Vec3d.fromPolar(0, client.player.getYaw() + ((ticks / 180) % 2 == 0 ? 45 : -65));
                Vec3d target = client.player.getPos().add(direction.multiply(5));
                var hit = client.world.raycast(new RaycastContext(target.add(0, 4, 0), target.add(0, -6, 0),
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, client.player));
                anchor = hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? null : hit.getPos();
                vanished = false;
            }
            if (anchor != null) {
                if (client.player.squaredDistanceTo(anchor) < 4) vanished = true;
                Vec3d gaze = anchor.add(0, 1.5, 0).subtract(client.player.getEyePos()).normalize();
                if ((ticks / 180) % 4 == 3 && gaze.dotProduct(client.player.getRotationVec(1)) > 0.98) vanished = true;
            }
            if (ticks % 260 == 1) {
                Vec3d behind = client.player.getPos().subtract(client.player.getRotationVec(1).multiply(3));
                var sound = switch ((ticks / 260) % 3) {
                    case 0 -> SoundEvents.BLOCK_GRASS_STEP;
                    case 1 -> SoundEvents.ENTITY_ENDERMAN_AMBIENT;
                    default -> SoundEvents.AMBIENT_CAVE.value();
                };
                client.world.playSound(client.player, behind.x, behind.y, behind.z, sound,
                        SoundCategory.AMBIENT, 0.3f * strength, 0.75f + client.world.random.nextFloat()*0.4f);
            }
            if (anchor != null && ticks % 3 == 0) {
                float hue = ticks * 0.03f;
                Vector3f color = new Vector3f(0.5f+0.5f*(float)Math.sin(hue),
                        0.5f+0.5f*(float)Math.sin(hue+2), 0.5f+0.5f*(float)Math.sin(hue+4));
                var dust = new DustParticleEffect(color, 0.7f);
                client.world.addParticle(dust, anchor.x + Math.sin(hue)*2, anchor.y + 0.1, anchor.z + Math.cos(hue)*2, 0, 0.04, 0);
                int count = 0;
                for (var entity : client.world.getEntities()) {
                    if (entity == client.player || entity.squaredDistanceTo(client.player) > 256) continue;
                    if (entity.getPos().squaredDistanceTo(new Vec3d(entity.prevX, entity.prevY, entity.prevZ)) < 0.0001) continue;
                    client.world.addParticle(dust, entity.getX(), entity.getY()+0.5, entity.getZ(), 0, 0.01, 0);
                    if (++count >= 12) break;
                }
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var client = MinecraftClient.getInstance();
            if (strength < 0.2f || anchor == null || vanished || client.world == null
                    || world != client.world || context.consumers() == null) return;
            float phase = (ticks % 180 + context.tickDelta()) / 20f;
            if (phase > 6) return;
            float size = Math.min(1, Math.min(phase, 6-phase)) * strength;
            int kind = (ticks / 180) % 4;
            Vec3d camera = context.camera().getPos();
            var matrices = context.matrixStack();
            if (kind == 3 && client.world.getLightLevel(BlockPos.ofFloored(anchor)) > 7) return;
            int count = kind == 0 ? 1 : kind == 1 ? 6 : kind == 2 ? 10 : 2;
            for (int i=0; i<count; i++) {
                Vec3d offset;
                if (kind == 1) offset = new Vec3d(Math.cos(i)*1.5, 0, Math.sin(i)*1.5);
                else if (kind == 2) offset = new Vec3d(Math.cos(i*Math.PI/5), 1.5+Math.sin(i*Math.PI/5)*1.5, 0);
                else if (kind == 3) offset = new Vec3d(i*0.3, 1.6, 0);
                else offset = new Vec3d(0, 0.2, 0);
                Vec3d pos = anchor.add(offset).subtract(camera);
                matrices.push();
                matrices.translate(pos.x, pos.y, pos.z);
                float scale = size * (kind == 3 ? 0.1f : kind == 2 ? 0.35f : 0.7f);
                matrices.scale(scale, scale, scale);
                if (kind == 0) {
                    var loot = switch ((ticks / 180) % 3) {
                        case 0 -> Items.DIAMOND;
                        case 1 -> Items.EMERALD;
                        default -> Items.GOLDEN_APPLE;
                    };
                    client.getItemRenderer().renderItem(new ItemStack(loot), ModelTransformationMode.GROUND,
                            15728880, OverlayTexture.DEFAULT_UV, matrices, context.consumers(), client.world, 0);
                } else {
                    var block = kind == 1 ? (i%2==0 ? Blocks.RED_MUSHROOM : Blocks.POPPY)
                            : kind == 2 ? Blocks.CRYING_OBSIDIAN : Blocks.SEA_LANTERN;
                    client.getBlockRenderManager().renderBlockAsEntity(block.getDefaultState(), matrices,
                            context.consumers(), 15728880, OverlayTexture.DEFAULT_UV);
                }
                matrices.pop();
            }
            if (kind == 2) {
                Vec3d pos = anchor.add(-0.5, 0.5, 0).subtract(camera);
                matrices.push();
                matrices.translate(pos.x, pos.y, pos.z);
                matrices.scale(size, size * 2, size);
                client.getBlockRenderManager().renderBlockAsEntity(Blocks.NETHER_PORTAL.getDefaultState(),
                        matrices, context.consumers(), 15728880, OverlayTexture.DEFAULT_UV);
                matrices.pop();
            }
        });
    }

    public static void update(float value) {
        strength = value;
        if (value <= 0) {
            ticks = 0;
            anchor = null;
            vanished = true;
            doubles.clear();
        }
    }
    public static ItemStack handAppearance(ItemStack original) {
        if (strength < 0.5f || original.isEmpty() || ticks % 460 < 400) return original;
        return new ItemStack((ticks / 460) % 2 == 0 ? Items.AMETHYST_SHARD : Items.RED_MUSHROOM);
    }
}
