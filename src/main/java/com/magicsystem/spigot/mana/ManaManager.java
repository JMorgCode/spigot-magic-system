package com.magicsystem.spigot.mana;

import com.magicsystem.spigot.config.MagicSystemConfig;
import com.magicsystem.spigot.MagicSystemPlugin;
import org.bukkit.entity.Player;
import org.bukkit.ChatColor;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ManaManager {
    private final MagicSystemConfig config;
    private final Map<UUID, ManaData> playerMana = new ConcurrentHashMap<>();
    private int tickCounter = 0;
    
    // Display mode: "bossbar", "scoreboard", or "actionbar"
    private static final String DISPLAY_MODE = "bossbar";
    
    public ManaManager(MagicSystemConfig config) {
        this.config = config;
    }
    
    public boolean hasMana(Player player, int amount) {
        ManaData manaData = getManaData(player.getUniqueId());
        return manaData.getCurrentMana() >= amount;
    }
    
    public boolean consumeMana(Player player, int amount) {
        ManaData manaData = getManaData(player.getUniqueId());
        if (manaData.getCurrentMana() >= amount) {
            manaData.setCurrentMana(manaData.getCurrentMana() - amount);
            updateMana(player);
            return true;
        }
        return false;
    }
    
    public void restoreMana(Player player, int amount) {
        ManaData manaData = getManaData(player.getUniqueId());
        int newMana = Math.min(manaData.getCurrentMana() + amount, getMaxMana(player));
        manaData.setCurrentMana(newMana);
        updateMana(player);
    }
    
    public void setMana(Player player, int amount) {
        ManaData manaData = getManaData(player.getUniqueId());
        manaData.setCurrentMana(Math.min(amount, getMaxMana(player)));
        updateMana(player);
    }
    
    public int getCurrentMana(Player player) {
        return getManaData(player.getUniqueId()).getCurrentMana();
    }
    
    public int getMaxMana(Player player) {
        return config.getBaseMana() + (player.getLevel() * config.getManaPerLevel());
    }
    
    public float getManaPercentage(Player player) {
        return (float) getCurrentMana(player) / getMaxMana(player);
    }
    
    private ManaData getManaData(UUID playerId) {
        return playerMana.computeIfAbsent(playerId, k -> new ManaData(config.getBaseMana()));
    }
    
    public void tick() {
        // Only regenerate mana every interval (like Fabric version)
        tickCounter++;
        if (tickCounter < config.getManaRegenerationInterval()) {
            return;
        }
        tickCounter = 0;
        
        // Regenerate mana for all online players
        for (Player player : org.bukkit.Bukkit.getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            ManaData manaData = playerMana.get(playerId);
            
            if (manaData != null) {
                int currentMana = manaData.getCurrentMana();
                int maxMana = getMaxMana(player);
                
                if (currentMana < maxMana) {
                    int newMana = Math.min(currentMana + config.getManaRegenerationRate(), maxMana);
                    manaData.setCurrentMana(newMana);
                    manaData.setLastRegenerationTime(System.currentTimeMillis());
                    
                    // Send update to client
                    updateMana(player);
                    
                    MagicSystemPlugin.getInstance().getLogger().fine("Regenerated mana for " + player.getName() + ": " + currentMana + " -> " + newMana);
                }
            }
        }
    }
    
    private void updateMana(Player player) {
        // Internal method for mana changes - just update the display
        updateManaDisplay(player);
        
        ManaData manaData = getManaData(player.getUniqueId());
        int currentMana = manaData.getCurrentMana();
        int maxMana = getMaxMana(player);
        MagicSystemPlugin.getInstance().getLogger().fine("Updated mana for player " + player.getName() + ": " + currentMana + "/" + maxMana);
    }
    
    public void updateManaDisplay(Player player) {
        // Public method to update mana display - called continuously
        ManaData manaData = getManaData(player.getUniqueId());
        int currentMana = manaData.getCurrentMana();
        int maxMana = getMaxMana(player);
        
        // Choose display method based on DISPLAY_MODE
        switch (DISPLAY_MODE.toLowerCase()) {
            case "bossbar" -> ManaBossBar.updateManaBar(player, currentMana, maxMana);
            case "scoreboard" -> updateManaScoreboard(player, currentMana, maxMana);
            case "actionbar" -> {
                String manaBar = createManaBar(currentMana, maxMana);
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(manaBar));
            }
            default -> {
                // Default to boss bar
                ManaBossBar.updateManaBar(player, currentMana, maxMana);
            }
        }
    }
    
    private void updateManaScoreboard(Player player, int currentMana, int maxMana) {
        ScoreboardManager manager = org.bukkit.Bukkit.getScoreboardManager();
        if (manager == null) return;
        
        Scoreboard scoreboard = player.getScoreboard();
        if (scoreboard == manager.getMainScoreboard()) {
            // Create a new scoreboard for this player
            scoreboard = manager.getNewScoreboard();
            player.setScoreboard(scoreboard);
        }
        
        // Remove existing mana objective if it exists
        Objective existing = scoreboard.getObjective("mana");
        if (existing != null) {
            existing.unregister();
        }
        
        // Create new mana objective
        Objective objective = scoreboard.registerNewObjective("mana", "dummy", ChatColor.BLUE + "✦ Mana");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        
        // Create visual mana bar
        String manaBar = createManaBar(currentMana, maxMana);
        Score barScore = objective.getScore(manaBar);
        barScore.setScore(2);
        
        // Show current/max numbers
        String numbers = ChatColor.WHITE + "" + currentMana + "/" + maxMana;
        Score numberScore = objective.getScore(numbers);
        numberScore.setScore(1);
        
        // Add empty line for spacing
        Score emptyScore = objective.getScore(" ");
        emptyScore.setScore(0);
    }
    
    private String createManaBar(int current, int max) {
        // Create a visual mana bar matching health bar width (20 characters)
        // Use dynamic pip count like Fabric: 1 pip per 10 max mana, rounded up
        int totalPips = Math.max(1, (int) Math.ceil(max / 10.0));
        int filledPips = (int) Math.round((double) current / max * totalPips);
        
        StringBuilder bar = new StringBuilder();
        bar.append(ChatColor.BLUE);
        
        for (int i = 0; i < totalPips; i++) {
            if (i < filledPips) {
                bar.append("❚"); // Filled blue bar (thinner than ⬛)
            } else {
                bar.append(ChatColor.DARK_GRAY + "❚"); // Empty dark gray
            }
        }
        
        // Don't show text numbers - just the visual bar like health
        return bar.toString();
    }
    
    public void onPlayerJoin(Player player) {
        ManaData manaData = getManaData(player.getUniqueId());
        manaData.setCurrentMana(getMaxMana(player)); // Full mana on join
        updateMana(player);
        MagicSystemPlugin.getInstance().getLogger().info("Player " + player.getName() + " joined with " + manaData.getCurrentMana() + "/" + getMaxMana(player) + " mana");
    }
    
    public void onPlayerLeave(Player player) {
        // Clean up player data to prevent memory leaks
        UUID playerId = player.getUniqueId();
        playerMana.remove(playerId);
        
        // Clean up boss bar if using that display mode
        if ("bossbar".equals(DISPLAY_MODE.toLowerCase())) {
            ManaBossBar.removeManaBar(player);
        }
        
        MagicSystemPlugin.getInstance().getLogger().info("Player " + player.getName() + " left, cleaned up mana data");
    }
    
    public void onPlayerRespawn(Player player) {
        // Reset mana to 100 upon respawn (after death)
        ManaData manaData = getManaData(player.getUniqueId());
        manaData.setCurrentMana(100);
        updateMana(player);
        MagicSystemPlugin.getInstance().getLogger().info("Player " + player.getName() + " respawned, mana reset to 100");
    }
}
