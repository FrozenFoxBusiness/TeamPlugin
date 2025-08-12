package com.example.teamsystem;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.EnumMap;

public class TeamGUI {

    private final TeamSystem plugin;
    private final Map<ChatColor, Material> colorMap = new EnumMap<>(ChatColor.class);

    public TeamGUI(TeamSystem plugin) {
        this.plugin = plugin;
        initializeColorMap();
    }

    private void initializeColorMap() {
        colorMap.put(ChatColor.BLACK, Material.BLACK_WOOL);
        colorMap.put(ChatColor.DARK_BLUE, Material.BLUE_WOOL);
        colorMap.put(ChatColor.DARK_GREEN, Material.GREEN_WOOL);
        colorMap.put(ChatColor.DARK_AQUA, Material.CYAN_WOOL);
        colorMap.put(ChatColor.DARK_RED, Material.RED_WOOL);
        colorMap.put(ChatColor.DARK_PURPLE, Material.PURPLE_WOOL);
        colorMap.put(ChatColor.GOLD, Material.ORANGE_WOOL);
        colorMap.put(ChatColor.GRAY, Material.LIGHT_GRAY_WOOL);
        colorMap.put(ChatColor.DARK_GRAY, Material.GRAY_WOOL);
        colorMap.put(ChatColor.BLUE, Material.LIGHT_BLUE_WOOL);
        colorMap.put(ChatColor.GREEN, Material.LIME_WOOL);
        colorMap.put(ChatColor.AQUA, Material.LIGHT_BLUE_WOOL);
        colorMap.put(ChatColor.RED, Material.RED_WOOL);
        colorMap.put(ChatColor.LIGHT_PURPLE, Material.MAGENTA_WOOL);
        colorMap.put(ChatColor.YELLOW, Material.YELLOW_WOOL);
        colorMap.put(ChatColor.WHITE, Material.WHITE_WOOL);
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        String[] words = str.replace("_", " ").toLowerCase().split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return result.toString().trim();
    }

    public void openTeamMenu(Player player) {
        Team team = plugin.getTeamManager().getPlayerTeam(player);
        
        if (team == null) {
            openNoTeamMenu(player);
        } else {
            openTeamManagementMenu(player, team);
        }
    }

    private void openNoTeamMenu(Player player) {
        String title = plugin.getConfig().getString("ui.no-team-menu.title", "Team System");
        int size = plugin.getConfig().getInt("ui.no-team-menu.rows", 6) * 9;
        
        Inventory inv = Bukkit.createInventory(null, size, ChatColor.translateAlternateColorCodes('&', title));
        
        List<Team> teams = plugin.getTeamManager().getAllTeams();
        for (int i = 0; i < Math.min(teams.size(), size - 9); i++) {
            Team team = teams.get(i);
            ItemStack teamItem = new ItemStack(Material.valueOf(team.getIcon()));
            ItemMeta meta = teamItem.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + team.getName());
            meta.setLore(Arrays.asList(
                ChatColor.GRAY + team.getDescription(),
                "",
                ChatColor.YELLOW + "Click to request to join"
            ));
            teamItem.setItemMeta(meta);
            inv.setItem(i, teamItem);
        }

