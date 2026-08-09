package org.ggunoboclan.clan.commands;

import org.ggunoboclan.clan.Ggunoboclan;
import org.ggunoboclan.clan.data.Clan;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.*;

public class ClanCommand implements CommandExecutor, TabCompleter {
    private final Ggunoboclan plugin;
    private final Map<UUID, String> inviteRequests = new HashMap<>();

    public ClanCommand(Ggunoboclan plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("플레이어만 사용할 수 있는 명령어입니다.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toUpperCase()) {
            case "생성" -> createClan(player, args);
            case "삭제" -> deleteClan(player);
            case "홈설정", "스폰설정" -> setSpawn(player);
            case "홈", "스폰이동" -> teleportSpawn(player);
            case "초대" -> inviteMember(player, args);
            case "수락" -> acceptInvite(player);
            case "방출" -> kickMember(player, args);
            case "관리", "설정" -> openClanUI(player);
            case "PVP" -> togglePvp(player);
            case "공지" -> setNotice(player, args);
            case "부방장임명" -> promoteSub(player, args);
            case "부방장해임" -> demoteSub(player, args);
            case "리로드" -> reloadPlugin(player);
            default -> sendHelp(player);
        }

        return true;
    }

    private void promoteSub(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c[!] 사용법: /클랜 부방장임명 [닉네임]");
            return;
        }
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || !clan.getLeader().equals(player.getUniqueId())) {
            player.sendMessage("§c[!] 클랜 리더만 부방장을 임명할 수 있습니다.");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage("§c[!] 해당 플레이어가 온라인이 아닙니다.");
            return;
        }
        if (!clan.getMembers().contains(target.getUniqueId())) {
            player.sendMessage("§c[!] 클랜원만 부방장으로 임명할 수 있습니다.");
            return;
        }

        plugin.getClanManager().promoteSubLeader(clan.getName(), target.getUniqueId());
        player.sendMessage("§a[!] " + target.getName() + "님을 부방장으로 임명했습니다.");
        target.sendMessage("§a[!] " + clan.getName() + " 클랜의 부방장이 되었습니다!");
    }

    private void demoteSub(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c[!] 사용법: /클랜 부방장해임 [닉네임]");
            return;
        }
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || !clan.getLeader().equals(player.getUniqueId())) {
            player.sendMessage("§c[!] 클랜 리더만 부방장을 해임할 수 있습니다.");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);

        plugin.getClanManager().demoteSubLeader(clan.getName(), target.getUniqueId());
        player.sendMessage("§e[!] " + target.getName() + "님을 부방장에서 해임했습니다.");
    }

    private void reloadPlugin(Player player) {
        if (!player.isOp()) {
            player.sendMessage("§c[!] 이 명령어를 사용할 권한이 없습니다.");
            return;
        }
        plugin.reloadConfig();
        plugin.getClanManager().loadClans();
        player.sendMessage("§a[!] 클랜 플러그인 설정 및 데이터를 성공적으로 리로드했습니다.");
    }

    private void createClan(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c[!] 사용법: /클랜 생성 [이름]");
            return;
        }
        if (plugin.getClanManager().getClanByPlayer(player.getUniqueId()) != null) {
            player.sendMessage("§c[!] 이미 클랜에 가입되어 있습니다.");
            return;
        }
        String clanName = args[1];
        if (plugin.getClanManager().exists(clanName)) {
            player.sendMessage("§c[!] 이미 존재하는 클랜 이름입니다.");
            return;
        }
        plugin.getClanManager().createClan(clanName, player);
        player.sendMessage("§a[!] '" + clanName + "' 클랜이 생성되었습니다!");
    }

    private void deleteClan(Player player) {
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || !clan.getLeader().equals(player.getUniqueId())) {
            player.sendMessage("§c[!] 클랜 리더만 삭제할 수 있습니다.");
            return;
        }
        plugin.getClanManager().deleteClan(clan.getName());
        player.sendMessage("§e[!] 클랜이 해체되었습니다.");
    }

    private void inviteMember(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c[!] 사용법: /클랜 초대 [닉네임]");
            return;
        }
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || (!clan.getLeader().equals(player.getUniqueId()) && !clan.isSubLeader(player.getUniqueId()))) {
            player.sendMessage("§c[!] 관리 권한이 없습니다.");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage("§c[!] 해당 플레이어가 온라인이 아닙니다.");
            return;
        }
        if (plugin.getClanManager().getClanByPlayer(target.getUniqueId()) != null) {
            player.sendMessage("§c[!] 이미 클랜에 가입된 플레이어입니다.");
            return;
        }

        inviteRequests.put(target.getUniqueId(), clan.getName());
        player.sendMessage("§b[!] §f" + target.getName() + "님에게 초대를 보냈습니다.");

        target.sendMessage(Component.text("\n§b[!] §f" + clan.getName() + " 클랜에서 초대가 왔습니다."));
        Component acceptButton = Component.text("§a§l[ 여기를 클릭하여 수락 ]")
                .clickEvent(ClickEvent.runCommand("/클랜 수락"))
                .hoverEvent(HoverEvent.showText(Component.text("§7클릭하면 클랜에 가입합니다.")));
        target.sendMessage(acceptButton.append(Component.text("\n")));
    }

    private void acceptInvite(Player player) {
        if (plugin.getClanManager().getClanByPlayer(player.getUniqueId()) != null) {
            player.sendMessage("§c[!] 이미 가입된 클랜이 있습니다.");
            return;
        }
        if (!inviteRequests.containsKey(player.getUniqueId())) {
            player.sendMessage("§c[!] 받은 초대가 없거나 이미 만료되었습니다.");
            return;
        }
        String clanName = inviteRequests.remove(player.getUniqueId());
        plugin.getClanManager().addMember(clanName, player.getUniqueId());
        player.sendMessage("§a[!] " + clanName + " 클랜에 가입되었습니다!");
    }

    private void kickMember(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c[!] 사용법: /클랜 방출 [닉네임]");
            return;
        }
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || (!clan.getLeader().equals(player.getUniqueId()) && !clan.isSubLeader(player.getUniqueId()))) {
            player.sendMessage("§c[!] 관리 권한이 없습니다.");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("§c[!] 자기 자신은 방출할 수 없습니다.");
            return;
        }

        if (clan.getMembers().contains(target.getUniqueId())) {
            plugin.getClanManager().removeMember(clan.getName(), target.getUniqueId());
            player.sendMessage("§e[!] " + target.getName() + "님을 방출했습니다.");
        } else {
            player.sendMessage("§c[!] 해당 유저는 클랜원이 아닙니다.");
        }
    }

    public void openClanUI(Player player) {
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null) return;

        Inventory gui = Bukkit.createInventory(null, 27, Component.text("🛡️ 클랜 설정: " + clan.getName()));
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        for (int i = 0; i < 27; i++) gui.setItem(i, pane);

        gui.setItem(13, createItem(Material.PLAYER_HEAD, "§e👥 클랜원 관리"));

        String pvpStatus = clan.isPvpEnabled() ? "§a§lON" : "§c§lOFF";
        ItemStack pvpItem = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta pMeta = pvpItem.getItemMeta();
        if (pMeta != null) {
            pMeta.displayName(Component.text("§f⚔️ 팀킬 허용: " + pvpStatus));
            pMeta.lore(List.of(Component.text("§7클릭 시 상태를 변경합니다.")));
            pMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

            // 1.21 Glint Override 적용
            pMeta.setEnchantmentGlintOverride(clan.isPvpEnabled());

            pvpItem.setItemMeta(pMeta);
        }
        gui.setItem(10, pvpItem);

        gui.setItem(11, createItem(Material.ENDER_PEARL, "§a📍 스폰 설정"));
        gui.setItem(15, createItem(Material.PAPER, "§b📜 공지 설정 (채팅창 입력)"));
        gui.setItem(16, createItem(Material.TNT, "§c🧨 클랜 해체"));

        player.openInventory(gui);
    }

    public void openMemberDetailUI(Player player, int page) {
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null) return;

        Inventory detailGui = Bukkit.createInventory(null, 54, Component.text("👥 클랜원 목록 (" + (page + 1) + "페이지)"));
        List<UUID> members = new ArrayList<>(clan.getMembers());

        int start = page * 45;
        int end = Math.min(start + 45, members.size());

        for (int i = start; i < end; i++) {
            detailGui.setItem(i - start, createMemberHead(clan, Bukkit.getOfflinePlayer(members.get(i))));
        }

        ItemStack bottom = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 45; i < 54; i++) detailGui.setItem(i, bottom);

        detailGui.setItem(49, createItem(Material.BARRIER, "§c[ 뒤로가기 ]"));
        if (page > 0) detailGui.setItem(45, createItem(Material.ARROW, "§e[ 이전 페이지 ]"));
        if (end < members.size()) detailGui.setItem(53, createItem(Material.ARROW, "§e[ 다음 페이지 ]"));

        player.openInventory(detailGui);
    }

    private ItemStack createMemberHead(Clan clan, OfflinePlayer member) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) return head;

        boolean isOnline = member.isOnline();
        boolean isLeader = clan.getLeader().equals(member.getUniqueId());
        boolean isSub = clan.isSubLeader(member.getUniqueId());

        NamedTextColor color = isLeader ? NamedTextColor.YELLOW : (isSub ? NamedTextColor.GOLD : (isOnline ? NamedTextColor.GREEN : NamedTextColor.RED));
        meta.setOwningPlayer(member);
        meta.displayName(Component.text(member.getName() != null ? member.getName() : "Unknown", color));

        String rank = isLeader ? "§e[ 리더 ]" : (isSub ? "§6[ 부방장 ]" : "§7[ 멤버 ]");

        List<Component> lore = new ArrayList<>();
        lore.add(Component.text(isOnline ? "§a● 온라인" : "§c○ 오프라인"));
        lore.add(Component.text(rank));

        Player viewer = Bukkit.getPlayer(clan.getLeader());
        if (viewer != null && viewer.isOnline() && !member.getUniqueId().equals(clan.getLeader())) {
            lore.add(Component.text(""));
            lore.add(Component.text("§e[좌클릭] §f부방장 임명/해임"));
            lore.add(Component.text("§c[우클릭] §f클랜 방출"));
        }

        meta.lore(lore);
        head.setItemMeta(meta);
        return head;
    }

    private void togglePvp(Player player) {
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || !clan.getLeader().equals(player.getUniqueId())) {
            player.sendMessage("§c[!] 리더만 PVP 설정을 변경할 수 있습니다.");
            return;
        }
        clan.setPvpEnabled(!clan.isPvpEnabled());
        plugin.getClanManager().saveAll();
        player.sendMessage("§b[!] 클랜 PVP가 " + (clan.isPvpEnabled() ? "§a허용" : "§c차단") + " §b되었습니다.");
        openClanUI(player);
    }

    private void setNotice(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c[!] 사용법: /클랜 공지 [내용]");
            return;
        }
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || (!clan.getLeader().equals(player.getUniqueId()) && !clan.isSubLeader(player.getUniqueId()))) return;

        String notice = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        clan.setNotice(notice);
        plugin.getClanManager().saveAll();
        player.sendMessage("§a[!] 클랜 공지가 변경되었습니다.");
    }

    private void setSpawn(Player player) {
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || !clan.getLeader().equals(player.getUniqueId())) return;
        clan.setSpawn(player.getLocation());
        plugin.getClanManager().saveAll();
        player.sendMessage("§a[!] 클랜 홈 지점이 설정되었습니다.");
    }

    private void teleportSpawn(Player player) {
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null || clan.getSpawn() == null) {
            player.sendMessage("§c[!] 클랜 홈이 설정되어 있지 않습니다.");
            return;
        }
        player.teleport(clan.getSpawn());
        player.sendMessage("§a[!] 클랜 홈으로 이동했습니다.");
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> list = new ArrayList<>(List.of("생성", "삭제", "관리", "설정", "초대", "수락", "방출", "PVP", "공지", "홈", "홈설정", "스폰설정", "스폰이동", "부방장임명", "부방장해임"));
            if (sender.isOp()) list.add("리로드");
            return list;
        }
        return Collections.emptyList();
    }

    private ItemStack createItem(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name, NamedTextColor.WHITE));
            item.setItemMeta(meta);
        }
        return item;
    }

    private void sendHelp(Player player) {
        player.sendMessage("§f------ §b[ 클랜 명령어 ] §f------");
        player.sendMessage("§e/클랜 생성 [이름] / 삭제 / 초대 [닉네임]");
        player.sendMessage("§e/클랜 수락 / 방출 [닉네임] / 관리(설정)");
        player.sendMessage("§e/클랜 PVP / 공지 [내용] / 홈 / 홈설정");
        player.sendMessage("§e/클랜 부방장임명 [닉네임] / 부방장해임 [닉네임]");
    }

    public void openKickConfirmUI(Player player, OfflinePlayer target) {
        Inventory gui = Bukkit.createInventory(null, 27, Component.text("⚠ 방출 확인: " + target.getName()));
        ItemStack redPane = createItem(Material.RED_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 27; i++) gui.setItem(i, redPane);

        ItemStack confirm = new ItemStack(Material.TNT);
        ItemMeta cMeta = confirm.getItemMeta();
        cMeta.displayName(Component.text("§c§l[ 방출 확정 ]"));
        confirm.setItemMeta(cMeta);

        ItemStack cancel = new ItemStack(Material.OAK_DOOR);
        ItemMeta canMeta = cancel.getItemMeta();
        canMeta.displayName(Component.text("§a§l[ 취소하고 돌아가기 ]"));
        cancel.setItemMeta(canMeta);

        gui.setItem(11, confirm);
        gui.setItem(15, cancel);
        player.openInventory(gui);
    }
}