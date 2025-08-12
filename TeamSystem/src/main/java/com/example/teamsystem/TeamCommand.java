package com.example.teamsystem;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class TeamCommand implements CommandExecutor, TabCompleter {

    private final TeamSystem plugin;

    public TeamCommand(TeamSystem plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (!(sender instanceof Player)) {
            return completions;
        }

        Player player = (Player) sender;

        if (args.length == 1) {
            List<String> commands = new ArrayList<>(Arrays.asList(
                    "create", "invite", "accept", "leave",
                    "promote", "demote", "kick", "pvp", "tag",
                    "disband", "transfer", "help", "msg", "rename", "ally"
            ));
            
            completions = commands.stream()
                .filter(cmd -> cmd.startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        } 
        else {
            switch (args[0].toLowerCase()) {
                case "invite":
                case "promote":
                case "demote":
                case "kick":
                case "transfer":
                    if (args.length == 2) {
                        Team team = plugin.getTeamManager().getPlayerTeam(player);
                        if (team != null) {
                            if (args[0].equalsIgnoreCase("invite")) {
                                completions = Bukkit.getOnlinePlayers().stream()
                                    .filter(p -> !team.getMembers().containsKey(p.getUniqueId()))
                                    .map(Player::getName)
                                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                                    .collect(Collectors.toList());
                            } else {
                                completions = team.getMembers().keySet().stream()
                                    .map(uuid -> Bukkit.getOfflinePlayer(uuid).getName())
                                    .filter(name -> name != null && !name.equalsIgnoreCase(player.getName()))
                                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                                    .collect(Collectors.toList());
                            }
                        }
                    }
                    break;
                    
                case "color":
                    if (args.length == 2) {
                        completions = Arrays.stream(ChatColor.values())
                            .filter(c -> c.isColor() && c != ChatColor.MAGIC)
                            .map(c -> c.name().toLowerCase())
                            .filter(c -> c.startsWith(args[1].toLowerCase()))
                            .collect(Collectors.toList());
                    }
                    break;
                case "ally":
                    if (args.length == 2) {
                        completions = Arrays.asList("add", "accept", "deny", "remove", "list").stream()
                                .filter(s -> s.startsWith(args[1].toLowerCase()))
                                .collect(Collectors.toList());
                    } else if (args.length == 3) {
                        if (Arrays.asList("add", "accept", "deny", "remove").contains(args[1].toLowerCase())) {
                            completions = plugin.getTeamManager().getAllTeams().stream()
                                    .map(Team::getName)
                                    .filter(name -> !name.equalsIgnoreCase(plugin.getTeamManager().getPlayerTeam(player).getName()))
                                    .filter(name -> name.toLowerCase().startsWith(args[2].toLowerCase()))
                                    .collect(Collectors.toList());
                        }
                    }
                    break;
            }
        }

        return completions;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command!");
            return true;
        }

        Player player = (Player) sender;
        
        if (args.length == 0) {
            plugin.getTeamGUI().openTeamMenu(player);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create":
                handleCreateCommand(player, args);
                break;
            case "invite":
                handleInviteCommand(player, args);
                break;
            case "accept":
                handleAcceptCommand(player, args);
                break;
            case "leave":
                handleLeaveCommand(player);
                break;
            case "promote":
                handlePromoteCommand(player, args);
                break;
            case "demote":
                handleDemoteCommand(player, args);
                break;
            case "kick":
                handleKickCommand(player, args);
                break;
            case "pvp":
                handlePvpCommand(player, args);
                break;
            case "tag":
                handleTagCommand(player, args);
                break;
            case "disband":
                handleDisbandCommand(player);
                break;
            case "transfer":
                handleTransferCommand(player, args);
                break;
            case "reload":
                handleReloadCommand(player);
                break;
            case "help":
                sendHelpMessage(player);
                break;
            case "msg":
                handleMessageCommand(player, args);
                break;
            case "rename":
                handleRenameCommand(player, args);
                break;
            case "ally":
                handleAllyCommand(player, args);
                break;
            default:
                player.sendMessage(ChatColor.RED + "Unknown command. Use /team help for help.");
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
        }

        return true;
    }

    private void handleCreateCommand(Player player, String[] args) {
        if (plugin.getTeamManager().getPlayerTeam(player) != null) {
            player.sendMessage(ChatColor.RED + "You are already in a team!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team create <name> [description]");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        String name = args[1];
        if (!plugin.getTeamManager().isNameAvailable(name)) {
            player.sendMessage(ChatColor.RED + "That team name is unavailable or invalid!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        String description = args.length > 2 ? 
            String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : 
            plugin.getConfig().getString("teams.default-settings.default-description", "A new team");
        
        plugin.getTeamManager().createTeam(name, description, player);
        player.sendMessage(ChatColor.GREEN + "Team created successfully!");
    }

    private void handleInviteCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team invite <player>");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        Team team = plugin.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You're not in a team!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        if (plugin.getTeamManager().getPlayerTeam(target) != null) {
            player.sendMessage(ChatColor.RED + "That player is already in a team!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        Team.Rank rank = team.getMembers().get(player.getUniqueId());
        if (!rank.hasPermission("teamsystem.invite", plugin.getConfig())) {
            player.sendMessage(ChatColor.RED + "You don't have permission to invite players!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        plugin.getPendingInvites().put(target.getUniqueId(), new TeamSystem.TeamInvite(team.getName(), player.getUniqueId()));
        player.sendMessage(ChatColor.GREEN + "Invite sent to " + target.getName());
        target.sendMessage(ChatColor.GOLD + player.getName() + " invited you to join team " + team.getName() + ". Type /team accept to join.");
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
    }

    private void handleAcceptCommand(Player player, String[] args) {
        UUID playerUUID = player.getUniqueId();
        if (!plugin.getPendingInvites().containsKey(playerUUID)) {
            player.sendMessage(ChatColor.RED + "You don't have any pending invites.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        TeamSystem.TeamInvite invite = plugin.getPendingInvites().remove(playerUUID);
        String teamName = invite.getTeamName();
        Team team = plugin.getTeamManager().getTeam(teamName);

        if (team == null) {
            player.sendMessage(ChatColor.RED + "The team you were invited to no longer exists.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        plugin.getTeamManager().addPlayerToTeam(player, teamName);
        player.sendMessage(ChatColor.GREEN + "You have joined the team: " + teamName);

        // Notify owner and inviter
        UUID inviterUUID = invite.getInviter();
        Player inviter = Bukkit.getPlayer(inviterUUID);
        if (inviter != null) {
            inviter.sendMessage(ChatColor.GREEN + player.getName() + " has accepted your invitation to join " + teamName);
        }

        UUID ownerUUID = team.getMembers().entrySet().stream()
                .filter(entry -> entry.getValue() == Team.Rank.OWNER)
                .map(Map.Entry::getKey)
                .findFirst().orElse(null);

        if (ownerUUID != null) {
            Player owner = Bukkit.getPlayer(ownerUUID);
            if (owner != null && !owner.getUniqueId().equals(inviterUUID)) {
                owner.sendMessage(ChatColor.GREEN + player.getName() + " has joined the team.");
            }
        }
    }

    private void handleLeaveCommand(Player player) {
        Team team = plugin.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You're not in a team!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        if (team.getMembers().get(player.getUniqueId()) == Team.Rank.OWNER) {
            player.sendMessage(ChatColor.RED + "You can't leave as the owner! Transfer ownership first or disband the team.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        plugin.getTeamManager().removePlayerFromTeam(player);
        player.sendMessage(ChatColor.GREEN + "You left the team " + team.getName());
    }

    private void handlePromoteCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team promote <player>");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        plugin.getTeamManager().promotePlayer(player, target);
    }

    private void handleDemoteCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team demote <player>");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        plugin.getTeamManager().demotePlayer(player, target);
    }

    private void handleKickCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team kick <player>");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        plugin.getTeamManager().kickPlayer(player, target);
    }

    private void handlePvpCommand(Player player, String[] args) {
        Team team = plugin.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You're not in a team!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        boolean newState = !team.isPvpEnabled();
        plugin.getTeamManager().setTeamPvp(player, newState);
        player.sendMessage(ChatColor.GREEN + "Team PvP is now " + (newState ? "enabled" : "disabled"));
    }

    private void handleTagCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team tag <new tag>");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        Team team = plugin.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You're not in a team!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        String newTag = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        plugin.getTeamManager().setTeamTag(player, newTag);
        player.sendMessage(ChatColor.GREEN + "Team tag updated to: " + team.getTagColor() + newTag);
    }

    

    private void handleDisbandCommand(Player player) {
        Team team = plugin.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You're not in a team!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        plugin.getTeamGUI().openDisbandConfirmMenu(player, team);
    }

    private void handleTransferCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team transfer <player>");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }

        plugin.getTeamManager().transferOwnership(player, target);
    }

    private void handleReloadCommand(Player player) {
        if (!player.hasPermission("teamsystem.admin")) {
            player.sendMessage(ChatColor.RED + "You don't have permission for this!");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        plugin.reloadConfig();
        plugin.getTeamManager().reloadConfig();
        player.sendMessage(ChatColor.GREEN + "TeamSystem configuration reloaded!");
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.5f);
    }

    private void sendHelpMessage(Player player) {
        player.sendMessage(ChatColor.GOLD + "===== TeamSystem Help =====");
        player.sendMessage(ChatColor.YELLOW + "/team - Open team menu");
        player.sendMessage(ChatColor.YELLOW + "/team create <name> [desc] - Create a new team");
        player.sendMessage(ChatColor.YELLOW + "/team invite <player> - Invite a player");
        player.sendMessage(ChatColor.YELLOW + "/team accept - Accept an invite");
        player.sendMessage(ChatColor.YELLOW + "/team leave - Leave your current team");
        player.sendMessage(ChatColor.YELLOW + "/team promote <player> - Promote a member");
        player.sendMessage(ChatColor.YELLOW + "/team demote <player> - Demote a member");
        player.sendMessage(ChatColor.YELLOW + "/team kick <player> - Kick a member");
        player.sendMessage(ChatColor.YELLOW + "/team pvp - Toggle PvP in your team");
        player.sendMessage(ChatColor.YELLOW + "/team tag <new tag> - Change team tag");
        player.sendMessage(ChatColor.YELLOW + "/team color <color> - Change tag color");
        player.sendMessage(ChatColor.YELLOW + "/team disband - Disband your team");
        player.sendMessage(ChatColor.YELLOW + "/team transfer <player> - Transfer ownership");
        
        if (player.hasPermission("teamsystem.admin")) {
            player.sendMessage(ChatColor.RED + "/team reload - Reload configuration");
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
    }

    private void handleMessageCommand(Player player, String[] args) {
        Team team = plugin.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            player.sendMessage(ChatColor.RED + "You are not in a team.");
            return;
        }

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team msg <message>");
            return;
        }

        Team.Rank playerRank = team.getMembers().get(player.getUniqueId());
        if (playerRank.ordinal() > team.getChatRank().ordinal()) {
            player.sendMessage(ChatColor.RED + "You do not have permission to send messages in this team.");
            return;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        String format = plugin.getConfig().getString("team-chat-format", "&8[&aTeam&8] &r{player}: {message}");
        String formattedMessage = ChatColor.translateAlternateColorCodes('&', format
                .replace("{player}", player.getName())
                .replace("{message}", message));

        for (UUID memberUUID : team.getMembers().keySet()) {
            Player member = Bukkit.getPlayer(memberUUID);
            if (member != null) {
                member.sendMessage(formattedMessage);
            }
        }
    }

    private void handleRenameCommand(Player player, String[] args) {
        if (!plugin.getConfig().getBoolean("features.team-rename.enabled", false)) {
            player.sendMessage(ChatColor.RED + "Team renaming is currently disabled.");
            return;
        }

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team rename <new-name>");
            return;
        }

        if (!player.hasPermission("teamsystem.rename")) {
            player.sendMessage(ChatColor.RED + "You don't have permission to rename teams.");
            return;
        }

        String newName = args[1];
        plugin.getTeamManager().renameTeam(player, newName);
    }

    private void handleAllyCommand(Player player, String[] args) {
        if (!plugin.getConfig().getBoolean("features.alliances.enabled", false)) {
            player.sendMessage(ChatColor.RED + "The alliance system is currently disabled.");
            return;
        }

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /team ally <add|accept|deny|remove|list> [team]");
            return;
        }

        String subCommand = args[1].toLowerCase();
        String targetTeamName = (args.length > 2) ? args[2] : null;

        switch (subCommand) {
            case "add":
                if (targetTeamName == null) {
                    player.sendMessage(ChatColor.RED + "Usage: /team ally add <team>");
                    return;
                }
                plugin.getTeamManager().requestAlliance(player, targetTeamName);
                break;
            case "accept":
                if (targetTeamName == null) {
                    player.sendMessage(ChatColor.RED + "Usage: /team ally accept <team>");
                    return;
                }
                plugin.getTeamManager().acceptAlliance(player, targetTeamName);
                break;
            case "deny":
                if (targetTeamName == null) {
                    player.sendMessage(ChatColor.RED + "Usage: /team ally deny <team>");
                    return;
                }
                plugin.getTeamManager().denyAlliance(player, targetTeamName);
                break;
            case "remove":
                if (targetTeamName == null) {
                    player.sendMessage(ChatColor.RED + "Usage: /team ally remove <team>");
                    return;
                }
                plugin.getTeamManager().removeAlliance(player, targetTeamName);
                break;
            case "list":
                plugin.getTeamManager().listAllies(player);
                break;
            default:
                player.sendMessage(ChatColor.RED + "Usage: /team ally <add|accept|deny|remove|list> [team]");
                break;
        }
    }
}