package com.example.mixin.client;

import com.example.shader.TripHallucinations;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class HallucinatedMobMixin {
    @Unique private static boolean smokemod$drawing;

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), cancellable = true)
    private void smokemod$replace(LivingEntity entity, float yaw, float delta, MatrixStack matrices,
                                 VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (smokemod$drawing) return;
        LivingEntity replacement = TripHallucinations.replacement(entity);
        if (replacement == null) return;
        smokemod$drawing = true;
        try {
            var renderer = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(replacement);
            renderer.render(replacement, yaw, delta, matrices, consumers, light);
            matrices.push();
            try {
                matrices.translate(0.9, 0, 0.3);
                matrices.scale(0.8f, 0.8f, 0.8f);
                renderer.render(replacement, yaw, delta, matrices, consumers, light);
            } finally { matrices.pop(); }
        } finally { smokemod$drawing = false; }
        ci.cancel();
    }
}
