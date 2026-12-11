package com.example.nicotine;

import com.example.ExampleMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Shared craving meter replenished by cannabis and opium puffs. */
public final class DrugCraving {
    public static final Identifier SYNC_ID = Identifier.of(ExampleMod.MOD_ID, "drug_craving_sync");

    /** Максимальный уровень наркотической зависимости */
    public static final int MAX = 100;
    /** Минимальный уровень наркотической зависимости */
    public static final int MIN = 0;
    /** Стартовый уровень при первом входе (зависимости нет) */
    public static final int DEFAULT = 0;
    /** Пополнение за одну затяжку косяка/опиума по умолчанию */
    public static final int ADD_PER_PUFF = 20;
    /** Период убывания: 20 тиков = 1 секунда */
    public static final int DECAY_PERIOD_TICKS = 2000;
    /** Период урона при ломке: 40 тиков = 2 секунды */
    public static final int DAMAGE_PERIOD_TICKS = 40;

    private static int ticks;
    private static int damageTicks;

    private DrugCraving() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks >= DECAY_PERIOD_TICKS) {
                ticks = 0;
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    State state = State.get(server);
                    if (!state.hasPlayer(player.getUuid())) continue;
                    int level = state.getLevel(player.getUuid());
                    if (level > 0) state.setLevel(player.getUuid(), level - 1);
                    sync(player);
                }
            }
            if (++damageTicks >= DAMAGE_PERIOD_TICKS) {
                damageTicks = 0;
                State state = State.get(server);
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    if (player.isCreative() || player.isSpectator()
                            || !state.hasPlayer(player.getUuid()) || state.getLevel(player.getUuid()) > 0) continue;
                    player.damage(player.getWorld().getDamageSources().wither(), 1.0f);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 0));
                }
            }
        });
    }

    public static void addPuff(ServerPlayerEntity player, int amount) {
        State state = State.get(player.getServer());
        state.setLevel(player.getUuid(), Math.min(100, state.getLevel(player.getUuid()) + amount));
        sync(player);
    }

    public static void sync(ServerPlayerEntity player) {
        var buf = PacketByteBufs.create();
        State state = State.get(player.getServer());
        buf.writeBoolean(state.hasPlayer(player.getUuid()));
        buf.writeInt(state.getLevel(player.getUuid()));
        ServerPlayNetworking.send(player, SYNC_ID, buf);
    }

    private static final class State extends PersistentState {
        private final Map<UUID, Integer> levels = new HashMap<>();

        static State fromNbt(NbtCompound nbt) {
            State state = new State();
            NbtCompound players = nbt.getCompound("players");
            for (String key : players.getKeys()) {
                try { state.levels.put(UUID.fromString(key), players.getInt(key)); }
                catch (IllegalArgumentException ignored) { }
            }
            return state;
        }

        static State get(MinecraftServer server) {
            return server.getWorld(World.OVERWORLD).getPersistentStateManager()
                    .getOrCreate(State::fromNbt, State::new, "smokemod_drug_craving");
        }

        boolean hasPlayer(UUID uuid) { return levels.containsKey(uuid); }
        int getLevel(UUID uuid) { return levels.getOrDefault(uuid, 0); }
        void setLevel(UUID uuid, int level) {
            levels.put(uuid, Math.max(0, Math.min(100, level)));
            markDirty();
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt) {
            NbtCompound players = new NbtCompound();
            levels.forEach((uuid, level) -> players.putInt(uuid.toString(), level));
            nbt.put("players", players);
            return nbt;
        }
    }
}
