package org.ggunoboclan.clan.hooks;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.ggunoboclan.clan.Ggunoboclan;
import org.ggunoboclan.clan.data.Clan;
import org.jetbrains.annotations.NotNull;

public class ClanPlaceholder extends PlaceholderExpansion {

    private final Ggunoboclan plugin;

    public ClanPlaceholder(Ggunoboclan plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getAuthor() {
        return "Ggunobo";
    }

    @Override
    public @NotNull String getIdentifier() {
        return "ggunoboclan"; // %ggunoboclan_xxxx% 형식으로 사용됨
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true; // 리로드 시에도 유지
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());

        // %ggunoboclan_name% : 클랜 이름 출력
        if (params.equalsIgnoreCase("name")) {
            return clan != null ? clan.getName() : "없음";
        }

        // %ggunoboclan_tag% : [클랜이름] 형식으로 출력
        if (params.equalsIgnoreCase("tag")) {
            return clan != null ? "§b[" + clan.getName() + "]" : "";
        }

        return null;
    }
}