package com.magicsystem.spigot.effects;

import com.magicsystem.spigot.MagicSystemPlugin;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages custom projectile effects, damage, and tracking like the Fabric version
 */
public final class ProjectileEffectsManager {
    private static final Map<UUID, TrackedProjectile> tracked = new HashMap<>();

    // Default trajectory tuning (matching Fabric)
    private static final double DEFAULT_GRAVITY_PER_TICK = 0.01;
    private static final double DEFAULT_DRAG = 0.996;
    private static final int DEFAULT_MAX_LIFETIME_TICKS = 120;

    private ProjectileEffectsManager() {}

    public static void trackProjectile(Entity entity, float baseDamage, float directHitRadius, float areaDamageRadius, float knockbackStrength) {
        if (entity == null || !(entity instanceof Projectile)) return;
        
        TrackedProjectile tp = new TrackedProjectile(
            entity.getUniqueId(),
            entity.getWorld(),
            entity.getLocation().toVector(),
            baseDamage,
            directHitRadius,
            areaDamageRadius,
            knockbackStrength,
            DEFAULT_GRAVITY_PER_TICK,
            DEFAULT_DRAG,
            DEFAULT_MAX_LIFETIME_TICKS
        );
        
        tracked.put(entity.getUniqueId(), tp);
        tp.start();
    }

    public static void tick() {
        if (tracked.isEmpty()) return;
        Iterator<Map.Entry<UUID, TrackedProjectile>> it = tracked.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, TrackedProjectile> e = it.next();
            TrackedProjectile tp = e.getValue();
            
            if (tp.isFinished()) {
                it.remove();
            }
        }
    }

    private static class TrackedProjectile {
        final UUID id;
        final World world;
        final float baseDamage;
        final float directHitRadius;
        final float areaDamageRadius;
        final float knockbackStrength;
        final double gravityPerTick;
        final double drag;
        final int maxLifetimeTicks;
        Vector lastPos;
        int ticks = 0;
        BukkitRunnable task;
        boolean finished = false;

        TrackedProjectile(UUID id, World world, Vector lastPos, float baseDamage, float directHitRadius, 
                         float areaDamageRadius, float knockbackStrength, double gravityPerTick, 
                         double drag, int maxLifetimeTicks) {
            this.id = id;
            this.world = world;
            this.lastPos = lastPos;
            this.baseDamage = baseDamage;
            this.directHitRadius = directHitRadius;
            this.areaDamageRadius = areaDamageRadius;
            this.knockbackStrength = knockbackStrength;
            this.gravityPerTick = gravityPerTick;
            this.drag = drag;
            this.maxLifetimeTicks = maxLifetimeTicks;
        }

        void start() {
            task = new BukkitRunnable() {
                @Override
                public void run() {
                    Entity entity = null;
                    for (Entity e : world.getEntities()) {
                        if (e.getUniqueId().equals(id)) {
                            entity = e;
                            break;
                        }
                    }
                    
                    if (entity != null && entity.isValid() && !entity.isDead()) {
                        // Apply arc: gravity and drag (matching Fabric)
                        Vector velocity = entity.getVelocity();
                        Vector newVelocity = new Vector(
                            velocity.getX() * drag,
                            (velocity.getY() - gravityPerTick) * drag,
                            velocity.getZ() * drag
                        );
                        entity.setVelocity(newVelocity);

                        // Trail particles and lifetime handling
                        Vector currentPos = entity.getLocation().toVector();
                        spawnTrail(lastPos, currentPos);
                        lastPos = currentPos;

                        ticks++;
                        if (ticks > maxLifetimeTicks) {
                            // Timed-out: explode and remove
                            spawnImpact(entity.getLocation());
                            entity.remove();
                            finished = true;
                            this.cancel();
                        }
                    } else {
                        // Impact occurred or despawned: spawn explosion effects at last known pos
                        if (lastPos != null) {
                            spawnImpact(new Location(world, lastPos.getX(), lastPos.getY(), lastPos.getZ()));
                        }
                        finished = true;
                        this.cancel();
                    }
                }
            };
            task.runTaskTimer(MagicSystemPlugin.getInstance(), 1L, 1L);
        }

        private void spawnTrail(Vector from, Vector to) {
            if (from == null || to == null) {
                if (to != null) {
                    world.spawnParticle(Particle.FLAME, to.getX(), to.getY(), to.getZ(), 6, 0.03, 0.03, 0.03, 0.01);
                    world.spawnParticle(Particle.SMOKE, to.getX(), to.getY(), to.getZ(), 3, 0.03, 0.03, 0.03, 0.01);
                }
                return;
            }
            
            double dx = to.getX() - from.getX();
            double dy = to.getY() - from.getY();
            double dz = to.getZ() - from.getZ();
            int steps = Math.max(3, (int)(from.distance(to) * 10));
            
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double px = from.getX() + dx * t;
                double py = from.getY() + dy * t;
                double pz = from.getZ() + dz * t;
                world.spawnParticle(Particle.FLAME, px, py, pz, 1, 0.02, 0.02, 0.02, 0.01);
                if ((i % 2) == 0) {
                    world.spawnParticle(Particle.SMOKE, px, py, pz, 1, 0.02, 0.02, 0.02, 0.005);
                }
            }
        }

        private void spawnImpact(Location pos) {
            // Visual explosion (matching Fabric effects)
            world.spawnParticle(Particle.EXPLOSION, pos.getX(), pos.getY(), pos.getZ(), 1, 0, 0, 0, 0);
            world.spawnParticle(Particle.EXPLOSION_EMITTER, pos.getX(), pos.getY(), pos.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            world.spawnParticle(Particle.DRIPPING_LAVA, pos.getX(), pos.getY(), pos.getZ(), 12, 0.25, 0.25, 0.25, 0.02);
            world.playSound(pos, Sound.ENTITY_GENERIC_EXPLODE, 0.9f, 1.1f);

            // Apply AoE damage with spell-specific zones (matching Fabric)
            Collection<LivingEntity> entities = world.getNearbyEntities(pos, areaDamageRadius, areaDamageRadius, areaDamageRadius)
                .stream()
                .filter(e -> e instanceof LivingEntity)
                .map(e -> (LivingEntity) e)
                .collect(Collectors.toList());
            
            for (LivingEntity le : entities) {
                double dist = le.getLocation().distance(pos);
                float dmg;
                float finalKnockback;
                
                if (dist <= directHitRadius) {
                    // Direct hit zone: full damage
                    dmg = baseDamage;
                    finalKnockback = knockbackStrength;
                } else if (dist <= areaDamageRadius) {
                    // Area damage zone: falloff from 75% to 25%
                    float falloffFactor = (float)(1.0 - ((dist - directHitRadius) / (areaDamageRadius - directHitRadius)));
                    dmg = baseDamage * (0.25f + 0.5f * falloffFactor); // 25% to 75% damage
                    finalKnockback = knockbackStrength * (0.4f + 0.6f * falloffFactor); // Reduced knockback in outer zone
                } else {
                    continue; // Outside damage range
                }
                
                le.damage(dmg);
                le.setFireTicks(60); // 3 seconds of fire (60 ticks)
                
                // Apply knockback scaled by zone (matching Fabric)
                Vector direction = le.getLocation().toVector().subtract(pos.toVector()).normalize();
                if (direction.lengthSquared() == 0) {
                    direction = new Vector(1, 0, 0); // Fallback direction
                }
                
                Vector knockback = direction.multiply(finalKnockback * 1.2);
                le.setVelocity(le.getVelocity().add(knockback));
            }
        }

        boolean isFinished() {
            return finished;
        }
    }
}
