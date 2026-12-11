package com.example.item;

import com.example.ExampleMod;
import com.example.nicotine.DrugCraving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.List;

/** Five completed puffs consume the filling, never the reusable pipe. */
public class SmokingPipeItem extends CigaretteItem {
    private static final int PASSIVE_SMOKE_INTERVAL = 60;
    private final boolean filled;

    public SmokingPipeItem(Settings settings, boolean filled) {
        super(settings);
        this.filled = filled;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.isSneaking() && user.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) {
            user.equipStack(EquipmentSlot.HEAD, stack.copy());
            stack.setCount(0);
            return TypedActionResult.success(stack, world.isClient);
        }
        return filled ? super.use(world, user, hand) : TypedActionResult.pass(stack);
    }

    @Override
    public net.minecraft.util.UseAction getUseAction(ItemStack stack) {
        // Keep the configured hand pose while the normal use timer runs.
        return net.minecraft.util.UseAction.NONE;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!filled || world.isClient || !(user instanceof ServerPlayerEntity player)) return stack;
        world.playSound(null, player.getBlockPos(), ExampleMod.SOUND_EXHALATION,
                SoundCategory.PLAYERS, 1.0f, 0.85f);
        ExhalationManager.startDenseExhalation(player);
        boolean dream = stack.isOf(ExampleMod.DREAM_OPIUM_PIPE);
        com.example.effects.EffectManager.addEffect(player, dream ? com.example.effects.EffectManager.EffectType.DREAM
                : com.example.effects.EffectManager.EffectType.OPIUM, 0.95f, 1f, dream ? 0.08f : 0.16f, dream ? 0.006f : 0.01f);
        DrugCraving.addPuff(player, 30);
        player.getItemCooldownManager().set(this, 20);
        if (!player.getAbilities().creativeMode) {
            int used = stack.getDamage() + 1;
            if (used >= 5) {
                ItemStack empty = new ItemStack(ExampleMod.SMOKING_PIPE);
                if (stack.hasNbt()) {
                    empty.setNbt(stack.getNbt().copy());
                    empty.removeSubNbt("Damage");
                    empty.removeSubNbt("lit");
                }
                return empty;
            }
            stack.setDamage(used);
        }
        return stack;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!filled || !(world instanceof net.minecraft.server.world.ServerWorld serverWorld) || !(entity instanceof LivingEntity living)
                || living.age % PASSIVE_SMOKE_INTERVAL != 0) return;
        boolean head = living.getEquippedStack(EquipmentSlot.HEAD) == stack;
        boolean main = living.getMainHandStack() == stack;
        boolean off = living.getOffHandStack() == stack;
        if (!head && !main && !off) return;
        Vec3d forward = Vec3d.fromPolar(head ? living.getPitch() : 0, living.getHeadYaw()).normalize();
        Vec3d right = Vec3d.fromPolar(0, living.getHeadYaw() - 90);
        boolean rightHand = main == (living.getMainArm() == net.minecraft.util.Arm.RIGHT);
        Vec3d pos;
        if (head) {
            // The bowl sits forward and to the right of the mouth in the HEAD display transform.
            pos = living.getEyePos().add(forward.multiply(0.52)).add(right.multiply(-0.34)).add(0, 0.08, 0);
        } else {
            // Approximate the third-person hand and then move toward the bowl at the end of the pipe.
            double side = rightHand ? -0.48 : 0.48;
            pos = living.getPos().add(0, living.getHeight() * 0.72, 0)
                    .add(forward.multiply(0.58)).add(right.multiply(side)).add(0, 0.08, 0);
        }
        serverWorld.spawnParticles(ExampleMod.PIPE_SMOKE, pos.x, pos.y, pos.z,
                0, 0, 0.01, 0, 1.0);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        if (filled) tooltip.add(Text.translatable("tooltip.smokemod.pipe.puffs", 5 - stack.getDamage()));
        tooltip.add(Text.translatable("tooltip.smokemod.pipe.equip"));
    }
}
