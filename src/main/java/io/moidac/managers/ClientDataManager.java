package io.moidac.managers;

import io.moidac.ClientType;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClientDataManager {

    private final Map<UUID, ClientType> clientTypes = new ConcurrentHashMap<>();
    private final Map<UUID, String>     brands      = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> channels   = new ConcurrentHashMap<>();

    public void setClientType(UUID uuid, ClientType type) {
        clientTypes.put(uuid, type);
    }

    public ClientType getClientType(UUID uuid) {
        return clientTypes.getOrDefault(uuid, ClientType.UNKNOWN);
    }

    public void setBrand(UUID uuid, String brand) {
        brands.put(uuid, brand);
        ClientType detected = detectClientByBrand(brand);
        if (detected != ClientType.UNKNOWN) {
            clientTypes.put(uuid, detected);
        }
    }

    public String getBrand(UUID uuid) {
        return brands.getOrDefault(uuid, "");
    }

    public void setChannels(UUID uuid, Set<String> ch) {
        channels.put(uuid, ch);
        ClientType detected = detectClientByChannels(ch);
        if (detected != ClientType.UNKNOWN) {
            clientTypes.put(uuid, detected);
        }
    }

    public Set<String> getChannels(UUID uuid) {
        return channels.getOrDefault(uuid, Set.of());
    }

    public void remove(UUID uuid) {
        clientTypes.remove(uuid);
        brands.remove(uuid);
        channels.remove(uuid);
    }

    private ClientType detectClientByBrand(String brand) {
        if (brand == null || brand.isEmpty()) return ClientType.UNKNOWN;
        String lower = brand.toLowerCase();
        if (lower.contains("meteor"))            return ClientType.METEOR;
        if (lower.contains("wurst"))              return ClientType.WURST;
        if (lower.contains("aristois"))           return ClientType.ARISTOIS;
        if (lower.contains("impact"))             return ClientType.IMPACT;
        if (lower.contains("liquidbounce"))       return ClientType.LIQUIDBOUNCE;
        if (lower.contains("inertia"))            return ClientType.INERTIA;
        if (lower.contains("lambda"))             return ClientType.LAMBDA;
        if (lower.contains("rusherhack"))         return ClientType.RUSHERHACK;
        if (lower.contains("bleachhack"))         return ClientType.BLEACHHACK;
        if (lower.contains("lunar"))              return ClientType.LUNAR;
        if (lower.contains("badlion"))            return ClientType.BADLION;
        if (lower.contains("labymod") || lower.contains("laby")) return ClientType.LABYMOD;
        if (lower.contains("fabric"))             return ClientType.FABRIC;
        if (lower.contains("forge"))              return ClientType.FORGE;
        if (lower.contains("neoforge"))           return ClientType.NEOFORGE;
        if (lower.contains("quilt"))              return ClientType.QUILT;
        return ClientType.UNKNOWN;
    }

    private ClientType detectClientByChannels(Set<String> ch) {
        if (ch == null || ch.isEmpty()) return ClientType.UNKNOWN;
        for (String c : ch) {
            String lower = c.toLowerCase();
            if (lower.contains("meteor-client") || lower.contains("meteor:client")
                || lower.contains("meteorclient")) return ClientType.METEOR;
            if (lower.contains("wurst"))           return ClientType.WURST;
            if (lower.contains("impact"))          return ClientType.IMPACT;
            if (lower.contains("aristois"))        return ClientType.ARISTOIS;
            if (lower.contains("inertia"))         return ClientType.INERTIA;
            if (lower.contains("lambda"))          return ClientType.LAMBDA;
            if (lower.contains("rusherhack"))      return ClientType.RUSHERHACK;
            if (lower.contains("baritone"))        return ClientType.BARITONE;
            if (lower.contains("bleachhack"))      return ClientType.BLEACHHACK;
            if (lower.contains("liquidbounce"))    return ClientType.LIQUIDBOUNCE;
        }
        for (String c : ch) {
            String lower = c.toLowerCase();
            if (lower.startsWith("fml") || lower.contains("forge:")) return ClientType.FORGE;
            if (lower.startsWith("fabric")) return ClientType.FABRIC;
            if (lower.startsWith("neoforge")) return ClientType.NEOFORGE;
            if (lower.startsWith("quilt")) return ClientType.QUILT;
        }
        return ClientType.UNKNOWN;
    }
}
