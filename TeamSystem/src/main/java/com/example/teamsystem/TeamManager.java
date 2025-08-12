package com.example.teamsystem;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class TeamManager {

    private final JavaPlugin plugin;
    private Map<String, Team> teams = new HashMap<>();
    private Map<UUID, String> playerTeams = new HashMap<>();
    private FileConfiguration teamsConfig;
    private File teamsFile;

    public TeamManager(JavaPlugin plugin) {
        this.plugin = plugin;
        
        teamsFile = new File(plugin.getDataFolder(), "teams.yml");
        if (!teamsFile.exists()) {
            try {
                teamsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Failed to create teams.yml: " + e.getMessage());
            }
        }
        
        teamsConfig = YamlConfiguration.loadConfiguration(teamsFile);
        
        loadTeamsFromConfig();
    }

    private void loadTeamsFromConfig() {
        ConfigurationSection teamsSection = teamsConfig.getConfigurationSection("teams");
        if (teamsSection != null) {
            for (String teamName : teamsSection.getKeys(false)) {
                ConfigurationSection teamSection = teamsSection.getConfigurationSection(teamName);
                if (teamSection != null) {
                    Team team = new Team(
                        teamName,
                        teamSection.getString("description", ""),
                        teamSection.getBoolean("pvp", false),
                        teamSection.getString("tag", plugin.getConfig().getString("teams.default-settings.tag-format", "[{name}]").replace("{name}", teamName)),
                        teamSection.getString("tag-color", plugin.getConfig().getString("teams.default-settings.tag-color", "WHITE")),
                        teamSection.getString("icon", plugin.getConfig().getString("teams.default-settings.default-icon", "PLAYER_HEAD")),
                        Team.Rank.valueOf(teamSection.getString("chatRank", "MEMBER"))
                    );
                    
                    ConfigurationSection membersSection = teamSection.getConfigurationSection("members");
                    if (membersSection != null) {
                        for (String uuidStr : membersSection.getKeys(false)) {
                            try {
                                UUID uuid = UUID.fromString(uuidStr);
                                Team.Rank rank = Team.Rank.valueOf(membersSection.getString(uuidStr));
                                team.getMembers().put(uuid, rank);
                                playerTeams.put(uuid, teamName);
                            } catch (IllegalArgumentException e) {
                                plugin.getLogger().warning("Invalid UUID or rank in team " + teamName + ": " + uuidStr);
                            }
                        }
                    }

                    List<String> joinRequestUUIDs = teamSection.getStringList("joinRequests");
                    for (String uuidStr : joinRequestUUIDs) {
                        try {
                            team.getJoinRequests().add(UUID.fromString(uuidStr));
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("Invalid UUID in join requests for team " + teamName + ": " + uuidStr);
                        }
                    }

                    List<String> allies = teamSection.getStringList("allies");
                    team.getAllies().addAll(allies);

                    List<String> pendingAllianceRequests = teamSection.getStringList("pendingAllianceRequests");
                    team.getPendingAllianceRequests().addAll(pendingAllianceRequests);
                    
                    teams.put(teamName, team);
                }
            }
        }
    }

    public void saveTeamsToConfig() {
        teamsConfig.set("teams", null);
        for (Map.Entry<String, Team> entry : teams.entrySet()) {
            String teamName = entry.getKey();
            Team team = entry.getValue();
            
            ConfigurationSection teamSection = teamsConfig.createSection("teams." + teamName);
            teamSection.set("description", team.getDescription());
            teamSection.set("pvp", team.isPvpEnabled());
            teamSection.set("tag", team.getTag());
            teamSection.set("tag-color", team.getTagColor());
            teamSection.set("icon", team.getIcon());
            teamSection.set("chatRank", team.getChatRank().name());
            
            List<String> joinRequestUUIDs = new ArrayList<>();
            for (UUID uuid : team.getJoinRequests()) {
                joinRequestUUIDs.add(uuid.toString());
            }
            teamSection.set("joinRequests", joinRequestUUIDs);
            teamSection.set("allies", team.getAllies());
            teamSection.set("pendingAllianceRequests", team.getPendingAllianceRequests());
            
            ConfigurationSection membersSection = teamSection.createSection("members");
            for (Map.Entry<UUID, Team.Rank> memberEntry : team.getMembers().entrySet()) {
                membersSection.set(memberEntry.getKey().toString(), memberEntry.getValue().name());
            }
        }
        
        try {
            teamsConfig.save(teamsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save teams to config: " + e.getMessage());
        }
    }

    public void createTeam(String name, String description, Player owner) {
        Team team = new Team(
            name,
            description,
            plugin.getConfig().getBoolean("teams.default-settings.pvp"),
            plugin.getConfig().getString("teams.default-settings.tag-format").replace("{name}", name),
            plugin.getConfig().getString("teams.default-settings.tag-color"),
            plugin.getConfig().getString("teams.default-settings.default-icon"),
            Team.Rank.valueOf(plugin.getConfig().getString("teams.default-settings.default-chat-rank", "MEMBER"))
        );
        
        teams.put(name, team);
        playerTeams.put(owner.getUniqueId(), name);
        team.getMembers().put(owner.getUniqueId(), Team.Rank.OWNER);
        updatePlayerDisplayName(owner);
        saveTeamsToConfig();
        owner.playSound(owner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
    }

    public Team getTeam(String name) {
        return teams.get(name);
    }

    public Team getPlayerTeam(Player player) {
        return teams.get(playerTeams.get(player.getUniqueId()));
    }

    public void addPlayerToTeam(OfflinePlayer player, String teamName) {
        if (!teams.containsKey(teamName)) return;

        playerTeams.put(player.getUniqueId(), teamName);
        teams.get(teamName).getMembers().put(player.getUniqueId(), Team.Rank.MEMBER);
        if (player.isOnline()) {
            updatePlayerDisplayName(player.getPlayer());
            player.getPlayer().playSound(player.getPlayer().getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        }
        saveTeamsToConfig();
    }

    public void removePlayerFromTeam(Player player) {
        String teamName = playerTeams.get(player.getUniqueId());
        if (teamName != null) {
            teams.get(teamName).getMembers().remove(player.getUniqueId());
            playerTeams.remove(player.getUniqueId());
            updatePlayerDisplayName(player);
            saveTeamsToConfig();
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
        }
    }

    public void promotePlayer(Player promoter, Player target) {
        Team team = getPlayerTeam(promoter);
        if (team == null || !team.getMembers().containsKey(target.getUniqueId())) return;

        Team.Rank promoterRank = team.getMembers().get(promoter.getUniqueId());
        if (!promoterRank.hasPermission("teamsystem.promote", plugin.getConfig())) {
            promoter.sendMessage(ChatColor.RED + "You don't have permission to promote members.");
            promoter.playSound(promoter.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        Team.Rank currentRank = team.getMembers().get(target.getUniqueId());
        if (currentRank == Team.Rank.PROMOTED) {
            promoter.sendMessage(ChatColor.RED + "That player is already promoted.");
            promoter.playSound(promoter.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        if (currentRank == Team.Rank.OWNER) {
            promoter.sendMessage(ChatColor.RED + "You cannot promote the owner.");
            promoter.playSound(promoter.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        team.getMembers().put(target.getUniqueId(), Team.Rank.PROMOTED);
        saveTeamsToConfig();
        promoter.sendMessage(ChatColor.GREEN + "You have promoted " + target.getName() + ".");
        target.sendMessage(ChatColor.GREEN + "You have been promoted in your team.");
        promoter.playSound(promoter.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
    }

    public void demotePlayer(Player demoter, Player target) {
        Team team = getPlayerTeam(demoter);
        if (team == null || !team.getMembers().containsKey(target.getUniqueId())) return;

        Team.Rank demoterRank = team.getMembers().get(demoter.getUniqueId());
        if (!demoterRank.hasPermission("teamsystem.demote", plugin.getConfig())) {
            demoter.sendMessage(ChatColor.RED + "You don't have permission to demote members.");
            demoter.playSound(demoter.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        Team.Rank currentRank = team.getMembers().get(target.getUniqueId());
        if (currentRank == Team.Rank.MEMBER) {
            demoter.sendMessage(ChatColor.RED + "That player is already the lowest rank.");
            demoter.playSound(demoter.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        if (currentRank == Team.Rank.OWNER) {
            demoter.sendMessage(ChatColor.RED + "You cannot demote the owner.");
            demoter.playSound(demoter.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        team.getMembers().put(target.getUniqueId(), Team.Rank.MEMBER);
        saveTeamsToConfig();
        demoter.sendMessage(ChatColor.GREEN + "You have demoted " + target.getName() + ".");
        target.sendMessage(ChatColor.RED + "You have been demoted in your team.");
        demoter.playSound(demoter.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
    }

    public void kickPlayer(Player kicker, Player target) {
        Team team = getPlayerTeam(kicker);
        if (team == null || !team.getMembers().containsKey(target.getUniqueId())) return;

        if (kicker.getUniqueId().equals(target.getUniqueId())) {
            kicker.sendMessage(ChatColor.RED + "You cannot kick yourself from the team.");
            kicker.playSound(kicker.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        Team.Rank kickerRank = team.getMembers().get(kicker.getUniqueId());
        Team.Rank targetRank = team.getMembers().get(target.getUniqueId());
        
        if (!kickerRank.hasPermission("teamsystem.kick", plugin.getConfig()) || kickerRank.ordinal() >= targetRank.ordinal()) {
            kicker.sendMessage(ChatColor.RED + "You don't have permission to kick that player.");
            kicker.playSound(kicker.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        removePlayerFromTeam(target);
        target.sendMessage(ChatColor.RED + "You have been kicked from the team " + team.getName());
        kicker.sendMessage(ChatColor.GREEN + "You have kicked " + target.getName() + " from the team.");
        kicker.playSound(kicker.getLocation(), Sound.ENTITY_WITHER_HURT, 1.0f, 1.0f);
    }

    public void transferOwnership(Player owner, Player newOwner) {
        Team team = getPlayerTeam(owner);
        if (team == null || !team.getMembers().containsKey(newOwner.getUniqueId())) return;

        if (!team.getMembers().get(owner.getUniqueId()).hasPermission("teamsystem.transfer", plugin.getConfig())) {
            owner.sendMessage(ChatColor.RED + "You don't have permission to transfer ownership.");
            owner.playSound(owner.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        if (owner.getUniqueId().equals(newOwner.getUniqueId())) {
            owner.sendMessage(ChatColor.RED + "You are already the owner.");
            owner.playSound(owner.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        team.getMembers().put(owner.getUniqueId(), Team.Rank.PROMOTED);
        team.getMembers().put(newOwner.getUniqueId(), Team.Rank.OWNER);
        saveTeamsToConfig();

        owner.sendMessage(ChatColor.GREEN + "You have transferred ownership to " + newOwner.getName() + ".");
        newOwner.sendMessage(ChatColor.GOLD + "You are now the owner of the team " + team.getName() + "!");
        owner.playSound(owner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 2.0f);
        newOwner.playSound(newOwner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 2.0f);
    }

    public void setTeamPvp(Player player, boolean enabled) {
        Team team = getPlayerTeam(player);
        if (team != null && team.getMembers().get(player.getUniqueId()).hasPermission("teamsystem.edit.pvp", plugin.getConfig())) {
            team.setPvpEnabled(enabled);
            saveTeamsToConfig();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
        }
    }

    public void reloadConfig() {
        plugin.reloadConfig();
        teamsConfig = YamlConfiguration.loadConfiguration(teamsFile);
        teams.clear();
        playerTeams.clear();
        loadTeamsFromConfig();
    }

    public List<Team> getAllTeams() {
        return new ArrayList<>(teams.values());
    }

    public boolean isNameAvailable(String name) {
        return !teams.containsKey(name) && 
               name.length() >= plugin.getConfig().getInt("teams.default-settings.min-name-length", 3) &&
               name.length() <= plugin.getConfig().getInt("teams.default-settings.max-name-length", 16);
    }

    public void setTeamTag(Player player, String tag) {
        Team team = getPlayerTeam(player);
        if (team != null && team.getMembers().get(player.getUniqueId()).hasPermission("teamsystem.edit.tag", plugin.getConfig())) {
            tag = ChatColor.stripColor(tag);
            if (tag.length() > 10) {
                tag = tag.substring(0, 10);
            }
            team.setTag("[" + tag + "]");
            saveTeamsToConfig();
            updateTeamDisplayNames(team);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
        }
    }

    public void setTeamTagColor(Player player, String color) {
        Team team = getPlayerTeam(player);
        if (team == null || !team.getMembers().get(player.getUniqueId()).hasPermission("teamsystem.edit.color", plugin.getConfig())) {
            player.sendMessage(ChatColor.RED + "You don't have permission to change the team color!");
            return;
        }

        try {
            ChatColor chatColor = ChatColor.valueOf(color.toUpperCase());
            if (!chatColor.isColor()) {
                throw new IllegalArgumentException();
            }
            
            team.setTagColor(chatColor.name());
            saveTeamsToConfig();
            updateTeamDisplayNames(team);
            
            player.sendMessage(ChatColor.GREEN + "Team color updated to " + chatColor + chatColor.name());
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f);
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "Invalid color! Available colors: " +
                Arrays.stream(ChatColor.values())
                    .filter(ChatColor::isColor)
                    .map(c -> c.name().toLowerCase())
                    .collect(Collectors.joining(", ")));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
        }
    }

    public void setTeamIcon(Player player, String icon) {
        Team team = getPlayerTeam(player);
        if (team != null && team.getMembers().get(player.getUniqueId()).hasPermission("teamsystem.edit.icon", plugin.getConfig())) {
            team.setIcon(icon);
            saveTeamsToConfig();
            player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 1.0f, 1.5f);
        }
    }

    public void disbandTeam(Player player) {
        Team team = getPlayerTeam(player);
        if (team != null && team.getMembers().get(player.getUniqueId()).hasPermission("teamsystem.disband", plugin.getConfig())) {
            for (UUID memberId : new HashSet<>(team.getMembers().keySet())) {
                Player member = Bukkit.getPlayer(memberId);
                removePlayerFromTeam(member);
                if (member != null) {
                    member.sendMessage(ChatColor.RED + "Your team has been disbanded!");
                    member.playSound(member.getLocation(), Sound.ENTITY_WITHER_DEATH, 1.0f, 1.0f);
                }
            }
            teams.remove(team.getName());
            saveTeamsToConfig();
            player.sendMessage(ChatColor.GREEN + "Team disbanded successfully.");
            player.playSound(player.getLocation(), Sound.ENTITY_WITHER_DEATH, 1.0f, 1.0f);
        }
    }

    public void updatePlayerDisplayName(Player player) {
        Team team = getPlayerTeam(player);
        if (team != null) {
            String listName = ChatColor.valueOf(team.getTagColor()) + team.getTag() + " " +
                ChatColor.RESET + player.getName();
            player.setDisplayName(listName);
            player.setPlayerListName(listName);
        } else {
            player.setDisplayName(player.getName());
            player.setPlayerListName(player.getName());
        }
    }

    public void updateTeamDisplayNames(Team team) {
        for (UUID memberId : team.getMembers().keySet()) {
            Player member = plugin.getServer().getPlayer(memberId);
            if (member != null) {
                updatePlayerDisplayName(member);
            }
        }
    }

    public void addJoinRequest(Player player, Team team) {
        if (team.getJoinRequests().contains(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You already have a pending request to this team.");
            return;
        }

        team.getJoinRequests().add(player.getUniqueId());
        saveTeamsToConfig();

        team.getMembers().entrySet().stream()
            .filter(entry -> entry.getValue() == Team.Rank.OWNER)
            .findFirst()
            .ifPresent(ownerEntry -> {
                Player owner = Bukkit.getPlayer(ownerEntry.getKey());
                if (owner != null) {
                    owner.sendMessage(ChatColor.GOLD + player.getName() + " wants to join your team!");
                    owner.playSound(owner.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
                }
            });
    }

    public void acceptJoinRequest(Player owner, OfflinePlayer target, Team team) {
        if (team.getMembers().get(owner.getUniqueId()) != Team.Rank.OWNER) {
            owner.sendMessage(ChatColor.RED + "Only the team owner can accept join requests!");
            return;
        }

        if (!team.getJoinRequests().contains(target.getUniqueId())) {
            owner.sendMessage(ChatColor.RED + "This player hasn't requested to join your team.");
            return;
        }

        team.getJoinRequests().remove(target.getUniqueId());
        addPlayerToTeam(target, team.getName());

        if (target.isOnline()) {
            target.getPlayer().sendMessage(ChatColor.GREEN + "Your request to join " + team.getName() + " has been accepted!");
        }
        owner.sendMessage(ChatColor.GREEN + "You've accepted " + target.getName() + " into your team.");
        
        saveTeamsToConfig();
    }

    public void denyJoinRequest(Player owner, OfflinePlayer target, Team team) {
        if (team.getMembers().get(owner.getUniqueId()) != Team.Rank.OWNER) {
            owner.sendMessage(ChatColor.RED + "Only the team owner can deny join requests!");
            return;
        }

        if (!team.getJoinRequests().contains(target.getUniqueId())) {
            owner.sendMessage(ChatColor.RED + "This player hasn't requested to join your team.");
            return;
        }

        team.getJoinRequests().remove(target.getUniqueId());
        if (target.isOnline()) {
            target.getPlayer().sendMessage(ChatColor.RED + "Your request to join " + team.getName() + " was denied.");
        }
        owner.sendMessage(ChatColor.RED + "You've denied " + target.getName() + "'s join request.");
        
        saveTeamsToConfig();
    }

    public void setTeamChatRank(Player player, Team.Rank rank) {
        Team team = getPlayerTeam(player);
        if (team != null && team.getMembers().get(player.getUniqueId()).hasPermission("teamsystem.edit.chat", plugin.getConfig())) {
            team.setChatRank(rank);
            saveTeamsToConfig();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
        }
    }

    public void renameTeam(Player player, String newName) {
        if (!plugin.getConfig().getBoolean("features.team-rename.enabled", false)) {
            player.sendMessage(ChatColor.RED + "Team renaming is currently disabled.");
            return;
        }

        Team team = getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return;
        }

        if (team.getMembers().get(player.getUniqueId()) != Team.Rank.OWNER) {
            player.sendMessage(ChatColor.RED + "Only the team owner can rename the team.");
            return;
        }

        if (!isNameAvailable(newName)) {
            player.sendMessage(ChatColor.RED + "That team name is unavailable or invalid.");
            return;
        }

        String oldName = team.getName();

        team.setName(newName);
        team.setTag(plugin.getConfig().getString("teams.default-settings.tag-format").replace("{name}", newName));

        teams.remove(oldName);
        teams.put(newName, team);

        for (UUID memberId : team.getMembers().keySet()) {
            playerTeams.put(memberId, newName);
        }

        for (Team otherTeam : teams.values()) {
            if (otherTeam.getAllies().contains(oldName)) {
                otherTeam.getAllies().remove(oldName);
                otherTeam.getAllies().add(newName);
            }
            if (otherTeam.getPendingAllianceRequests().contains(oldName)) {
                otherTeam.getPendingAllianceRequests().remove(oldName);
                otherTeam.getPendingAllianceRequests().add(newName);
            }
        }

        saveTeamsToConfig();

        updateTeamDisplayNames(team);

        for (UUID memberId : team.getMembers().keySet()) {
            OfflinePlayer member = Bukkit.getOfflinePlayer(memberId);
            if (member.isOnline()) {
                member.getPlayer().sendMessage(ChatColor.GOLD + "The team has been renamed to " + newName + "!");
            }
        }
    }

    public void requestAlliance(Player player, String targetTeamName) {
        Team sourceTeam = getPlayerTeam(player);
        if (sourceTeam == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return;
        }

        if (sourceTeam.getMembers().get(player.getUniqueId()) != Team.Rank.OWNER) {
            player.sendMessage(ChatColor.RED + "Only the team owner can manage alliances.");
            return;
        }

        Team targetTeam = getTeam(targetTeamName);
        if (targetTeam == null) {
            player.sendMessage(ChatColor.RED + "That team does not exist.");
            return;
        }

        if (sourceTeam.getName().equalsIgnoreCase(targetTeam.getName())) {
            player.sendMessage(ChatColor.RED + "You cannot ally with your own team.");
            return;
        }

        if (sourceTeam.getAllies().contains(targetTeam.getName())) {
            player.sendMessage(ChatColor.RED + "You are already allied with that team.");
            return;
        }

        if (targetTeam.getPendingAllianceRequests().contains(sourceTeam.getName())) {
            player.sendMessage(ChatColor.RED + "You have already sent an alliance request to that team.");
            return;
        }

        int maxAllies = plugin.getConfig().getInt("features.alliances.max-allies", 3);
        if (sourceTeam.getAllies().size() >= maxAllies) {
            player.sendMessage(ChatColor.RED + "Your team has reached the maximum number of allies.");
            return;
        }
        if (targetTeam.getAllies().size() >= maxAllies) {
            player.sendMessage(ChatColor.RED + "The target team has reached the maximum number of allies.");
            return;
        }

        targetTeam.getPendingAllianceRequests().add(sourceTeam.getName());
        saveTeamsToConfig();

        player.sendMessage(ChatColor.GREEN + "Alliance request sent to " + targetTeam.getName() + ".");
        for (UUID memberId : targetTeam.getMembers().keySet()) {
            if (targetTeam.getMembers().get(memberId) == Team.Rank.OWNER) {
                OfflinePlayer owner = Bukkit.getOfflinePlayer(memberId);
                if (owner.isOnline()) {
                    owner.getPlayer().sendMessage(ChatColor.GOLD + sourceTeam.getName() + " has sent you an alliance request. Use /team ally accept " + sourceTeam.getName());
                }
            }
        }
    }

    public void acceptAlliance(Player player, String requestingTeamName) {
        Team targetTeam = getPlayerTeam(player);
        if (targetTeam == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return;
        }

        if (targetTeam.getMembers().get(player.getUniqueId()) != Team.Rank.OWNER) {
            player.sendMessage(ChatColor.RED + "Only the team owner can manage alliances.");
            return;
        }

        if (!targetTeam.getPendingAllianceRequests().contains(requestingTeamName)) {
            player.sendMessage(ChatColor.RED + "You do not have an alliance request from that team.");
            return;
        }

        Team sourceTeam = getTeam(requestingTeamName);
        if (sourceTeam == null) {
            player.sendMessage(ChatColor.RED + "That team no longer exists.");
            targetTeam.getPendingAllianceRequests().remove(requestingTeamName);
            saveTeamsToConfig();
            return;
        }

        targetTeam.getPendingAllianceRequests().remove(sourceTeam.getName());
        targetTeam.getAllies().add(sourceTeam.getName());
        sourceTeam.getAllies().add(targetTeam.getName());
        saveTeamsToConfig();

        player.sendMessage(ChatColor.GREEN + "You are now allied with " + sourceTeam.getName() + ".");
        for (UUID memberId : sourceTeam.getMembers().keySet()) {
             if (sourceTeam.getMembers().get(memberId) == Team.Rank.OWNER) {
                OfflinePlayer owner = Bukkit.getOfflinePlayer(memberId);
                if (owner.isOnline()) {
                    owner.getPlayer().sendMessage(ChatColor.GOLD + targetTeam.getName() + " has accepted your alliance request!");
                }
            }
        }
    }

    public void denyAlliance(Player player, String requestingTeamName) {
        Team targetTeam = getPlayerTeam(player);
        if (targetTeam == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return;
        }

        if (targetTeam.getMembers().get(player.getUniqueId()) != Team.Rank.OWNER) {
            player.sendMessage(ChatColor.RED + "Only the team owner can manage alliances.");
            return;
        }

        if (!targetTeam.getPendingAllianceRequests().contains(requestingTeamName)) {
            player.sendMessage(ChatColor.RED + "You do not have an alliance request from that team.");
            return;
        }

        Team sourceTeam = getTeam(requestingTeamName);

        targetTeam.getPendingAllianceRequests().remove(requestingTeamName);
        saveTeamsToConfig();

        player.sendMessage(ChatColor.YELLOW + "You have denied the alliance request from " + requestingTeamName + ".");

        if (sourceTeam != null) {
            for (UUID memberId : sourceTeam.getMembers().keySet()) {
                 if (sourceTeam.getMembers().get(memberId) == Team.Rank.OWNER) {
                    OfflinePlayer owner = Bukkit.getOfflinePlayer(memberId);
                    if (owner.isOnline()) {
                        owner.getPlayer().sendMessage(ChatColor.RED + targetTeam.getName() + " has denied your alliance request.");
                    }
                }
            }
        }
    }

    public void removeAlliance(Player player, String alliedTeamName) {
        Team sourceTeam = getPlayerTeam(player);
        if (sourceTeam == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return;
        }

        if (sourceTeam.getMembers().get(player.getUniqueId()) != Team.Rank.OWNER) {
            player.sendMessage(ChatColor.RED + "Only the team owner can manage alliances.");
            return;
        }

        if (!sourceTeam.getAllies().contains(alliedTeamName)) {
            player.sendMessage(ChatColor.RED + "You are not allied with that team.");
            return;
        }

        Team targetTeam = getTeam(alliedTeamName);

        sourceTeam.getAllies().remove(alliedTeamName);
        if (targetTeam != null) {
            targetTeam.getAllies().remove(sourceTeam.getName());
        }
        saveTeamsToConfig();

        player.sendMessage(ChatColor.YELLOW + "You have broken your alliance with " + alliedTeamName + ".");

        if (targetTeam != null) {
            for (UUID memberId : targetTeam.getMembers().keySet()) {
                if (targetTeam.getMembers().get(memberId) == Team.Rank.OWNER) {
                    OfflinePlayer owner = Bukkit.getOfflinePlayer(memberId);
                    if (owner.isOnline()) {
                        owner.getPlayer().sendMessage(ChatColor.RED + sourceTeam.getName() + " has broken their alliance with you.");
                    }
                }
            }
        }
    }

    public void listAllies(Player player) {
        Team team = getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return;
        }

        if (team.getAllies().isEmpty()) {
            player.sendMessage(ChatColor.GOLD + "Your team has no allies.");
        } else {
            player.sendMessage(ChatColor.GOLD + "Your allies: " + String.join(", ", team.getAllies()));
        }
    }
}
