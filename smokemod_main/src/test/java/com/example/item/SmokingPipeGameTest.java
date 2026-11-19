package com.example.item;

import com.example.ExampleMod;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;

public class SmokingPipeGameTest implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void chargeCancellationAndHeadSlot(TestContext context) {
        var player = context.createMockCreativeServerPlayerInWorld();
        player.getAbilities().creativeMode = false;
        ItemStack stack = new ItemStack(ExampleMod.OPIUM_PIPE);
        stack.setCustomName(Text.literal("My pipe"));
        player.setStackInHand(Hand.MAIN_HAND, stack);
        check(stack.getUseAction() == UseAction.NONE, "Pipe must keep its configured hand pose");
        ExampleMod.OPIUM_PIPE.use(context.getWorld(), player, Hand.MAIN_HAND);
        ExampleMod.OPIUM_PIPE.onStoppedUsing(stack, context.getWorld(), player, 25);
        player.stopUsingItem();
        check(stack.getDamage() == 0, "Cancelled puff must not consume filling");
        for (int puff = 1; puff <= 5; puff++) {
            stack = ExampleMod.OPIUM_PIPE.finishUsing(stack, context.getWorld(), player);
            if (puff < 5) check(stack.isOf(ExampleMod.OPIUM_PIPE) && stack.getDamage() == puff,
                    "Each complete puff must consume exactly one charge");
        }
        check(stack.isOf(ExampleMod.SMOKING_PIPE) && stack.getCount() == 1,
                "Fifth puff must return one empty pipe");
        check(stack.getName().getString().equals("My pipe"), "Empty pipe must keep custom name");
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ExampleMod.OPIUM_PIPE));
        player.setSneaking(true);
        ExampleMod.OPIUM_PIPE.use(context.getWorld(), player, Hand.MAIN_HAND);
        check(player.getEquippedStack(EquipmentSlot.HEAD).isOf(ExampleMod.OPIUM_PIPE)
                && player.getMainHandStack().isEmpty(), "Equip must move pipe to head without duplication");
        context.complete();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
