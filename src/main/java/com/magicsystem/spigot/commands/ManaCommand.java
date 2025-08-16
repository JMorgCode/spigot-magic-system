package com.magicsystem.spigot.commands;

import com.magicsystem.spigot.mana.ManaManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ManaCommand implements CommandExecutor {
    private final ManaManager manaManager;
    
    public ManaCommand(ManaManager manaManager) {
        this.manaManager = manaManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cThis command can only be used by players!");
                return true;
            }
            
            Player player = (Player) sender;
            int current = manaManager.getCurrentMana(player);
            int max = manaManager.getMaxMana(player);
            player.sendMessage("§bMana: §f" + current + "/" + max);
            return true;
        }
        
        if (args.length == 1) {
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage("§cPlayer not found!");
                return true;
            }
            
            int current = manaManager.getCurrentMana(target);
            int max = manaManager.getMaxMana(target);
            sender.sendMessage("§b" + target.getName() + "'s Mana: §f" + current + "/" + max);
            return true;
        }
        
        if (args.length == 2) {
            if (!sender.hasPermission("magicsystem.mana")) {
                sender.sendMessage("§cYou don't have permission to set mana!");
                return true;
            }
            
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage("§cPlayer not found!");
                return true;
            }
            
            try {
                int amount = Integer.parseInt(args[1]);
                manaManager.setMana(target, amount);
                sender.sendMessage("§aSet " + target.getName() + "'s mana to " + amount);
                target.sendMessage("§aYour mana has been set to " + amount);
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid amount!");
            }
            return true;
        }
        
        sender.sendMessage("§cUsage: /mana [player] [amount]");
        return true;
    }
}