        if (player.hasPermission("teamsystem.create")) {
            ItemStack createItem = new ItemStack(
                Material.valueOf(plugin.getConfig().getString("ui.no-team-menu.items.create.material", "EMERALD"))
            );
            ItemMeta meta = createItem.getItemMeta();
            meta.setDisplayName(ChatColor.GREEN + "Create a Team");
            meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Click to create your own team"
            ));
            createItem.setItemMeta(meta);
            inv.setItem(size - 5, createItem);
        }
        
        player.openInventory(inv);
    }

    private void openTeamManagementMenu(Player player, Team team) {
        String title = plugin.getConfig().getString("ui.team-menu.title", "Team Management")
            .replace("{name}", team.getName());
        int size = plugin.getConfig().getInt("ui.team-menu.rows", 3) * 9;
        
        Inventory inv = Bukkit.createInventory(null, size, ChatColor.translateAlternateColorCodes('&', title));
        
        ItemStack infoItem = new ItemStack(Material.valueOf(team.getIcon()));
        ItemMeta infoMeta = infoItem.getItemMeta();
        infoMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', 
            plugin.getConfig().getString("ui.team-menu.items.info.name", "&6Team Info")));
        
        List<String> lore = plugin.getConfig().getStringList("ui.team-menu.items.info.lore").stream()
            .map(line -> line
                .replace("{name}", team.getName())
                .replace("{description}", team.getDescription())
                .replace("{member-count}", String.valueOf(team.getMembers().size()))
                .replace("{pvp-status}", team.isPvpEnabled() ? "Enabled" : "Disabled")
                .replace("{tag}", team.getTag())
            )
            .map(line -> ChatColor.translateAlternateColorCodes('&', line))
            .collect(Collectors.toList());
        infoMeta.setLore(lore);
        infoItem.setItemMeta(infoMeta);
        
        inv.setItem(
            plugin.getConfig().getInt("ui.team-menu.items.info.slot", 4),
            infoItem
        );
        
        ItemStack membersItem = new ItemStack(
            Material.valueOf(plugin.getConfig().getString("ui.team-menu.items.members.material", "PLAYER_HEAD"))
        );
        ItemMeta membersMeta = membersItem.getItemMeta();
        membersMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', 
            plugin.getConfig().getString("ui.team-menu.items.members.name", "&aTeam Members")));
        membersMeta.setLore(plugin.getConfig().getStringList("ui.team-menu.items.members.lore").stream()
            .map(line -> ChatColor.translateAlternateColorCodes('&', line))
            .collect(Collectors.toList()));
        membersItem.setItemMeta(membersMeta);
        
        inv.setItem(
            plugin.getConfig().getInt("ui.team-menu.items.members.slot", 11),
            membersItem
        );
        
        ItemStack settingsItem = new ItemStack(
            Material.valueOf(plugin.getConfig().getString("ui.team-menu.items.settings.material", "COMPARATOR"))
        );
        ItemMeta settingsMeta = settingsItem.getItemMeta();
        settingsMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', 
            plugin.getConfig().getString("ui.team-menu.items.settings.name", "&eTeam Settings")));
        settingsMeta.setLore(plugin.getConfig().getStringList("ui.team-menu.items.settings.lore").stream()
            .map(line -> ChatColor.translateAlternateColorCodes('&', line))
            .collect(Collectors.toList()));
        settingsItem.setItemMeta(settingsMeta);
        
        inv.setItem(
            plugin.getConfig().getInt("ui.team-menu.items.settings.slot", 15),
            settingsItem
        );

        if (team.getMembers().get(player.getUniqueId()) == Team.Rank.OWNER && !team.getJoinRequests().isEmpty()) {
            ItemStack joinRequestsItem = new ItemStack(Material.WRITABLE_BOOK);
            ItemMeta joinRequestsMeta = joinRequestsItem.getItemMeta();
            joinRequestsMeta.setDisplayName(ChatColor.GOLD + "Join Requests");
            joinRequestsMeta.setLore(Arrays.asList(ChatColor.GRAY + "Click to view join requests"));
            joinRequestsItem.setItemMeta(joinRequestsMeta);
            inv.setItem(plugin.getConfig().getInt("ui.team-menu.items.join-requests.slot", 13), joinRequestsItem);
        }
        
        player.openInventory(inv);
    }

    public void openMembersMenu(Player player, Team team) {
        String title = plugin.getConfig().getString("ui.members-menu.title", "Team Members")
            .replace("{name}", team.getName());
        int size = plugin.getConfig().getInt("ui.members-menu.rows", 4) * 9;
        
        Inventory inv = Bukkit.createInventory(null, size, ChatColor.translateAlternateColorCodes('&', title));
        
        int slot = 0;
        for (Map.Entry<UUID, Team.Rank> entry : team.getMembers().entrySet()) {
            OfflinePlayer member = Bukkit.getOfflinePlayer(entry.getKey());
            if (member == null) continue;
            
            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(member);
            
            String status = member.isOnline() ? "&a[Online]" : "&c[Offline]";
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', status + " " + member.getName()));
            
            List<String> lore = Arrays.asList(
                ChatColor.GRAY + "Rank: " + entry.getValue().getDisplayName(plugin.getConfig()),
                "",
                ChatColor.YELLOW + "Left-click to promote",
                ChatColor.RED + "Right-click to kick",
                ChatColor.AQUA + "Shift-Right-click to demote"
            );
            meta.setLore(lore);
            skull.setItemMeta(meta);
            
            inv.setItem(slot++, skull);
            if (slot >= size - 9) break;
        }

        addNavigationButtons(inv, size, "team-menu");
        player.openInventory(inv);
    }

    public void openSettingsMenu(Player player, Team team) {
        String title = plugin.getConfig().getString("ui.settings-menu.title", "Team Settings")
            .replace("{name}", team.getName());
        int size = plugin.getConfig().getInt("ui.settings-menu.rows", 3) * 9;
        
        Inventory inv = Bukkit.createInventory(null, size, ChatColor.translateAlternateColorCodes('&', title));
        Team.Rank playerRank = team.getMembers().get(player.getUniqueId());

        if (playerRank.hasPermission("teamsystem.edit.pvp", plugin.getConfig())) {
            ItemStack pvpItem = new ItemStack(team.isPvpEnabled() ? Material.DIAMOND_SWORD : Material.WOODEN_SWORD);
            ItemMeta pvpMeta = pvpItem.getItemMeta();
            pvpMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&6Toggle PvP: " + (team.isPvpEnabled() ? "&aEnabled" : "&cDisabled")));
            pvpItem.setItemMeta(pvpMeta);
            inv.setItem(10, pvpItem);
        }

        if (playerRank.hasPermission("teamsystem.edit.tag", plugin.getConfig())) {
            ItemStack tagItem = new ItemStack(Material.NAME_TAG);
            ItemMeta tagMeta = tagItem.getItemMeta();
            tagMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&eEdit Team Tag"));
            tagItem.setItemMeta(tagMeta);
            inv.setItem(12, tagItem);
        }

        if (playerRank.hasPermission("teamsystem.edit.color", plugin.getConfig())) {
            ItemStack colorItem = new ItemStack(Material.PAINTING);
            ItemMeta colorMeta = colorItem.getItemMeta();
            colorMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&bTag Color"));
            colorItem.setItemMeta(colorMeta);
            inv.setItem(14, colorItem);
        }

        if (playerRank.hasPermission("teamsystem.edit.icon", plugin.getConfig())) {
            ItemStack iconItem = new ItemStack(Material.ITEM_FRAME);
            ItemMeta iconMeta = iconItem.getItemMeta();
            iconMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&dChange Icon"));
            iconItem.setItemMeta(iconMeta);
            inv.setItem(16, iconItem);
        }

        if (playerRank.hasPermission("teamsystem.edit.chat", plugin.getConfig())) {
            ItemStack chatRankItem = new ItemStack(Material.BOOK);
            ItemMeta chatRankMeta = chatRankItem.getItemMeta();
            chatRankMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&aChat Permissions"));
            chatRankItem.setItemMeta(chatRankMeta);
            inv.setItem(18, chatRankItem);
        }

        if (playerRank.hasPermission("teamsystem.disband", plugin.getConfig())) {
            ItemStack disbandItem = new ItemStack(Material.TNT);
            ItemMeta disbandMeta = disbandItem.getItemMeta();
            disbandMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&cDisband Team"));
            disbandItem.setItemMeta(disbandMeta);
            inv.setItem(size - 1, disbandItem);
        }

        addNavigationButtons(inv, size, "team-menu");
        player.openInventory(inv);
    }

    public void openIconSelectionMenu(Player player, Team team) {
        String title = ChatColor.BLUE + "Select Team Icon";
        int size = 3 * 9;
        Inventory inv = Bukkit.createInventory(null, size, title);

        inv.setItem(10, createCategoryItem(Material.PLAYER_HEAD, "Player Heads", "heads"));
        inv.setItem(11, createCategoryItem(Material.DIAMOND, "Gems & Minerals", "gems"));
        inv.setItem(12, createCategoryItem(Material.IRON_SWORD, "Weapons & Tools", "weapons"));
        inv.setItem(13, createCategoryItem(Material.OAK_SAPLING, "Nature", "nature"));
        inv.setItem(14, createCategoryItem(Material.COOKED_BEEF, "Food", "food"));
        inv.setItem(15, createCategoryItem(Material.PAINTING, "Miscellaneous", "misc"));
        
        addNavigationButtons(inv, size, "settings-menu");
        
        player.openInventory(inv);
    }

    public void openIconCategoryMenu(Player player, Team team, String category) {
        String title = ChatColor.BLUE + "Icons: " + capitalize(category);
        int size = 6 * 9;
        Inventory inv = Bukkit.createInventory(null, size, title);

        switch (category.toLowerCase()) {
            case "heads":
                addHeadsCategory(inv);
                break;
            case "gems":
                addGemsCategory(inv);
                break;
            case "weapons":
                addWeaponsCategory(inv);
                break;
            case "nature":
                addNatureCategory(inv);
                break;
            case "food":
                addFoodCategory(inv);
                break;
            default:
                addMiscCategory(inv);
        }

        addNavigationButtons(inv, size, "icon-selection");
        player.openInventory(inv);
    }

    private void addHeadsCategory(Inventory inv) {
        Material[] heads = {
            Material.PLAYER_HEAD, Material.CREEPER_HEAD, Material.DRAGON_HEAD,
            Material.ZOMBIE_HEAD, Material.SKELETON_SKULL, Material.WITHER_SKELETON_SKULL,
            Material.PIGLIN_HEAD
        };
        addItemsToInventory(inv, heads);
    }

    private void addGemsCategory(Inventory inv) {
        Material[] gems = {
            Material.DIAMOND, Material.EMERALD, Material.GOLD_INGOT, Material.IRON_INGOT,
            Material.LAPIS_LAZULI, Material.REDSTONE, Material.QUARTZ, Material.NETHERITE_INGOT,
            Material.AMETHYST_SHARD, Material.PRISMARINE_CRYSTALS, Material.COAL, Material.CHARCOAL,
            Material.RAW_IRON, Material.RAW_GOLD, Material.RAW_COPPER, Material.COPPER_INGOT,
            Material.DIAMOND_BLOCK, Material.EMERALD_BLOCK, Material.GOLD_BLOCK, Material.IRON_BLOCK,
            Material.LAPIS_BLOCK, Material.REDSTONE_BLOCK, Material.QUARTZ_BLOCK, Material.NETHERITE_BLOCK
        };
        addItemsToInventory(inv, gems);
    }

    private void addWeaponsCategory(Inventory inv) {
        Material[] weapons = {
            Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD,
            Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE, Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE,
            Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE, Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE,
            Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL, Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL,
            Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE, Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE,
            Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.SHIELD, Material.ARROW, Material.SPECTRAL_ARROW, Material.TIPPED_ARROW,
            Material.FISHING_ROD, Material.FLINT_AND_STEEL, Material.SHEARS, Material.SPYGLASS
        };
        addItemsToInventory(inv, weapons);
    }

    private void addNatureCategory(Inventory inv) {
        Material[] nature = {
            Material.OAK_SAPLING, Material.SPRUCE_SAPLING, Material.BIRCH_SAPLING, Material.JUNGLE_SAPLING, Material.ACACIA_SAPLING, Material.DARK_OAK_SAPLING,
            Material.DANDELION, Material.POPPY, Material.BLUE_ORCHID, Material.ALLIUM, Material.AZURE_BLUET, Material.RED_TULIP, Material.ORANGE_TULIP, Material.WHITE_TULIP, Material.PINK_TULIP,
            Material.OXEYE_DAISY, Material.CORNFLOWER, Material.LILY_OF_THE_VALLEY, Material.WITHER_ROSE, Material.SUNFLOWER, Material.LILAC, Material.ROSE_BUSH, Material.PEONY,
            Material.SHORT_GRASS, Material.FERN, Material.VINE, Material.LILY_PAD, Material.CACTUS, Material.SUGAR_CANE, Material.BAMBOO, Material.MOSS_BLOCK, Material.SPORE_BLOSSOM
        };
        addItemsToInventory(inv, nature);
    }

    private void addFoodCategory(Inventory inv) {
        Material[] food = {
            Material.APPLE, Material.GOLDEN_APPLE, Material.ENCHANTED_GOLDEN_APPLE, Material.BREAD, Material.COOKED_BEEF, Material.COOKED_PORKCHOP, Material.COOKED_CHICKEN, Material.COOKED_COD, Material.COOKED_SALMON, Material.COOKED_MUTTON, Material.COOKED_RABBIT,
            Material.BAKED_POTATO, Material.CARROT, Material.GOLDEN_CARROT, Material.PUMPKIN_PIE, Material.CAKE, Material.COOKIE, Material.MELON_SLICE, Material.SWEET_BERRIES, Material.GLOW_BERRIES,
            Material.BEEF, Material.PORKCHOP, Material.CHICKEN, Material.COD, Material.SALMON, Material.MUTTON, Material.RABBIT, Material.POTATO, Material.POISONOUS_POTATO, Material.PUFFERFISH, Material.TROPICAL_FISH,
            Material.MUSHROOM_STEW, Material.RABBIT_STEW, Material.BEETROOT_SOUP, Material.SUSPICIOUS_STEW, Material.BOWL, Material.BEETROOT, Material.CHORUS_FRUIT, Material.HONEY_BOTTLE
        };
        addItemsToInventory(inv, food);
    }

    private void addMiscCategory(Inventory inv) {
        Material[] misc = {
            Material.PAINTING, Material.ITEM_FRAME, Material.GLOW_ITEM_FRAME, Material.BOOK, Material.WRITABLE_BOOK, Material.WRITTEN_BOOK, Material.ENCHANTED_BOOK,
            Material.COMPASS, Material.RECOVERY_COMPASS, Material.CLOCK, Material.MAP, Material.FILLED_MAP, Material.TOTEM_OF_UNDYING, Material.ENDER_EYE, Material.ENDER_PEARL,
            Material.FIREWORK_ROCKET, Material.FIRE_CHARGE, Material.TNT, Material.LEAD, Material.SADDLE, Material.CHEST, Material.ENDER_CHEST, Material.SHULKER_BOX,
            Material.CRAFTING_TABLE, Material.FURNACE, Material.BLAST_FURNACE, Material.SMOKER, Material.ANVIL, Material.CHIPPED_ANVIL, Material.DAMAGED_ANVIL,
            Material.ENCHANTING_TABLE, Material.BREWING_STAND, Material.CAULDRON, Material.BELL, Material.CONDUIT, Material.BEACON, Material.DRAGON_EGG,
            Material.MUSIC_DISC_13, Material.MUSIC_DISC_CAT, Material.MUSIC_DISC_BLOCKS, Material.MUSIC_DISC_CHIRP, Material.MUSIC_DISC_FAR, Material.MUSIC_DISC_MALL, Material.MUSIC_DISC_MELLOHI, Material.MUSIC_DISC_STAL, Material.MUSIC_DISC_STRAD, Material.MUSIC_DISC_WARD, Material.MUSIC_DISC_11, Material.MUSIC_DISC_WAIT, Material.MUSIC_DISC_PIGSTEP, Material.MUSIC_DISC_OTHERSIDE
        };
        addItemsToInventory(inv, misc);
    }

    private void addItemsToInventory(Inventory inv, Material[] items) {
        for (int i = 0; i < items.length && i < inv.getSize() - 9; i++) {
            ItemStack item = new ItemStack(items[i]);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ChatColor.YELLOW + capitalize(items[i].toString()));
            item.setItemMeta(meta);
            inv.setItem(i, item);
        }
    }

    private ItemStack createCategoryItem(Material material, String name, String category) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + name);
        meta.setLore(Arrays.asList(
            ChatColor.GRAY + "Click to view " + name.toLowerCase(),
            ChatColor.DARK_GRAY + "Category: " + category
        ));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createBackButton() {
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta meta = back.getItemMeta();
        meta.setDisplayName(ChatColor.RED + "Go Back");
        back.setItemMeta(meta);
        return back;
    }

    public void openDisbandConfirmMenu(Player player, Team team) {
        String title = "Confirm Disband";
        int size = 3 * 9;
        Inventory inv = Bukkit.createInventory(null, size, title);

        ItemStack confirmItem = new ItemStack(Material.GREEN_WOOL);
        ItemMeta confirmMeta = confirmItem.getItemMeta();
        confirmMeta.setDisplayName(ChatColor.GREEN + "Confirm Disband");
        confirmMeta.setLore(Arrays.asList(ChatColor.GRAY + "Disband " + team.getName()));
        confirmItem.setItemMeta(confirmMeta);
        inv.setItem(11, confirmItem);

        ItemStack cancelItem = new ItemStack(Material.RED_WOOL);
        ItemMeta cancelMeta = cancelItem.getItemMeta();
        cancelMeta.setDisplayName(ChatColor.RED + "Cancel");
        cancelMeta.setLore(Arrays.asList(ChatColor.GRAY + "Return to settings"));
        cancelItem.setItemMeta(cancelMeta);
        inv.setItem(15, cancelItem);

        player.openInventory(inv);
    }

    public void openJoinRequestsMenu(Player player, Team team) {
        String title = "Join Requests";
        int size = 6 * 9;
        Inventory inv = Bukkit.createInventory(null, size, title);

        int slot = 0;
        for (UUID requesterUUID : team.getJoinRequests()) {
            if (slot >= size - 9) break;
            
            OfflinePlayer requester = Bukkit.getOfflinePlayer(requesterUUID);
            if (requester == null) continue;

            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(requester);
            meta.setDisplayName(ChatColor.GOLD + requester.getName());
            
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GREEN + "Left-click to accept");
            lore.add(ChatColor.RED + "Right-click to deny");
            lore.add("");
            lore.add(ChatColor.GRAY + "Status: " + 
                (requester.isOnline() ? ChatColor.GREEN + "Online" : ChatColor.RED + "Offline"));
            
            meta.setLore(lore);
            skull.setItemMeta(meta);
            inv.setItem(slot++, skull);
        }

        addNavigationButtons(inv, size, "team-menu");
        player.openInventory(inv);
    }

    public void openColorSelectionMenu(Player player, Team team) {
        String title = "Select Tag Color";
        int size = 3 * 9;
        Inventory inv = Bukkit.createInventory(null, size, title);

        int slot = 0;
        for (ChatColor color : ChatColor.values()) {
            if (!color.isColor()) continue;
            
            Material material = colorMap.getOrDefault(color, Material.WHITE_WOOL);
            ItemStack colorItem = new ItemStack(material);
            ItemMeta meta = colorItem.getItemMeta();
            
            meta.setDisplayName(color + color.name());
            meta.setLore(Arrays.asList(
                team.getTagColor().equalsIgnoreCase(color.name()) ? 
                    ChatColor.GREEN + "Currently selected" : 
                    ChatColor.GRAY + "Click to select"
            ));
            
            colorItem.setItemMeta(meta);
            inv.setItem(slot++, colorItem);
            
            if (slot >= size - 9) break;
        }

        addNavigationButtons(inv, size, "settings-menu");
        player.openInventory(inv);
    }

    public void openChatPermissionsMenu(Player player, Team team) {
        String title = "Chat Permissions";
        int size = 3 * 9;
        Inventory inv = Bukkit.createInventory(null, size, title);

        for (Team.Rank rank : Team.Rank.values()) {
            ItemStack rankItem = new ItemStack(Material.PAPER);
            ItemMeta meta = rankItem.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + rank.name());
            if (team.getChatRank() == rank) {
                meta.setLore(Arrays.asList(ChatColor.GREEN + "Selected"));
            }
            rankItem.setItemMeta(meta);
            inv.setItem(rank.ordinal() + 12, rankItem);
        }

        addNavigationButtons(inv, size, "settings-menu");
        player.openInventory(inv);
    }

    private void addNavigationButtons(Inventory inv, int size, String returnMenu) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.setDisplayName(" ");
        filler.setItemMeta(fillerMeta);
        for (int i = size - 9; i < size; i++) {
            if (inv.getItem(i) == null) {
                inv.setItem(i, filler);
            }
        }

        ItemStack backItem = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backItem.getItemMeta();
        backMeta.setDisplayName(ChatColor.YELLOW + "<- Back");
        backItem.setItemMeta(backMeta);
        inv.setItem(size - 5, backItem);
    }
}