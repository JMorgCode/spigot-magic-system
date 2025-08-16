package com.magicsystem.spigot.spells;

import com.magicsystem.spigot.effects.ProjectileEffectsManager;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class FireballSpell extends Spell {
    
    public FireballSpell() {
        // Match Fabric default values exactly
        this.manaCost = 20;
        this.cooldown = 2000; // 2 seconds
        this.requiresTarget = false;
    }
    
    @Override
    public boolean cast(Player player) {
        try {
            Vector dir = player.getLocation().getDirection().normalize();
            Location startPos = player.getEyeLocation().add(dir.multiply(1.2));

            // Play cast sound (matching Fabric)
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.9f, 1.0f);

            // Create large fireball (no block damage)
            Fireball fireball = player.getWorld().spawn(startPos, Fireball.class);
            fireball.setVelocity(dir.multiply(1.0)); // Match Fabric velocity: 1.0
            fireball.setYield(0.0f); // No explosion damage
            fireball.setIsIncendiary(false); // No fire spread
            
            // Track with custom effects system (matching Fabric parameters)
            // From SpellRegistry defaults: damage: 16.0, directHitRadius: 0.5, areaDamageRadius: 2.5, knockbackStrength: 2.0
            ProjectileEffectsManager.trackProjectile(
                fireball,
                16.0f,  // baseDamage
                0.5f,   // directHitRadius  
                2.5f,   // areaDamageRadius
                2.0f    // knockbackStrength
            );
            
            return true;
        } catch (Exception e) {
            player.sendMessage("§cInternal error");
            return false;
        }
    }
}
