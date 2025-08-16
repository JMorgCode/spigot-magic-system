package com.magicsystem.spigot.spells;

import org.bukkit.entity.Player;

public abstract class Spell {
    protected int manaCost;
    protected long cooldown;
    protected boolean requiresTarget;
    
    public abstract boolean cast(Player player);
    
    public int getManaCost() {
        return manaCost;
    }
    
    public long getCooldown() {
        return cooldown;
    }
    
    public boolean getRequiresTarget() {
        return requiresTarget;
    }
}
