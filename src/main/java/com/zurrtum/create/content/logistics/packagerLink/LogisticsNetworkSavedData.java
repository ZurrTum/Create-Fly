package com.zurrtum.create.content.logistics.packagerLink;

import com.mojang.serialization.Codec;
import com.zurrtum.create.AllSavedDataType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LogisticsNetworkSavedData extends SavedData {
    public static final Codec<LogisticsNetworkSavedData> CODEC = Codec.list(LogisticsNetwork.CODEC)
        .xmap(LogisticsNetworkSavedData::createMap, LogisticsNetworkSavedData::toList)
        .xmap(LogisticsNetworkSavedData::new, LogisticsNetworkSavedData::getLogisticsNetworks);

    private final Map<UUID, LogisticsNetwork> logisticsNetworks;

    public Map<UUID, LogisticsNetwork> getLogisticsNetworks() {
        return logisticsNetworks;
    }

    public LogisticsNetworkSavedData() {
        logisticsNetworks = new HashMap<>();
    }

    private LogisticsNetworkSavedData(Map<UUID, LogisticsNetwork> logisticsNetworks) {
        this.logisticsNetworks = logisticsNetworks;
    }

    private static Map<UUID, LogisticsNetwork> createMap(List<LogisticsNetwork> list) {
        Map<UUID, LogisticsNetwork> logisticsNetworks = new HashMap<>();
        list.forEach(network -> logisticsNetworks.put(network.id, network));
        return logisticsNetworks;
    }

    private static List<LogisticsNetwork> toList(Map<UUID, LogisticsNetwork> logisticsNetworks) {
        return logisticsNetworks.values().stream().toList();
    }

    public static LogisticsNetworkSavedData load(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(AllSavedDataType.LOGISTICS);
    }
}
