package org.ggunoboclan.clan.listeners;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.ggunoboclan.clan.Ggunoboclan;
import org.ggunoboclan.clan.data.Clan;

public class ClanListener implements Listener {
    private final Ggunoboclan plugin;

    public ClanListener(Ggunoboclan plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // [수정] 직접적인 이름 업데이트 로직 제거 (외부 변수 사용 환경)

        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan != null && clan.getNotice() != null && !clan.getNotice().isEmpty()) {
            player.sendMessage(Component.text("§b§l[클랜공지] §f" + clan.getNotice()));
        }
    }

    // [삭제] updateNameAndTab 메서드 제거 (외부 플러그인에서 변수로 처리)

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPvp(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && event.getEntity() instanceof Player victim) {
            Clan clanA = plugin.getClanManager().getClanByPlayer(attacker.getUniqueId());
            Clan clanB = plugin.getClanManager().getClanByPlayer(victim.getUniqueId());

            if (clanA != null && clanA.equals(clanB) && !clanA.isPvpEnabled()) {
                event.setCancelled(true);
                attacker.sendMessage(Component.text("§c[!] 같은 클랜원은 공격할 수 없습니다."));
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title()).trim();
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        // --- 클랜 설정 UI ---
        if (title.contains("클랜 설정")) {
            event.setCancelled(true);
            if (clicked.getType() == Material.PLAYER_HEAD) plugin.getClanCommand().openMemberDetailUI(player, 0);
            else if (clicked.getType() == Material.NETHERITE_SWORD) { player.performCommand("클랜 PVP"); player.closeInventory(); }
            else if (clicked.getType() == Material.ENDER_PEARL) { player.performCommand("클랜 스폰설정"); player.closeInventory(); }
            else if (clicked.getType() == Material.PAPER) { player.sendMessage(Component.text("§b[!] 공지 수정은 '/클랜 공지 [내용]'을 입력하세요.")); player.closeInventory(); }
            else if (clicked.getType() == Material.TNT) { player.sendMessage(Component.text("§c[!] 클랜 해체는 '/클랜 삭제'를 입력하세요.")); player.closeInventory(); }
        }

        // --- 클랜원 목록/관리 UI ---
        else if (title.contains("클랜원 목록") || title.contains("클랜원 관리")) {
            event.setCancelled(true);
            int currentPage = 0;
            try {
                String pageStr = title.replaceAll("[^0-9]", "");
                if (!pageStr.isEmpty()) currentPage = Integer.parseInt(pageStr) - 1;
            } catch (Exception ignored) {}

            if (clicked.getType() == Material.BARRIER) {
                plugin.getClanCommand().openClanUI(player);
            } else if (clicked.getType() == Material.ARROW || clicked.getType() == Material.FEATHER) {
                if (clicked.getItemMeta() == null) return;
                String itemName = PlainTextComponentSerializer.plainText().serialize(clicked.getItemMeta().displayName());
                if (itemName.contains("이전")) plugin.getClanCommand().openMemberDetailUI(player, Math.max(0, currentPage - 1));
                else if (itemName.contains("다음")) plugin.getClanCommand().openMemberDetailUI(player, currentPage + 1);
            }
            else if (clicked.getType() == Material.PLAYER_HEAD) {
                SkullMeta meta = (SkullMeta) clicked.getItemMeta();
                if (meta == null || meta.getOwningPlayer() == null) return;

                OfflinePlayer target = meta.getOwningPlayer();
                Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());

                if (clan == null || !clan.getLeader().equals(player.getUniqueId())) return;
                if (target.getUniqueId().equals(player.getUniqueId())) return;

                if (event.isLeftClick()) {
                    if (clan.isSubLeader(target.getUniqueId())) {
                        plugin.getClanManager().demoteSubLeader(clan.getName(), target.getUniqueId());
                        player.sendMessage(Component.text("§e[!] " + target.getName() + "님을 부방장에서 해임했습니다."));
                    } else {
                        plugin.getClanManager().promoteSubLeader(clan.getName(), target.getUniqueId());
                        player.sendMessage(Component.text("§a[!] " + target.getName() + "님을 부방장으로 임명했습니다."));
                    }
                    plugin.getClanCommand().openMemberDetailUI(player, currentPage);
                }
                else if (event.isRightClick()) {
                    plugin.getClanCommand().openKickConfirmUI(player, target);
                }
            }
        }

        // --- 방출 확인 UI ---
        else if (title.contains("방출 확인")) {
            event.setCancelled(true);
            Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
            if (clan == null) return;

            String targetName = title.split(":")[1].trim();
            OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);

            if (clicked.getType() == Material.TNT || clicked.getType() == Material.RED_TERRACOTTA) {
                plugin.getClanManager().removeMember(clan.getName(), target.getUniqueId());
                player.sendMessage(Component.text("§c[!] " + target.getName() + "님을 클랜에서 방출했습니다."));
                player.closeInventory();
            }
            else if (clicked.getType() == Material.OAK_DOOR || clicked.getType() == Material.LIME_TERRACOTTA || clicked.getType() == Material.ARROW) {
                plugin.getClanCommand().openMemberDetailUI(player, 0);
            }
        }

        // --- [SimplePost 연동] ---
        else if (title.equals("🚩 발송 대상 클랜 선택")) {
            event.setCancelled(true);
        }
    }
}