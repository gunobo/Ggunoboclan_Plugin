package org.ggunoboclan.clan.data;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.ggunoboclan.clan.Ggunoboclan;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ClanManager {
    private final Ggunoboclan plugin;
    private final File file;
    private FileConfiguration config;

    private final Map<String, Clan> clans = new HashMap<>();
    private final Map<UUID, String> playerClanMap = new HashMap<>();

    public ClanManager(Ggunoboclan plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "clans.yml");
        if (!file.exists()) {
            plugin.saveResource("clans.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        loadClans();
    }

    // 1. 클랜 생성
    public void createClan(String name, Player leader) {
        if (clans.containsKey(name)) return;

        Clan newClan = new Clan(name, leader.getUniqueId());
        clans.put(name, newClan);
        playerClanMap.put(leader.getUniqueId(), name);

        saveAll();
        // [수정] 직접적인 이름 수정 로직 제거 (외부 변수 사용)
    }

    // 2. 클랜 삭제
    public void deleteClan(String name) {
        Clan clan = clans.remove(name);
        if (clan != null) {
            for (UUID member : clan.getMembers()) {
                playerClanMap.remove(member);
            }
            saveAll();
        }
    }

    // 3. 멤버 추가
    public void addMember(String clanName, UUID uuid) {
        Clan clan = clans.get(clanName);
        if (clan != null) {
            if (!clan.getMembers().contains(uuid)) {
                clan.getMembers().add(uuid);
            }
            playerClanMap.put(uuid, clanName);
            saveAll();
        }
    }

    // 4. 멤버 제거
    public void removeMember(String clanName, UUID uuid) {
        Clan clan = clans.get(clanName);
        if (clan != null) {
            clan.getMembers().remove(uuid);
            playerClanMap.remove(uuid);
            saveAll();
        }
    }

    // 5. 조회 메서드 (외부 플러그인이 리플렉션으로 호출할 핵심 메서드들)

    /**
     * @return 모든 클랜 객체의 리스트 (SimplePost 연동용)
     */
    public List<Clan> getAllClans() {
        return new ArrayList<>(clans.values());
    }

    /**
     * @param name 클랜 이름
     * @return 클랜 객체 (SimplePost 연동용)
     */
    public Clan getClanByName(String name) {
        return clans.get(name);
    }

    public Clan getClanByPlayer(UUID uuid) {
        String clanName = playerClanMap.get(uuid);
        return (clanName != null) ? clans.get(clanName) : null;
    }

    public boolean exists(String name) {
        return clans.containsKey(name);
    }

    // 6. 데이터 저장 (YAML)
    public void saveAll() {
        config = new YamlConfiguration();

        for (Map.Entry<String, Clan> entry : clans.entrySet()) {
            String name = entry.getKey();
            Clan clan = entry.getValue();
            String path = "clans." + name + ".";

            config.set(path + "leader", clan.getLeader().toString());
            config.set(path + "subLeaders", clan.getSubLeaders().stream().map(UUID::toString).toList());
            config.set(path + "members", clan.getMembers().stream().map(UUID::toString).toList());
            config.set(path + "notice", clan.getNotice());
            config.set(path + "pvp", clan.isPvpEnabled());

            if (clan.getSpawn() != null) {
                config.set(path + "spawn", clan.getSpawn());
            }
        }
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // 7. 데이터 로드
    public void loadClans() {
        clans.clear();
        playerClanMap.clear();

        if (!file.exists()) return;

        this.config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = config.getConfigurationSection("clans");

        if (section == null) return;

        for (String clanName : section.getKeys(false)) {
            try {
                String path = "clans." + clanName + ".";
                String leaderStr = config.getString(path + "leader");
                if (leaderStr == null) continue;

                UUID leader = UUID.fromString(leaderStr);
                Clan clan = new Clan(clanName, leader);

                List<String> subLeaders = config.getStringList(path + "subLeaders");
                for (String s : subLeaders) {
                    clan.addSubLeader(UUID.fromString(s));
                }

                List<String> members = config.getStringList(path + "members");
                for (String m : members) {
                    UUID memberUuid = UUID.fromString(m);
                    if (!clan.getMembers().contains(memberUuid)) {
                        clan.getMembers().add(memberUuid);
                    }
                    playerClanMap.put(memberUuid, clanName);
                }

                clan.setNotice(config.getString(path + "notice", "공지가 없습니다."));
                clan.setPvpEnabled(config.getBoolean(path + "pvp", false));

                if (config.contains(path + "spawn")) {
                    clan.setSpawn(config.getLocation(path + "spawn"));
                }

                clans.put(clanName, clan);

            } catch (Exception e) {
                plugin.getLogger().warning(clanName + " 클랜 데이터를 불러오는 중 오류 발생: " + e.getMessage());
            }
        }
        plugin.getLogger().info("성공적으로 " + clans.size() + "개의 클랜 데이터를 로드했습니다.");
    }

    public void promoteSubLeader(String clanName, UUID uuid) {
        Clan clan = clans.get(clanName);
        if (clan != null) {
            clan.addSubLeader(uuid);
            saveAll();
        }
    }

    public void demoteSubLeader(String clanName, UUID uuid) {
        Clan clan = clans.get(clanName);
        if (clan != null) {
            clan.removeSubLeader(uuid);
            saveAll();
        }
    }
}