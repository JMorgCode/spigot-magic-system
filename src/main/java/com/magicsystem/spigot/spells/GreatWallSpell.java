package com.magicsystem.spigot.spells;

import com.magicsystem.spigot.effects.WallManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Great Wall spell that matches the Fabric version with configurable parameters and animation.
 */
public class GreatWallSpell extends Spell {
    private final int width;
    private final int height;
    private final int range;
    private final int riseTicks;
    private final int holdTicks;
    private final boolean allowReplace;
    private final Material material;

    public GreatWallSpell() {
        // Default values matching Fabric version
        this.manaCost = 40;
        this.cooldown = 10000; // 10 seconds
        this.requiresTarget = true;
        this.width = 7;
        this.height = 4;
        this.range = 20;
        this.riseTicks = 20;
        this.holdTicks = 100;
        this.allowReplace = true;
        this.material = Material.GRAVEL;
    }

    @Override
    public boolean cast(Player player) {
        try {
            World world = player.getWorld();

            // Raycast up to configured range
            Location start = player.getEyeLocation();
            Vector dir = player.getLocation().getDirection().normalize();
            RayTraceResult hit = world.rayTraceBlocks(start, dir, range);
            
            if (hit == null || hit.getHitBlock() == null) {
                player.sendMessage("§cNo valid ground in sight.");
                return false;
            }

            Location target = hit.getHitBlock().getLocation().add(0, 1, 0);

            // Align wall perpendicular to player's facing
            Vector facing = player.getLocation().getDirection();
            boolean alongX = Math.abs(facing.getX()) < Math.abs(facing.getZ());

            int half = width / 2;
            List<Location> planned = new ArrayList<>();
            
            // Keep a level top height across the wall
            int topY = target.getBlockY() + (height - 1);
            for (int dx = -half; dx <= half; dx++) {
                int x = alongX ? target.getBlockX() + dx : target.getBlockX();
                int z = alongX ? target.getBlockZ() : target.getBlockZ() + dx;

                // Desired bottom for the visible wall (keeps top level)
                int bottomDesired = topY - (height - 1);

                // Fill below the desired bottom if there is a gap (so gravel doesn't drop and over-stack)
                int scanY = bottomDesired - 1;
                int worldBottom = world.getMinHeight();
                while (scanY >= worldBottom && world.getBlockAt(x, scanY, z).getType() == Material.AIR) {
                    scanY--;
                }
                int fillStartY = scanY + 1; // first air above solid (or bottom)

                // Add fill blocks beneath bottomDesired (do not count towards wall height)
                for (int fy = fillStartY; fy < bottomDesired; fy++) {
                    planned.add(new Location(world, x, fy, z));
                }

                // Add the actual wall blocks from bottomDesired up to topY (height tall)
                for (int wy = bottomDesired; wy <= topY; wy++) {
                    planned.add(new Location(world, x, wy, z));
                }
            }

            // Casting sound
            world.playSound(target, Sound.BLOCK_GRAVEL_PLACE, 1.0f, 1.0f);

            // Create wall with configured material and replacement policy
            WallManager.create(world, planned, width, height, riseTicks, holdTicks, target, material, allowReplace);
            player.sendMessage("§aCast Great Wall!");
            return true;
        } catch (Exception e) {
            player.sendMessage("§cInternal error");
            return false;
        }
    }
}
