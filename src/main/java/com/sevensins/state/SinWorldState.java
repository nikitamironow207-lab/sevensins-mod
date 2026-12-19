package com.sevensins.state;

import com.sevensins.SevenSinsMod;
import com.sevensins.sin.SinType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import net.minecraft.world.World;

import java.util.*;

public class SinWorldState extends PersistentState {
    private final Set<SinType> claimedSins = EnumSet.noneOf(SinType.class);
    private final Map<UUID, EnumMap<SinType, Long>> playerUsage = new HashMap<>();

    public static final Type<SinWorldState> TYPE = new Type<>(
            SinWorldState::new,
            SinWorldState::createFromNbt,
            null
    );

    public static SinWorldState getServerState(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        if (overworld == null) return new SinWorldState();
        PersistentStateManager manager = overworld.getPersistentStateManager();
        SinWorldState state = manager.getOrCreate(TYPE, SevenSinsMod.MOD_ID + "_world_state");
        state.markDirty();
        return state;
    }

    public void recordUsage(UUID playerUuid, SinType category, long amount) {
        if (category == null) return;
        playerUsage.computeIfAbsent(playerUuid, k -> new EnumMap<>(SinType.class))
                .merge(category, amount, Long::sum);
        markDirty();
    }

    public SinType allocateSinForPlayer(UUID playerUuid, int onlinePlayersCount, Random random) {
        int maxAllowed = Math.min(7, Math.max(1, onlinePlayersCount));
        if (claimedSins.size() >= maxAllowed) return null;

        List<SinType> available = new ArrayList<>();
        for (SinType type : SinType.values()) {
            if (!claimedSins.contains(type)) available.add(type);
        }
        if (available.isEmpty()) return null;

        EnumMap<SinType, Long> stats = playerUsage.get(playerUuid);
        long totalUsage = stats == null ? 0 : stats.values().stream().mapToLong(Long::longValue).sum();
        SinType chosen;

        if (totalUsage < 200) {
            chosen = available.get(random.nextInt(available.size()));
        } else {
            List<SinType> ranked = new ArrayList<>(available);
            ranked.sort((a, b) -> Long.compare(stats.getOrDefault(b, 0L), stats.getOrDefault(a, 0L)));
            chosen = ranked.getFirst();
        }

        claimedSins.add(chosen);
        markDirty();
        return chosen;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtList claimedList = new NbtList();
        for (SinType sin : claimedSins) claimedList.add(NbtString.of(sin.asString()));
        nbt.put("ClaimedSins", claimedList);

        NbtCompound usageNbt = new NbtCompound();
        playerUsage.forEach((uuid, map) -> {
            NbtCompound pTag = new NbtCompound();
            map.forEach((sin, val) -> pTag.putLong(sin.asString(), val));
            usageNbt.put(uuid.toString(), pTag);
        });
        nbt.put("PlayerUsage", usageNbt);
        return nbt;
    }

    public static SinWorldState createFromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        SinWorldState state = new SinWorldState();
        NbtList claimedList = nbt.getList("ClaimedSins", NbtElement.STRING_TYPE);
        for (int i = 0; i < claimedList.size(); i++) {
            SinType sin = SinType.fromId(claimedList.getString(i));
            if (sin != null) state.claimedSins.add(sin);
        }

        NbtCompound usageNbt = nbt.getCompound("PlayerUsage");
        for (String uuidStr : usageNbt.getKeys()) {
            UUID uuid = UUID.fromString(uuidStr);
            NbtCompound pTag = usageNbt.getCompound(uuidStr);
            EnumMap<SinType, Long> map = new EnumMap<>(SinType.class);
            for (String sinKey : pTag.getKeys()) {
                SinType sin = SinType.fromId(sinKey);
                if (sin != null) map.put(sin, pTag.getLong(sinKey));
            }
            state.playerUsage.put(uuid, map);
        }
        return state;
    }
}