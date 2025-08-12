package com.example.teamsystem;

import org.bukkit.configuration.file.FileConfiguration;

import net.md_5.bungee.api.ChatColor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;

public class Team {

    private String name;
    private String description;
    private Map<UUID, Rank> members = new HashMap<>();
    private boolean pvpEnabled;
    private String tag;
    private String tagColor;
    private String icon;
    private Rank chatRank;
    private List<UUID> joinRequests = new ArrayList<>();
    private List<String> allies = new ArrayList<>();
    private List<String> pendingAllianceRequests = new ArrayList<>();

    public Team(String name, String description, boolean pvpEnabled, String tag, String tagColor, String icon, Rank chatRank) {
        this.name = name;
        this.description = description;
        this.pvpEnabled = pvpEnabled;
        this.tag = tag;
        this.tagColor = tagColor;
        this.icon = icon;
        this.chatRank = chatRank;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Map<UUID, Rank> getMembers() {
        return members;
    }

    public boolean isPvpEnabled() {
        return pvpEnabled;
    }

    public void setPvpEnabled(boolean pvpEnabled) {
        this.pvpEnabled = pvpEnabled;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getTagColor() {
        return tagColor;
    }

    public void setTagColor(String tagColor) {
        this.tagColor = tagColor;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Rank getChatRank() {
        return chatRank;
    }

    public void setChatRank(Rank chatRank) {
        this.chatRank = chatRank;
    }

    public List<UUID> getJoinRequests() {
        return joinRequests;
    }

    public List<String> getAllies() {
        return allies;
    }

    public List<String> getPendingAllianceRequests() {
        return pendingAllianceRequests;
    }

    public enum Rank {
        OWNER, PROMOTED, MEMBER;

        public String getDisplayName(FileConfiguration config) {
            return ChatColor.translateAlternateColorCodes('&', config.getString("teams.default-settings.ranks." + name() + ".display-name", name()));
        }

        public boolean hasPermission(String permission, FileConfiguration config) {
            return config.getStringList("teams.default-settings.ranks." + name() + ".permissions").contains(permission);
        }
    }
}
