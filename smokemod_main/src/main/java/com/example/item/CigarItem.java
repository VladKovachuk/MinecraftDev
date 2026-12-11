package com.example.item;

import com.example.ExampleMod;
import com.example.effects.EffectManager;
import com.example.nicotine.NicotineManager;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.network.packet.s2c.play.StopSoundS2CPacket;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import java.util.List;

public class CigarItem extends CigaretteItem {
    public CigarItem(Settings settings) { super(settings); }

    @Override
    protected void applySmokingEffect(ServerPlayerEntity player) {
        EffectManager.addEffect(player, EffectManager.EffectType.CIGAR_VINTAGE, 0.65f, 1f, 0.22f, 0.018f);
    }

    public static int getStage(ItemStack stack) {
        if (stack.getDamage() >= 6) return 5;
        if (stack.getDamage() == 0 && (!stack.hasNbt() || !stack.getNbt().getBoolean("lit"))) return 1;
        return 2 + stack.getDamage() / 2;
    }

    @Override public int getMaxUseTime(ItemStack stack) { return 100; }

    // The existing recording has 149760 samples at 44100 Hz. This pitch fits it to five seconds.
    @Override protected float getInhalePitch() { return 149760f / (44100f * 5f); }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.getDamage() >= 6) return TypedActionResult.fail(stack);
        if (player.getItemCooldownManager().isCoolingDown(this)) return TypedActionResult.pass(stack);
        if (!world.isClient) stack.getOrCreateNbt().putBoolean("lit", true);
        return super.use(world, player, hand);
    }

    private void stopInhale(ServerPlayerEntity player) {
        for (ServerPlayerEntity listener : player.getServerWorld().getPlayers()) {
            if (listener.squaredDistanceTo(player) <= 256) {
                listener.networkHandler.sendPacket(new StopSoundS2CPacket(ExampleMod.SOUND_CIGARETTE_ID, SoundCategory.PLAYERS));
            }
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remaining) {
        if (!world.isClient && user instanceof ServerPlayerEntity player) stopInhale(player);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (world.isClient || !(user instanceof ServerPlayerEntity player) || stack.getDamage() >= 6) return stack;
        stopInhale(player);
        stack.getOrCreateNbt().putBoolean("lit", true);
        world.playSound(null, player.getBlockPos(), ExampleMod.SOUND_EXHALATION, SoundCategory.PLAYERS, 1f, 1f);
        ExhalationManager.startCigarExhalation(player);
        NicotineManager.addPuff(player, getNicotineAmount());
        applySmokingEffect(player);
        player.getItemCooldownManager().set(this, 20);
        if (!player.getAbilities().creativeMode) stack.setDamage(Math.min(6, stack.getDamage() + 1));
        return stack;
    }

    @Override public Text getName(ItemStack stack) {
        return stack.getDamage() >= 6 ? Text.translatable("item.smokemod.cigar_butt") : super.getName(stack);
    }

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.smokemod.cigar.puffs", Math.max(0, 6 - stack.getDamage())));
    }
}
