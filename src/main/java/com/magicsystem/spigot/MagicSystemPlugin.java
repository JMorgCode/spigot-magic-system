package com.magicsystem.spigot;

import com.magicsystem.spigot.commands.CastCommand;
import com.magicsystem.spigot.commands.ManaCommand;
import com.magicsystem.spigot.config.MagicSystemConfig;
import com.magicsystem.spigot.effects.ProjectileEffectsManager;
import com.magicsystem.spigot.effects.WallManager;
import com.magicsystem.spigot.mana.ManaManager;
import com.magicsystem.spigot.spells.SpellManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

public class MagicSystemPlugin extends JavaPlugin implements Listener {
    private static MagicSystemPlugin instance;
    private MagicSystemConfig config;
    private ManaManager manaManager;
    private SpellManager spellManager;

    @Override
    public void onEnable() {
        instance = this;
        getLogger().info("Initializing Magic System plugin");
        
        // Load configuration
        config = new MagicSystemConfig(this);
        config.load();
        
        // Initialize managers
        manaManager = new ManaManager(config);
        spellManager = new SpellManager(config, manaManager);
        
        // Register commands
        getCommand("cast").setExecutor(new CastCommand(spellManager));
        getCommand("mana").setExecutor(new ManaCommand(manaManager));
        
        // Register events
        getServer().getPluginManager().registerEvents(this, this);
        
        // Start main tick task (every tick)
        new BukkitRunnable() {
            @Override
            public void run() {
                manaManager.tick();
                WallManager.tick();
                ProjectileEffectsManager.tick();
            }
        }.runTaskTimer(this, 1L, 1L); // Run every tick
        
        // Start mana HUD update task (every 10 ticks = 0.5 seconds)
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    manaManager.updateManaDisplay(player);
                }
            }
        }.runTaskTimer(this, 1L, 10L); // Update HUD every 0.5 seconds
        
        getLogger().info("Magic System plugin enabled");
    }

    @Override
    public void onDisable() {
        getLogger().info("Magic System plugin disabled");
    }
    
    public static MagicSystemPlugin getInstance() {
        return instance;
    }
    
    public MagicSystemConfig getMagicConfig() {
        return config;
    }
    
    public ManaManager getManaManager() {
        return manaManager;
    }
    
    public SpellManager getSpellManager() {
        return spellManager;
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        manaManager.onPlayerJoin(event.getPlayer());
    }
    
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        manaManager.onPlayerLeave(event.getPlayer());
    }
    
    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        // Delay mana reset by 1 tick to ensure player is fully respawned
        getServer().getScheduler().runTaskLater(this, () -> {
            manaManager.onPlayerRespawn(event.getPlayer());
        }, 1L);
    }
}
