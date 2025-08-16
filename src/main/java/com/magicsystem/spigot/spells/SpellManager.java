package com.magicsystem.spigot.spells;

import com.magicsystem.spigot.config.MagicSystemConfig;
import com.magicsystem.spigot.mana.ManaManager;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpellManager {
    private final MagicSystemConfig config;
    private final ManaManager manaManager;
    private final Map<String, Spell> spells = new HashMap<>();
    private final Map<UUID, Map<String, Long>> playerCooldowns = new HashMap<>();
    private final Map<UUID, Long> lastCastTimes = new HashMap<>();
    private static final int MIN_CAST_INTERVAL_MS = 100;
    
    public SpellManager(MagicSystemConfig config, ManaManager manaManager) {
        this.config = config;
        this.manaManager = manaManager;
        registerSpells();
    }
    
    private void registerSpells() {
        // Register basic spells
        spells.put("fireball", new FireballSpell());
        spells.put("safedescent", new SafeDescentSpell());
        spells.put("greatwall", new GreatWallSpell());
    }
    
    public boolean castSpell(Player player, String spellId) {
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        
        // Rate limiting check
        Long lastCastTime = lastCastTimes.get(playerId);
        if (lastCastTime != null && (currentTime - lastCastTime) < MIN_CAST_INTERVAL_MS) {
            player.sendMessage("§cYou're casting too quickly!");
            return false;
        }
        
        Spell spell = spells.get(spellId);
        if (spell == null) {
            player.sendMessage("§cUnknown spell: " + spellId);
            return false;
        }
        
        // Check cooldown
        if (config.isEnableSpellCooldowns() && isOnCooldown(playerId, spellId, spell.getCooldown())) {
            player.sendMessage("§cSpell is on cooldown!");
            return false;
        }
        
        // Check mana
        if (config.isEnableManaCosts() && !manaManager.hasMana(player, spell.getManaCost())) {
            player.sendMessage("§cNot enough mana!");
            return false;
        }
        
        // Cast the spell
        if (spell.cast(player)) {
            lastCastTimes.put(playerId, currentTime);
            
            // Consume mana
            if (config.isEnableManaCosts()) {
                manaManager.consumeMana(player, spell.getManaCost());
            }
            
            // Set cooldown
            if (config.isEnableSpellCooldowns()) {
                setCooldown(playerId, spellId, spell.getCooldown());
            }
            
            player.sendMessage("§aCast " + spellId + "!");
            return true;
        }
        
        return false;
    }
    
    private boolean isOnCooldown(UUID playerId, String spellId, long cooldownMs) {
        Map<String, Long> playerSpells = playerCooldowns.get(playerId);
        if (playerSpells == null) return false;
        
        Long lastCast = playerSpells.get(spellId);
        if (lastCast == null) return false;
        
        return (System.currentTimeMillis() - lastCast) < cooldownMs;
    }
    
    private void setCooldown(UUID playerId, String spellId, long cooldownMs) {
        playerCooldowns.computeIfAbsent(playerId, k -> new HashMap<>())
                      .put(spellId, System.currentTimeMillis());
    }
}
