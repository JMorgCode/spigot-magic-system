package com.magicsystem.spigot.spells;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class SafeDescentSpell extends Spell {
    
    public SafeDescentSpell() {
        // Match Fabric default values
        this.manaCost = 50;
        this.cooldown = 40000; // 40 seconds
        this.requiresTarget = false;
    }
    
    @Override
    public boolean cast(Player player) {
        try {
            // Apply Slow Falling effect for 30 seconds (600 ticks)
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 600, 0));
            
            // Play cast sound (matching Fabric)
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 0.9f, 1.0f);
            
            // Cast particles (matching Fabric castParticleCount: 24)
            player.getWorld().spawnParticle(Particle.ENCHANT, 
                                           player.getLocation().add(0, 1, 0), 
                                           24, 0.5, 0.5, 0.5, 0.1);
            
            return true;
        } catch (Exception e) {
            player.sendMessage("§cInternal error");
            return false;
        }
    }
}
