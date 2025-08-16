package com.magicsystem.spigot.commands;

import com.magicsystem.spigot.spells.SpellManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CastCommand implements CommandExecutor {
    private final SpellManager spellManager;
    
    public CastCommand(SpellManager spellManager) {
        this.spellManager = spellManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length < 1) {
            player.sendMessage("§cUsage: /cast <spell>");
            return true;
        }
        
        String spellId = args[0].toLowerCase();
        spellManager.castSpell(player, spellId);
        
        return true;
    }
}
