package com.example;

import com.example.client.render.DryingTableBlockEntityRenderer;
import com.example.client.render.LayeredJarModel;
import com.example.effects.EffectManager;
import com.example.nicotine.NicotineManager;
import com.example.nicotine.DrugCraving;
import com.example.mixin.client.WithdrawalJumpInvoker;
import com.example.particle.CigaretteCloudParticle;
import com.example.screen.DryingTableScreen;
import com.example.screen.JarScreen;
import com.example.screen.CookpotScreen;
import com.example.shader.ShaderManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.Hand;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;

public class ExampleModClient implements ClientModInitializer {

	/** Уровень никотина на клиенте (0–100), синхронизируется с сервером */
	public static int clientNicotineLevel = 100;
	private static final int METER_SIZE = 16;
	private static int clientDrugLevel;
	private static boolean drugMeterActive;

	public static float getWithdrawalStrength() {
		if (!drugMeterActive) return 0.0f;
		return Math.max(0.0f, (25 - clientDrugLevel) / 25.0f);
	}
	private static final Identifier BRAIN_EMPTY_TEXTURE = Identifier.of(ExampleMod.MOD_ID, "textures/gui/brain_empty.png");
	private static final Identifier BRAIN_FULL_TEXTURE = Identifier.of(ExampleMod.MOD_ID, "textures/gui/brain_full.png");
	private static final Identifier LUNGS_EMPTY_TEXTURE = Identifier.of(ExampleMod.MOD_ID,
			"textures/gui/lungs_empty.png");
	private static final Identifier LUNGS_FULL_TEXTURE = Identifier.of(ExampleMod.MOD_ID,
			"textures/gui/lungs_full.png");

	/** Менеджер шейдеров для пост-эффектов */
	private static ShaderManager shaderManager;

	/** Доступ к менеджеру шейдеров из миксина (рендер на финальном кадре) */
	public static ShaderManager getShaderManager() {
		return shaderManager;
	}

