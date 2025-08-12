package com.example.teamsystem;

import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class TeamChatListener implements Listener {

    private final TeamSystem plugin;
    private final TeamListener teamListener;

    public TeamChatListener(TeamSystem plugin, TeamListener teamListener) {
        this.plugin = plugin;
        this.teamListener = teamListener;
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();
        
        if (teamListener.getPendingTagEdits().containsKey(player.getUniqueId())) {
            event.setCancelled(true);
            handleTagEdit(player, message);
            return;
        }
    }

    private void handleTagEdit(Player player, String newTag) {
        String teamName = teamListener.getPendingTagEdits().remove(player.getUniqueId());
        
        if (newTag.equalsIgnoreCase("cancel")) {
            player.sendMessage(ChatColor.RED + "Tag edit cancelled.");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
            return;
        }
        
        Team team = plugin.getTeamManager().getTeam(teamName);
        if (team != null) {
            plugin.getTeamManager().setTeamTag(player, newTag);
            player.sendMessage(ChatColor.GREEN + "Team tag updated to: " + 
                ChatColor.valueOf(team.getTagColor()) + newTag);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 2.0f);
            plugin.getTeamGUI().openTeamMenu(player);
        }
    }

    
}