package org.ggunoboclan.clan;

import org.bukkit.Bukkit;
import org.ggunoboclan.clan.commands.ClanCommand;
import org.ggunoboclan.clan.data.ClanManager;
import org.ggunoboclan.clan.hooks.ClanPlaceholder;
import org.ggunoboclan.clan.listeners.ClanListener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Ggunoboclan extends JavaPlugin {
    private ClanManager clanManager;
    private ClanCommand clanCommand;
    private ClanListener clanListener;


    private final Map<UUID, String> invites = new HashMap<>();
    @Override
    public void onEnable() {
        // 1. 매니저 초기화
        this.clanManager = new ClanManager(this);
        this.clanCommand = new ClanCommand(this);
        this.clanListener = new ClanListener(this);

        // 2. 명령어 객체 생성 및 저장
        this.clanCommand = new ClanCommand(this);
        ClanCommand clanCmd = new ClanCommand(this);
        getCommand("클랜").setExecutor(this.clanCommand);
        getCommand("클랜").setTabCompleter(clanCmd);

        // 3. 리스너 등록
        getServer().getPluginManager().registerEvents(new ClanListener(this), this);

        // PlaceholderAPI가 서버에 설치되어 있는지 확인 후 등록
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new ClanPlaceholder(this).register();
            getLogger().info("PlaceholderAPI 연동 완료: %ggunoboclan_name%");
        }

        getLogger().info("Ggunoboclan 플러그인이 성공적으로 활성화되었습니다.");
    }

    @Override
    public void onDisable() {
        if (this.clanManager != null) {
            clanManager.saveAll();
        }
    }

    // ClanListener에서 호출할 수 있도록 Getter 추가
    public ClanManager getClanManager() {
        return clanManager;
    }

    public ClanCommand getClanCommand() {
        return clanCommand;
    }

    public ClanListener getClanListener() {
        return clanListener;
    }

    public Map<UUID, String> getInvites() {
        return invites;
    }
}