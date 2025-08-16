package com.magicsystem.spigot.effects;

import com.magicsystem.spigot.MagicSystemPlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

/**
 * Manages temporary walls (Great Wall spell). Handles rise animation and timed dissolve.
 */
public final class WallManager {
    private static final List<WallInstance> ACTIVE = new ArrayList<>();

    private WallManager() {}

    public static void create(World world, List<Location> positions, int width, int height,
                              int riseTicks, int holdTicks, Location center, Material material, boolean allowReplace) {
        if (positions == null || positions.isEmpty()) return;
        
        WallInstance wall = new WallInstance(world, positions, width, height, riseTicks, holdTicks, center, material, allowReplace);
        ACTIVE.add(wall);
        wall.start();
    }

    public static void tick() {
        if (ACTIVE.isEmpty()) return;
        Iterator<WallInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            WallInstance w = it.next();
            if (w.isFinished()) {
                it.remove();
            }
        }
    }

    private static final class WallInstance {
        final World world;
        final List<Location> positions;
        final int width;
        final int height;
        final int riseTicks;
        final int holdTicks;
        final Location center;
        final Map<Location, Integer> baseY = new HashMap<>();
        final Map<Location, Material> replaced = new HashMap<>();
        final Material material;
        final boolean allowReplace;
        private BukkitRunnable currentTask;
        private boolean finished = false;

        WallInstance(World world, List<Location> positions, int width, int height, int riseTicks, int holdTicks, 
                     Location center, Material material, boolean allowReplace) {
            this.world = world;
            this.positions = positions;
            this.width = width;
            this.height = height;
            this.riseTicks = Math.max(1, riseTicks);
            this.holdTicks = Math.max(0, holdTicks);
            this.center = center;
            this.material = material;
            this.allowReplace = allowReplace;
            
            // Compute baseY per column (x,z)
            for (Location pos : positions) {
                Location key = new Location(world, pos.getBlockX(), 0, pos.getBlockZ());
                baseY.merge(key, pos.getBlockY(), Math::min);
            }
        }

        void start() {
            currentTask = new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    ticks++;

                    // Phase 1: Rise animation over riseTicks
                    if (ticks <= riseTicks) {
                        int layersToPlace = Math.max(1, (int) Math.ceil((height * (ticks / (double) riseTicks))));
                        placeLayers(layersToPlace);
                        if (ticks % 5 == 0) {
                            world.playSound(center, Sound.BLOCK_STONE_STEP, 0.7f, 1.0f);
                        }
                    } else if (ticks <= riseTicks + holdTicks) {
                        // Ensure fully placed
                        placeLayers(height);
                        // Ambient effects
                        if ((ticks % 5) == 0) {
                            randomAmbient();
                        }
                    } else {
                        // Dissolve
                        dissolve();
                        finished = true;
                        this.cancel();
                    }
                }
            };
            currentTask.runTaskTimer(MagicSystemPlugin.getInstance(), 1L, 1L);
        }

        private void placeLayers(int layers) {
            for (Location pos : positions) {
                Location key = new Location(world, pos.getBlockX(), 0, pos.getBlockZ());
                int baseYValue = baseY.getOrDefault(key, pos.getBlockY());
                int layerIndex = pos.getBlockY() - baseYValue;
                
                if (layerIndex < layers) {
                    Block block = world.getBlockAt(pos);
                    Material current = block.getType();
                    
                    if (current == Material.AIR) {
                        block.setType(material);
                    } else if (current == material) {
                        // Already our wall block; do nothing
                    } else if (allowReplace) {
                        // Override non-air but remember original only once
                        if (!replaced.containsKey(pos)) {
                            replaced.put(pos, current);
                        }
                        block.setType(material);
                    } else {
                        // Not allowed to replace; skip this block
                        continue;
                    }
                    
                    // Rise particles
                    world.spawnParticle(Particle.CRIT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 
                                      3, 0.1, 0.1, 0.1, 0.02);
                }
            }
        }

        private void randomAmbient() {
            Random rand = new Random();
            for (Location pos : positions) {
                if (rand.nextFloat() < 0.10f) {
                    world.spawnParticle(Particle.SMOKE, 
                                      pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 
                                      1, 0.02, 0.05, 0.02, 0.01);
                    if (rand.nextFloat() < 0.05f) {
                        world.playSound(pos, Sound.BLOCK_GRAVEL_STEP, 0.5f, 1.0f);
                    }
                }
            }
        }

        private void dissolve() {
            // Center dissolve sound
            world.playSound(center, Sound.BLOCK_STONE_BREAK, 1.0f, 1.0f);
            
            for (Location pos : positions) {
                Block block = world.getBlockAt(pos);
                if (block.getType() == material) {
                    // Restore replaced block if any; else air
                    Material original = replaced.get(pos);
                    if (original != null) {
                        block.setType(original);
                    } else {
                        block.setType(Material.AIR);
                    }
                    
                    world.spawnParticle(Particle.CRIT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 
                                      6, 0.15, 0.15, 0.15, 0.02);
                    world.spawnParticle(Particle.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 
                                       2, 0.10, 0.10, 0.10, 0.01);
                }
            }
        }

        boolean isFinished() {
            return finished;
        }
    }
}
