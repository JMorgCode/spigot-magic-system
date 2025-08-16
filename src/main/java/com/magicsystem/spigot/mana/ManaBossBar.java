package com.magicsystem.spigot.mana;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Alternative mana display using boss bars at the top of the screen
 */
public class ManaBossBar {
    private static final Map<UUID, BossBar> playerBossBars = new HashMap<>();
    
    public static void updateManaBar(Player player, int currentMana, int maxMana) {
        UUID playerId = player.getUniqueId();
        BossBar bossBar = playerBossBars.get(playerId);
        
        if (bossBar == null) {
            // Create new boss bar for this player
            bossBar = Bukkit.createBossBar("", BarColor.BLUE, BarStyle.SEGMENTED_10);
            bossBar.addPlayer(player);
            playerBossBars.put(playerId, bossBar);
        }
        
        // Update boss bar content
        double progress = maxMana > 0 ? (double) currentMana / maxMana : 0.0;
        progress = Math.max(0.0, Math.min(1.0, progress)); // Clamp between 0 and 1
        
        String title = "§b⚡ Mana: §f" + currentMana + "§7/§f" + maxMana;
        
        bossBar.setTitle(title);
        bossBar.setProgress(progress);
        bossBar.setVisible(true);
    }
    
    public static void removeManaBar(Player player) {
        UUID playerId = player.getUniqueId();
        BossBar bossBar = playerBossBars.remove(playerId);
        if (bossBar != null) {
            bossBar.removeAll();
        }
    }
    
    public static void hideAllBars() {
        for (BossBar bar : playerBossBars.values()) {
            bar.removeAll();
        }
        playerBossBars.clear();
    }
}
