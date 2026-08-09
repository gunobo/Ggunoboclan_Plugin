package org.ggunoboclan.clan.data;

import org.bukkit.Location;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Clan {
    private final String name;
    private UUID leader;
    private final Set<UUID> subLeaders; // 부방장 목록
    private final Set<UUID> members;     // 전체 멤버 목록 (리더 포함)
    private Location spawn;
    private String notice;              // 클랜 공지사항
    private boolean pvpEnabled;         // 클랜원 간 PVP 허용 여부

    public Clan(String name, UUID leader) {
        this.name = name;
        this.leader = leader;
        this.subLeaders = new HashSet<>();
        this.members = new HashSet<>();
        this.members.add(leader); // 리더를 멤버 목록에 추가
        this.notice = "공지가 설정되지 않았습니다.";
        this.pvpEnabled = false; // 기본값은 PVP 차단
    }

    // --- [ 기본 정보 Getter & Setter ] ---
    public String getName() {
        return name;
    }

    public UUID getLeader() {
        return leader;
    }

    public void setLeader(UUID leader) {
        this.leader = leader;
        // 리더가 바뀌면 새로운 리더도 멤버 목록에 있어야 함
        if (leader != null) {
            this.members.add(leader);
        }
    }

    /**
     * 전체 멤버 목록을 반환합니다.
     * SimplePost에서 리플렉션으로 이 메서드를 호출하여 UUID 리스트를 가져갑니다.
     */
    public Set<UUID> getMembers() {
        return members;
    }

    /**
     * 멤버를 안전하게 추가합니다.
     */
    public void addMember(UUID uuid) {
        if (uuid != null) {
            this.members.add(uuid);
        }
    }

    /**
     * 멤버를 안전하게 제거합니다.
     */
    public void removeMember(UUID uuid) {
        this.members.remove(uuid);
        this.subLeaders.remove(uuid); // 멤버에서 나가면 부방장에서도 자동 제거
    }

    public Location getSpawn() {
        return spawn;
    }

    public void setSpawn(Location spawn) {
        this.spawn = spawn;
    }

    // --- [ 부방장 관련 ] ---
    public Set<UUID> getSubLeaders() {
        return subLeaders;
    }

    public boolean isSubLeader(UUID uuid) {
        return subLeaders.contains(uuid);
    }

    public void addSubLeader(UUID uuid) {
        if (uuid != null) {
            subLeaders.add(uuid);
            this.members.add(uuid); // 부방장은 당연히 멤버여야 함
        }
    }

    public void removeSubLeader(UUID uuid) {
        subLeaders.remove(uuid);
    }

    // --- [ 공지사항 관련 ] ---
    public String getNotice() {
        return notice;
    }

    public void setNotice(String notice) {
        this.notice = notice;
    }

    // --- [ PVP 설정 관련 ] ---
    public boolean isPvpEnabled() {
        return pvpEnabled;
    }

    public void setPvpEnabled(boolean pvpEnabled) {
        this.pvpEnabled = pvpEnabled;
    }
}