	@Override
	public void onInitializeClient() {
		// Прозрачный слой рендеринга — прозрачные пиксели текстуры не черные
		BlockRenderLayerMap.INSTANCE.putBlock(ExampleMod.TOBACCO_CROP, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ExampleMod.CANNABIS_CROP, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ExampleMod.OPIUM_POPPY, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ExampleMod.DRYING_TABLE, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ExampleMod.COOKPOT_FRAME, RenderLayer.getCutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ExampleMod.JAR, RenderLayer.getTranslucent());
		BlockRenderLayerMap.INSTANCE.putBlock(ExampleMod.JAR_LARGE, RenderLayer.getTranslucent());
		LayeredJarModel.register();

		// GUI + рендер предметов сверху блока
		HandledScreens.register(ExampleMod.DRYING_TABLE_SCREEN_HANDLER, DryingTableScreen::new);
		HandledScreens.register(ExampleMod.JAR_SCREEN_HANDLER, JarScreen::new);
		HandledScreens.register(ExampleMod.JAR_LARGE_SCREEN_HANDLER, JarScreen::new);
		HandledScreens.register(ExampleMod.COOKPOT_SCREEN_HANDLER, CookpotScreen::new);
		BlockEntityRendererRegistry.register(ExampleMod.DRYING_TABLE_BLOCK_ENTITY, DryingTableBlockEntityRenderer::new);

		// Инициализируем менеджер шейдеров
		shaderManager = new ShaderManager();
		ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(shaderManager);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> shaderManager.reset());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> shaderManager.close());

		// Привязываем кастомную частицу к нашей фабрике
		ParticleFactoryRegistry.getInstance().register(ExampleMod.CIGARETTE_CLOUD, CigaretteCloudParticle.Factory::new);
		ParticleFactoryRegistry.getInstance().register(ExampleMod.PIPE_SMOKE, com.example.particle.PipeSmokeParticle.Factory::new);

		// Регистрируем предикат модели для сигареты (зажжена/не зажжена — меняет
		// текстуру)
		ModelPredicateProviderRegistry.register(
				ExampleMod.CIGARETTE,
				Identifier.of(ExampleMod.MOD_ID, "lit"),
				(stack, world, entity, seed) -> {
					if (stack.getNbt() != null && stack.getNbt().getBoolean("lit")) {
						return 1.0f;
					}
					return 0.0f;
				});

		ModelPredicateProviderRegistry.register(ExampleMod.CIGAR,
                Identifier.of(ExampleMod.MOD_ID, "cigar_stage"),
                (stack, world, entity, seed) -> com.example.item.CigarItem.getStage(stack) / 10.0f);

        // Предикат модели для сигареты с фильтром (зажжена/не зажжена)
		ModelPredicateProviderRegistry.register(
				ExampleMod.FILTERED_CIGARETTE,
				Identifier.of(ExampleMod.MOD_ID, "lit"),
				(stack, world, entity, seed) -> {
					if (stack.getNbt() != null && stack.getNbt().getBoolean("lit")) {
						return 1.0f;
					}
					return 0.0f;
				});

		// Предикат модели для джоинта (зажжён/не зажжён — меняет текстуру)
		ModelPredicateProviderRegistry.register(
				ExampleMod.JOINT,
				Identifier.of(ExampleMod.MOD_ID, "lit"),
				(stack, world, entity, seed) -> {
					if (stack.getNbt() != null && stack.getNbt().getBoolean("lit")) {
						return 1.0f;
					}
					return 0.0f;
				});

		ModelPredicateProviderRegistry.register(ExampleMod.CURED_JOINT,
				Identifier.of(ExampleMod.MOD_ID, "lit"),
				(stack, world, entity, seed) -> stack.hasNbt() && stack.getNbt().getBoolean("lit") ? 1.0f : 0.0f);
		// Tint the existing UV-mapped paper to warm olive; keep the ember end unchanged.
		ColorProviderRegistry.ITEM.register(
				(stack, tintIndex) -> tintIndex == 0 ? 0xB9C58C : 0xFFFFFF, ExampleMod.CURED_JOINT);

		// Приём пакета с сервера: обновляем clientNicotineLevel
		ClientPlayNetworking.registerGlobalReceiver(NicotineManager.NICOTINE_SYNC_ID,
				(client, handler, buf, responseSender) -> {
					int level = buf.readInt();
					client.execute(() -> clientNicotineLevel = level);
				});

		// Приём пакета с сервера: обновляем уровни эффектов с параметрами
		ClientPlayNetworking.registerGlobalReceiver(EffectManager.EFFECT_SYNC_ID,
				(client, handler, buf, responseSender) -> {
					int effectCount = buf.readInt();
					// Используем структуру для хранения всех параметров эффекта
					class EffectData {
						float value, fadeIn, fadeOut;
						EffectData(float v, float fi, float fo) { value = v; fadeIn = fi; fadeOut = fo; }
					}
					java.util.Map<String, EffectData> receivedEffects = new java.util.HashMap<>();
					for (int i = 0; i < effectCount; i++) {
						receivedEffects.put(buf.readString(), new EffectData(buf.readFloat(), buf.readFloat(), buf.readFloat()));
					}

					client.execute(() -> {
						shaderManager.clearTargets();
						for (java.util.Map.Entry<String, EffectData> entry : receivedEffects.entrySet()) {
							String effectTypeName = entry.getKey();
							EffectData data = entry.getValue();
							try {
								EffectManager.EffectType type = EffectManager.EffectType.valueOf(effectTypeName);
								switch (type) {
									case DESATURATION:
										shaderManager.setDesaturationParams(data.value, data.fadeIn, data.fadeOut);
										break;
									case BLUR:
										shaderManager.setBlur(data.value);
										break;
									case DISTORTION:
										shaderManager.setDistortion(data.value);
										break;
										case CIGAR_VINTAGE:
                                            shaderManager.setVintageParams(data.value, data.fadeIn, data.fadeOut);
                                            break;
                                        case DREAM:
											shaderManager.setDreamParams(data.value, data.fadeIn, data.fadeOut);
											break;
										case OPIUM:
											shaderManager.setOpiumParams(data.value, data.fadeIn, data.fadeOut);
											break;
										case CURED_JOINT:
										shaderManager.setCuredJointParams(data.value, data.fadeIn, data.fadeOut);
										break;
									case JOINT:
										shaderManager.setJointParams(data.value, data.fadeIn, data.fadeOut);
										break;
								}
							} catch (IllegalArgumentException e) {
								ExampleMod.LOGGER.warn("Unknown effect type: {}", effectTypeName);
							}
						}
					});
				});

		ClientPlayNetworking.registerGlobalReceiver(DrugCraving.SYNC_ID,
                (client, handler, buf, responseSender) -> {
                    boolean active = buf.readBoolean();
                    int level = buf.readInt();
                    client.execute(() -> {
                        drugMeterActive = active;
                        clientDrugLevel = level;
                    });
                });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            drugMeterActive = false;
            clientDrugLevel = 0;
        });
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || client.currentScreen != null || client.isPaused()
					|| !client.player.isAlive() || client.player.isSpectator()) return;
			float strength = drugMeterActive ? Math.max(0.0f, (15 - clientDrugLevel) / 15.0f) : 0.0f;
			if (strength <= 0.0f) return;
			if (client.player.isOnGround() && client.player.getRandom().nextFloat() < 0.03f * strength) {
				((WithdrawalJumpInvoker) client.player).smokemod$jump();
			}
			if (client.player.getMainHandStack().isEmpty() && !client.player.handSwinging
					&& client.player.getRandom().nextFloat() < 0.02f * strength) {
				client.player.swingHand(Hand.MAIN_HAND);
			}
		});

		// HUD: индикатор лёгких, ниже прицела
		HudRenderCallback.EVENT.register((context, tickDelta) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.debugEnabled || mc.options.hudHidden) return;

            int hungerRight = mc.getWindow().getScaledWidth() / 2 + 91;
            int y = mc.getWindow().getScaledHeight() - 39 - METER_SIZE - 2;
            if (mc.player.isSubmergedInWater() || mc.player.getAir() < mc.player.getMaxAir()) {
                y -= 10;
            }
            int rightSlot = hungerRight - METER_SIZE;
            int lungsX = drugMeterActive ? rightSlot - METER_SIZE - 2 : rightSlot;
            drawMeter(context, LUNGS_EMPTY_TEXTURE, LUNGS_FULL_TEXTURE, lungsX, y, clientNicotineLevel);
            if (drugMeterActive) {
                drawMeter(context, BRAIN_EMPTY_TEXTURE, BRAIN_FULL_TEXTURE, rightSlot, y, clientDrugLevel);
            }
        });

		// Приём пакета мгновенного сброса (смерть игрока и т.п.) — без плавного затухания
		ClientPlayNetworking.registerGlobalReceiver(EffectManager.EFFECT_CLEAR_ID,
				(client, handler, buf, responseSender) -> {
					client.execute(() -> {
						if (shaderManager != null) {
							shaderManager.setInstantReset(true);
						}
					});
				});

		
	}
    private static void drawMeter(net.minecraft.client.gui.DrawContext context,
                                  Identifier empty, Identifier full, int x, int y, int level) {
		context.drawTexture(empty, x, y, 0, 0, METER_SIZE, METER_SIZE, METER_SIZE, METER_SIZE);
		int filled = Math.round(Math.max(0, Math.min(100, level)) * 14 / 100f);
        if (filled > 0) {
			int top = 15 - filled;
			context.drawTexture(full, x, y + top, 0, top,
					METER_SIZE, filled, METER_SIZE, METER_SIZE);
        }
    }

}



