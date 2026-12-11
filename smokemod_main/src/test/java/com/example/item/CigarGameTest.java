package com.example.item;

import com.example.ExampleMod;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;

public class CigarGameTest implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sixPuffsAndUnsmokableButt(TestContext context) {
        var player = context.createMockCreativeServerPlayerInWorld();
        player.getAbilities().creativeMode = false;
        var stack = new ItemStack(ExampleMod.CIGAR);
        player.setStackInHand(Hand.MAIN_HAND, stack);
        check(CigarItem.getStage(stack) == 1, "New cigar is unlit");
        check(stack.getMaxUseTime() == 2 * new ItemStack(ExampleMod.CIGARETTE).getMaxUseTime(), "Double puff duration");
        ExampleMod.CIGAR.use(context.getWorld(), player, Hand.MAIN_HAND);
        check(CigarItem.getStage(stack) == 2, "Lighting selects stage two");
        ExampleMod.CIGAR.onStoppedUsing(stack, context.getWorld(), player, 50);
        player.stopUsingItem();
        check(stack.getDamage() == 0, "Interrupted puff consumes no durability");
        int[] stages = {2, 3, 3, 4, 4, 5};
        for (int puff = 1; puff <= 6; puff++) {
            stack = ExampleMod.CIGAR.finishUsing(stack, context.getWorld(), player);
            check(stack.getDamage() == puff && CigarItem.getStage(stack) == stages[puff - 1], "Wrong stage or charge count");
        }
        check(stack.getCount() == 1 && stack.isOf(ExampleMod.CIGAR), "Butt survives final puff");
        player.getItemCooldownManager().remove(ExampleMod.CIGAR);
        check(ExampleMod.CIGAR.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.FAIL, "Butt cannot be smoked");
        context.complete();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
