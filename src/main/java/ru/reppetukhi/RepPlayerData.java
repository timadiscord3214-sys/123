package ru.reppetukhi;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

public class RepPlayerData extends PersistentState {
    private static final String STORAGE_KEY = "rep_petukhi_players";
    private final Map<UUID, PlayerProfile> profiles = new HashMap<>();

    public static RepPlayerData get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(
                RepPlayerData::fromNbt,
                RepPlayerData::new,
                STORAGE_KEY
        );
    }

    public boolean createIfMissing(UUID uuid) {
        if (profiles.containsKey(uuid)) return false;
        profiles.put(uuid, new PlayerProfile(100, 1));
        markDirty();
        return true;
    }

    public int getMoney(UUID uuid) {
        return getOrCreate(uuid).money;
    }

    public int getLevel(UUID uuid) {
        return getOrCreate(uuid).level;
    }

    public void addMoney(UUID uuid, int amount) {
        PlayerProfile profile = getOrCreate(uuid);
        profile.money = Math.max(0, profile.money + amount);
        markDirty();
    }

    private PlayerProfile getOrCreate(UUID uuid) {
        return profiles.computeIfAbsent(uuid, ignored -> new PlayerProfile(100, 1));
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Map.Entry<UUID, PlayerProfile> entry : profiles.entrySet()) {
            NbtCompound playerTag = new NbtCompound();
            playerTag.putUuid("uuid", entry.getKey());
            playerTag.putInt("money", entry.getValue().money);
            playerTag.putInt("level", entry.getValue().level);
            list.add(playerTag);
        }
        nbt.put("players", list);
        return nbt;
    }

    public static RepPlayerData fromNbt(NbtCompound nbt) {
        RepPlayerData data = new RepPlayerData();
        NbtList list = nbt.getList("players", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound playerTag = list.getCompound(i);
            UUID uuid = playerTag.getUuid("uuid");
            data.profiles.put(uuid, new PlayerProfile(
                    playerTag.getInt("money"),
                    Math.max(1, playerTag.getInt("level"))
            ));
        }
        return data;
    }

    private static class PlayerProfile {
        private int money;
        private int level;

        private PlayerProfile(int money, int level) {
            this.money = money;
            this.level = level;
        }
    }
}
