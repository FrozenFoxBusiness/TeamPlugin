package com.example.teamsystem;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeamListener implements Listener {

    private final TeamSystem plugin;
    private final Map<UUID, String> pendingTagEdits = new HashMap<>();

    public TeamListener(TeamSystem plugin) {
        this.plugin = plugin;
    }

    public Map<UUID, String> getPendingTagEdits() {
        return pendingTagEdits;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getTeamManager().updatePlayerDisplayName(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        String title = event.getView().getTitle();
        
        if (isNoTeamGUI(title)) {
            event.setCancelled(true);
            if (event.getClickedInventory() != null && event.getClickedInventory().getType() != InventoryType.PLAYER) {
                handleNoTeamMenuClick(event, player);
            }
            return;
        }

        if (isTeamGUI(title) || isMembersGUI(title) || isSettingsGUI(title) ||
                title.equals(ChatColor.BLUE + "Select Team Icon") || title.startsWith(ChatColor.BLUE + "Icons: ") || title.equals("Confirm Disband") ||
                title.equals("Join Requests") || title.equals("Select Tag Color") || title.equals("Chat Permissions")) {
            event.setCancelled(true);
            
            if (event.getClickedInventory() == null || 
                event.getClickedInventory().getType() == InventoryType.PLAYER) {
                return;
            }

            handleGUIClick(event, player, title);
        }
    }

    private boolean isNoTeamGUI(String title) {
        String expectedTitle = ChatColor.translateAlternateColorCodes('&', 
            plugin.getConfig().getString("ui.no-team-menu.title", "Team System"));
        return title.equals(expectedTitle);
    }

    private void handleNoTeamMenuClick(InventoryClickEvent event, Player player) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || !clickedItem.hasItemMeta()) return;

        String displayName = clickedItem.getItemMeta().getDisplayName();
        if (displayName == null) return;

        String strippedName = ChatColor.stripColor(displayName);
        
        if (clickedItem.getType() == Material.valueOf(plugin.getConfig().getString("ui.no-team-menu.items.create.material", "EMERALD"))) {
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "To create a team, type: /team create <name> [description]");
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        
        Team team = plugin.getTeamManager().getTeam(strippedName);
        if (team != null) {
            plugin.getTeamManager().addJoinRequest(player, team);
            player.closeInventory();
            player.sendMessage(ChatColor.GREEN + "Your request to join " + team.getName() + " has been sent.");
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
        }
    }

    private boolean isTeamGUI(String title) {
        String rawTitle = plugin.getConfig().getString("ui.team-menu.title", "Team Management");
        int placeholderIndex = rawTitle.indexOf('{');
        String baseTitle = placeholderIndex != -1 ? rawTitle.substring(0, placeholderIndex) : rawTitle;
        String expectedTitle = ChatColor.translateAlternateColorCodes('&', baseTitle);
        return title.startsWith(expectedTitle);
    }

    private boolean isMembersGUI(String title) {
        String rawTitle = plugin.getConfig().getString("ui.members-menu.title", "Team Members");
        int placeholderIndex = rawTitle.indexOf('{');
        String baseTitle = placeholderIndex != -1 ? rawTitle.substring(0, placeholderIndex) : rawTitle;
        String expectedTitle = ChatColor.translateAlternateColorCodes('&', baseTitle);
        return title.startsWith(expectedTitle);
    }

    private boolean isSettingsGUI(String title) {
        String rawTitle = plugin.getConfig().getString("ui.settings-menu.title", "Team Settings");
        int placeholderIndex = rawTitle.indexOf('{');
        String baseTitle = placeholderIndex != -1 ? rawTitle.substring(0, placeholderIndex) : rawTitle;
        String expectedTitle = ChatColor.translateAlternateColorCodes('&', baseTitle);
        return title.startsWith(expectedTitle);
    }

    private void handleGUIClick(InventoryClickEvent event, Player player, String title) {
        try {
            Team team = plugin.getTeamManager().getPlayerTeam(player);
            if (team == null && !isNoTeamGUI(title)) return;

            if (event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.ARROW) {
                if (isMembersGUI(title) || isSettingsGUI(title) || title.equals("Join Requests")) {
                    plugin.getTeamGUI().openTeamMenu(player);
                } else if (title.startsWith(ChatColor.BLUE + "Icons: ")) {
                    plugin.getTeamGUI().openIconSelectionMenu(player, team);
                } else if (title.equals(ChatColor.BLUE + "Select Team Icon") || title.equals("Select Tag Color") || title.equals("Chat Permissions")) {
                    plugin.getTeamGUI().openSettingsMenu(player, team);
                }
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                return;
            }

            if (isTeamGUI(title)) {
                handleTeamMenuClick(event, player, team);
            } else if (isMembersGUI(title)) {
                handleMembersMenuClick(event, player, team);
            } else if (isSettingsGUI(title)) {
                handleSettingsMenuClick(event, player, team);
            } else if (title.equals(ChatColor.BLUE + "Select Team Icon")) {
                handleIconCategorySelectionClick(event, player, team);
            } else if (title.startsWith(ChatColor.BLUE + "Icons: ")) {
                handleIconSelectionClick(event, player, team);
            } else if (title.equals("Confirm Disband")) {
                handleDisbandConfirmClick(event, player, team);
            } else if (title.equals("Join Requests")) {
                handleJoinRequestsMenuClick(event, player, team);
            } else if (title.equals("Select Tag Color")) {
                handleColorSelectionMenuClick(event, player, team);
            } else if (title.equals("Chat Permissions")) {
                handleChatPermissionsMenuClick(event, player, team);
            }
        } catch (Exception e) {
            player.sendMessage(ChatColor.RED + "An error occurred. Please try again.");
            plugin.getLogger().severe("Error handling GUI click: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleTeamMenuClick(InventoryClickEvent event, Player player, Team team) {
        int slot = event.getSlot();
        
        if (slot == plugin.getConfig().getInt("ui.team-menu.items.members.slot", 11)) {
            plugin.getTeamGUI().openMembersMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        } 
        else if (slot == plugin.getConfig().getInt("ui.team-menu.items.settings.slot", 15)) {
            plugin.getTeamGUI().openSettingsMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        } else if (slot == plugin.getConfig().getInt("ui.team-menu.items.join-requests.slot", 13)) {
            plugin.getTeamGUI().openJoinRequestsMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        }
    }

    private void handleMembersMenuClick(InventoryClickEvent event, Player player, Team team) {
        if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) {
            return;
        }

        String displayName = event.getCurrentItem().getItemMeta().getDisplayName();
        if (displayName == null) {
            return;
        }

        String playerName = ChatColor.stripColor(displayName).replace("[Online] ", "").replace("[Offline] ", "");
        Player target = plugin.getServer().getPlayer(playerName);
        if (target == null) {
            return;
        }

        if (event.getClick() == ClickType.LEFT) {
            plugin.getTeamManager().promotePlayer(player, target);
        } else if (event.getClick() == ClickType.RIGHT) {
            plugin.getTeamManager().kickPlayer(player, target);
        } else if (event.getClick() == ClickType.SHIFT_RIGHT) {
            plugin.getTeamManager().demotePlayer(player, target);
        }
        plugin.getTeamGUI().openMembersMenu(player, team);
    }

    private void handleSettingsMenuClick(InventoryClickEvent event, Player player, Team team) {
        int slot = event.getSlot();
        
        if (slot == 10) {
            plugin.getTeamManager().setTeamPvp(player, !team.isPvpEnabled());
            plugin.getTeamGUI().openSettingsMenu(player, team);
        } else if (slot == 12) {
            player.closeInventory();
            pendingTagEdits.put(player.getUniqueId(), team.getName());
            player.sendMessage(ChatColor.YELLOW + "Type your new team tag in chat or 'cancel' to abort.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HARP, 1.0f, 1.0f);
        } else if (slot == 14) {
            plugin.getTeamGUI().openColorSelectionMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        } else if (slot == 16) {
            plugin.getTeamGUI().openIconSelectionMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        } else if (slot == 18) {
            plugin.getTeamGUI().openChatPermissionsMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        } else if (slot == event.getInventory().getSize() - 1) {
            plugin.getTeamGUI().openDisbandConfirmMenu(player, team);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 0.5f);
        }
    }

    private void handleIconCategorySelectionClick(InventoryClickEvent event, Player player, Team team) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem != null && clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasLore()) {
            String category = ChatColor.stripColor(clickedItem.getItemMeta().getLore().get(1).split(": ")[1]);
            plugin.getTeamGUI().openIconCategoryMenu(player, team, category);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        }
    }

    private void handleIconSelectionClick(InventoryClickEvent event, Player player, Team team) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem != null && clickedItem.getType() != Material.AIR) {
            plugin.getTeamManager().setTeamIcon(player, clickedItem.getType().name());
            plugin.getTeamGUI().openSettingsMenu(player, team);
        }
    }

    private void handleDisbandConfirmClick(InventoryClickEvent event, Player player, Team team) {
        if (event.getSlot() == 11) {
            plugin.getTeamManager().disbandTeam(player);
            player.closeInventory();
        } else if (event.getSlot() == 15) {
            plugin.getTeamGUI().openSettingsMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        }
    }

    private void handleJoinRequestsMenuClick(InventoryClickEvent event, Player player, Team team) {
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.PLAYER_HEAD || !event.getCurrentItem().hasItemMeta()) {
            return;
        }

        SkullMeta skullMeta = (SkullMeta) event.getCurrentItem().getItemMeta();
        OfflinePlayer target = skullMeta.getOwningPlayer();

        if (target == null) {
            player.sendMessage(ChatColor.RED + "Could not process join request for this player.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        if (event.getClick() == ClickType.LEFT) {
            plugin.getTeamManager().acceptJoinRequest(player, target, team);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
        } else if (event.getClick() == ClickType.RIGHT) {
            plugin.getTeamManager().denyJoinRequest(player, target, team);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
        }

        plugin.getTeamGUI().openJoinRequestsMenu(player, team);
    }

    private void handleChatPermissionsMenuClick(InventoryClickEvent event, Player player, Team team) {
        if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) {
            return;
        }

        String displayName = event.getCurrentItem().getItemMeta().getDisplayName();
        if (displayName == null) {
            return;
        }

        String rankName = ChatColor.stripColor(displayName).toUpperCase();
        try {
            Team.Rank rank = Team.Rank.valueOf(rankName);
            plugin.getTeamManager().setTeamChatRank(player, rank);
            plugin.getTeamGUI().openChatPermissionsMenu(player, team);
        } catch (IllegalArgumentException e) {
        }
    }
    
    private void handleColorSelectionMenuClick(InventoryClickEvent event, Player player, Team team) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || !clickedItem.hasItemMeta()) return;

        String displayName = clickedItem.getItemMeta().getDisplayName();
        if (displayName == null) return;

        String colorName = ChatColor.stripColor(displayName).trim();
        
        try {
            ChatColor color = ChatColor.valueOf(colorName);
            plugin.getTeamManager().setTeamTagColor(player, color.name());
            plugin.getTeamGUI().openSettingsMenu(player, team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "Invalid color selected!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
        }
}

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getDamager() instanceof Player)) {
            return;
        }

        Player victim = (Player) event.getEntity();
        Player attacker = (Player) event.getDamager();

        Team victimTeam = plugin.getTeamManager().getPlayerTeam(victim);
        Team attackerTeam = plugin.getTeamManager().getPlayerTeam(attacker);

        if (victimTeam != null && attackerTeam != null) {
            if (victimTeam.equals(attackerTeam) && !victimTeam.isPvpEnabled()) {
                event.setCancelled(true);
                attacker.sendMessage(ChatColor.RED + "You can't attack your own team members!");
                return;
            }

            if (!victimTeam.equals(attackerTeam) &&
                    plugin.getConfig().getBoolean("features.alliances.prevent-friendly-fire", true) &&
                    attackerTeam.getAllies().contains(victimTeam.getName())) {
                event.setCancelled(true);
                attacker.sendMessage(ChatColor.RED + "You can't attack an allied team member!");
            }
        }
    }

    
}