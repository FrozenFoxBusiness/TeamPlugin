package com.example.teamsystem;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class TeamSystem extends JavaPlugin {

    private TeamManager teamManager;
    private TeamGUI teamGUI;

    public static class TeamInvite {
        private final String teamName;
        private final UUID inviter;

        public TeamInvite(String teamName, UUID inviter) {
            this.teamName = teamName;
            this.inviter = inviter;
        }

        public String getTeamName() {
            return teamName;
        }

        public UUID getInviter() {
            return inviter;
        }
    }

    private final Map<UUID, TeamInvite> pendingInvites = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        
        File teamsFile = new File(getDataFolder(), "teams.yml");
        if (!teamsFile.exists()) {
            try {
                if (!teamsFile.getParentFile().exists()) {
                    teamsFile.getParentFile().mkdirs();
                }
                teamsFile.createNewFile();
                
                YamlConfiguration teamsConfig = YamlConfiguration.loadConfiguration(teamsFile);
                teamsConfig.createSection("teams");
                teamsConfig.save(teamsFile);
                
                getLogger().info("Created teams.yml with default structure");
            } catch (IOException e) {
                getLogger().severe("Failed to create teams.yml: " + e.getMessage());
            }
        }
        
        teamManager = new TeamManager(this);
        teamGUI = new TeamGUI(this);
        
        getCommand("team").setExecutor(new TeamCommand(this));
        
        TeamListener teamListener = new TeamListener(this);
        getServer().getPluginManager().registerEvents(teamListener, this);
        getServer().getPluginManager().registerEvents(new TeamChatListener(this, teamListener), this);       
         
        getLogger().info("TeamSystem has been enabled!");
    }

    @Override
    public void onDisable() {
        teamManager.saveTeamsToConfig();
        getLogger().info("TeamSystem has been disabled!");
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public TeamGUI getTeamGUI() {
        return teamGUI;
    }

    public Map<UUID, TeamInvite> getPendingInvites() {
        return pendingInvites;
    }
}
