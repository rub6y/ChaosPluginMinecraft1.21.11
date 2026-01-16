package com.rdmevents.randomEvents;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.bukkit.Location;

import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.*;
import java.util.function.Consumer;

public class ChaosManager {

    private final Plugin plugin;
    private final Random random = new Random();
    private final Map<UUID, BukkitTask> potionTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> chaosTasks = new HashMap<>();

    private final List<Consumer<Player>> chaosEffects = new ArrayList<>();

    private final List<ChaosEvent> chaosEvents = new ArrayList<>();

    private final List<ConfiguredPotion> configuredPotions = new ArrayList<>();
    private final List<ConfiguredPotion> configuredSuperPotions = new ArrayList<>();

    public ChaosManager(Plugin plugin) {
        this.plugin = plugin;
        loadTiming();
        loadPotions();
        registerChaosEffects();
    }

    private int minDelayChaosSeconds;
    private int maxDelayChaosSeconds;

    private int minDelayPotionSeconds;
    private int maxDelayPotionSeconds;

    private int superPotionChance;

    private int comboChaosChance;
    private int comboPotionChance;

    private void loadTiming() {
        minDelayChaosSeconds = plugin.getConfig().getInt("timing.Chaos.min_seconds", 15);
        maxDelayChaosSeconds = plugin.getConfig().getInt("timing.Chaos.max_seconds", 60);

        comboChaosChance = plugin.getConfig().getInt("timing.Chaos.combo_chance", 0);

        if (comboChaosChance > 100) comboChaosChance = 100;
        if (comboChaosChance < 1) comboChaosChance = 0;

        if (minDelayChaosSeconds < 1) minDelayChaosSeconds = 1;
        if (maxDelayChaosSeconds < minDelayChaosSeconds) {
            maxDelayChaosSeconds = minDelayChaosSeconds;
        }

        plugin.getLogger().info(
                "Chaos timing: " + minDelayChaosSeconds + "–" + maxDelayChaosSeconds + " seconds"
        );

        plugin.getLogger().info(
            "Chaos combo with " + comboChaosChance + "% probability"
        );


        minDelayPotionSeconds = plugin.getConfig().getInt("timing.Potion.min_seconds", 15);
        maxDelayPotionSeconds = plugin.getConfig().getInt("timing.Potion.max_seconds", 60);

        comboPotionChance = plugin.getConfig().getInt("timing.Potion.combo_chance", 0);

        superPotionChance = plugin.getConfig().getInt("timing.Potion.super_chance", 10);

        if (superPotionChance < 0) superPotionChance = 0;
        if (superPotionChance > 100) superPotionChance = 100;

        if (comboPotionChance > 100) comboPotionChance = 100;
        if (comboPotionChance < 1) comboPotionChance = 0;

        if (minDelayPotionSeconds < 1) minDelayPotionSeconds = 1;
        if (maxDelayPotionSeconds < minDelayPotionSeconds) {
            maxDelayPotionSeconds = minDelayPotionSeconds;
        }

        plugin.getLogger().info(
                "Potion timing: " + minDelayPotionSeconds + "–" + maxDelayPotionSeconds + " seconds"
        );

        plugin.getLogger().info(
                "Potion combo with " + comboPotionChance + "% probability"
        );

        plugin.getLogger().info(
                "Super potion chance: " + superPotionChance + "%"
        );

    }

    private void loadPotions() {
        configuredPotions.clear();
        configuredSuperPotions.clear();

        var section = plugin.getConfig().getConfigurationSection("potions.enabled_effects");
        if (section == null) {
            plugin.getLogger().warning("No potion effects configured!");
            return;
        }

        for (String key : section.getKeys(false)) {
            PotionEffectType type = PotionEffectType.getByName(key);
            if (type == null) {
                plugin.getLogger().warning("Unknown potion effect: " + key);
                continue;
            }

            int minDur = section.getInt(key + ".min_duration_seconds", 5);
            int maxDur = section.getInt(key + ".max_duration_seconds", 10);
            int minAmp = section.getInt(key + ".min_amplifier", 0);
            int maxAmp = section.getInt(key + ".max_amplifier", 0);

            if (maxDur < minDur) maxDur = minDur;
            if (maxAmp < minAmp) maxAmp = minAmp;

            configuredPotions.add(new ConfiguredPotion(
                    type, minDur, maxDur, minAmp, maxAmp
            ));
        }

        plugin.getLogger().info(
                "Loaded " + configuredPotions.size() + " potion effects"
        );

        section = plugin.getConfig().getConfigurationSection("super_potions.enabled_effects");

        if (section == null) {
            plugin.getLogger().warning("No potion effects configured!");
            return;
        }

        for (String key : section.getKeys(false)) {
            PotionEffectType type = PotionEffectType.getByName(key);
            if (type == null) {
                plugin.getLogger().warning("Unknown potion effect: " + key);
                continue;
            }

            int minDur = section.getInt(key + ".min_duration_seconds", 5);
            int maxDur = section.getInt(key + ".max_duration_seconds", 10);
            int minAmp = section.getInt(key + ".min_amplifier", 0);
            int maxAmp = section.getInt(key + ".max_amplifier", 0);

            if (maxDur < minDur) maxDur = minDur;
            if (maxAmp < minAmp) maxAmp = minAmp;

            configuredSuperPotions.add(new ConfiguredPotion(
                    type, minDur, maxDur, minAmp, maxAmp
            ));
        }

        plugin.getLogger().info(
                "Loaded " + configuredSuperPotions.size() + " potion effects"
        );
    }

    /* =======================
       Public API
       ======================= */

    public void startChaos(Player player) {
        stopChaos(player);
        schedulePotion(player);
        scheduleChaos(player);
    }

    public void stopChaos(Player player) {
        BukkitTask p = potionTasks.remove(player.getUniqueId());
        if (p != null) p.cancel();

        BukkitTask c = chaosTasks.remove(player.getUniqueId());
        if (c != null) c.cancel();
    }


    /* =======================
       Scheduling
       ======================= */
    private void schedulePotion(Player player) {
        int delaySeconds = minDelayPotionSeconds +
                random.nextInt(maxDelayPotionSeconds - minDelayPotionSeconds + 1);

        long delayTicks = delaySeconds * 20L;

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;

            triggerRandomPotion(player);
            schedulePotion(player);
        }, delayTicks);

        potionTasks.put(player.getUniqueId(), task);
    }

    private void scheduleChaos(Player player) {
        int delaySeconds = minDelayChaosSeconds +
                random.nextInt(maxDelayChaosSeconds - minDelayChaosSeconds + 1);

        long delayTicks = delaySeconds * 20L;

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;

            triggerRandomChaos(player);
            scheduleChaos(player);
        }, delayTicks);

        chaosTasks.put(player.getUniqueId(), task);
    }

    /* =======================
       Chaos selection
       ======================= */

    private void triggerRandomChaos(Player player) {
        int totalWeight = chaosEvents.stream()
                .mapToInt(ChaosEvent::getWeight)
                .sum();

        if (totalWeight <= 0) {
            plugin.getLogger().warning(
                    "No chaos events with positive weight! Check config.yml"
            );
            return;
        }

        // First event (always)
        ChaosEvent first = pickWeightedChaos(totalWeight);
        first.execute(player);

        // Combo roll
        while (true) {
            int roll = random.nextInt(100); // 0–99
            if (roll < comboChaosChance) {

//                player.sendMessage("§c§lCOMBO CHAOS!");

                ChaosEvent second = pickWeightedChaos(totalWeight);
                second.execute(player);
            }else{
                break;
            }
        }
    }

    private void triggerRandomPotion(Player player) {
        boolean useSuper =
                !configuredSuperPotions.isEmpty()
                        && random.nextInt(100) < superPotionChance;

        List<ConfiguredPotion> pool =
                useSuper ? configuredSuperPotions : configuredPotions;

        if (pool.isEmpty()) return;

        ConfiguredPotion potion =
                pool.get(random.nextInt(pool.size()));

        int durationSeconds =
                potion.minDurationSeconds()
                        + random.nextInt(
                        potion.maxDurationSeconds()
                                - potion.minDurationSeconds() + 1
                );

        int amplifier =
                potion.minAmplifier()
                        + random.nextInt(
                        potion.maxAmplifier()
                                - potion.minAmplifier() + 1
                );

        player.addPotionEffect(new PotionEffect(
                potion.type(),
                durationSeconds * 20,
                amplifier
        ));

//        player.sendMessage(
//                useSuper
//                        ? "§5§lYou feel extra strange..."
//                        : "§dYou feel strange..."
//        );
    }

    private ChaosEvent pickWeightedChaos(int totalWeight) {
        int r = random.nextInt(totalWeight);
        int current = 0;

        for (ChaosEvent event : chaosEvents) {
            current += event.getWeight();
            if (r < current) {
                return event;
            }
        }

        // Should never happen, but keeps compiler happy
        return chaosEvents.get(0);
    }

    /* =======================
       Chaos effects
       ======================= */

    private void registerChaosEffects() {

        chaosEvents.clear();

        // Launch player
        addEvent("launch_player", player -> {
            Vector v = player.getLocation().getDirection().multiply(0.5);
            v.setY(1.2);
            player.setVelocity(v);
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1f);

//            player.sendMessage("Flow in the air!");

        });

        // Fake explosion
        addEvent("explosion", player -> {
            player.getWorld().createExplosion(player.getLocation(), 0f, false, false);

            player.sendMessage("BOOM");
        });

        // Drop held item
        addEvent("drop_item", player -> {
            var item = player.getInventory().getItemInMainHand();
            if (!item.getType().isAir()) {
                player.getWorld().dropItemNaturally(player.getLocation(), item.clone());
                player.getInventory().setItemInMainHand(null);
            }

//            player.sendMessage("Whooops");
        });

        // DROP ALL ITEMS
        addEvent("drop_all_items", player -> {
            var world = player.getWorld();
            var loc = player.getLocation();
            var inv = player.getInventory();

            // Drop EVERYTHING once
            for (int i = 0; i < inv.getSize(); i++) {
                var item = inv.getItem(i);
                if (item != null && !item.getType().isAir()) {
                    world.dropItemNaturally(loc, item);
                }
            }

            // Clear inventory completely
            inv.clear();
            inv.setArmorContents(null);
            inv.setItemInOffHand(null);

//            player.sendMessage("§c§lCHAOS! §7Your items scatter everywhere!");
        });

        addEvent("water_trap", player -> {
            var world = player.getWorld();
            var base = player.getLocation().getBlock().getLocation();

            // Place water at player head & feet
            Block block = world.getBlockAt(
                    base.getBlockX(),
                    base.getBlockY() ,
                    base.getBlockZ()
            );

            if (block.getType().isAir()) {
                block.setType(Material.WATER);
            }

//            player.sendMessage("§bWater suddenly surrounds you!");
        });

        addEvent("throw_ender_pearl", player -> {
            var world = player.getWorld();

            // Spawn pearl from eye location
            var pearl = world.spawn(
                    player.getEyeLocation(),
                    org.bukkit.entity.EnderPearl.class
            );

            // Set shooter so teleport applies to the player
            pearl.setShooter(player);

            // Give it forward momentum
            Vector velocity = player.getLocation().getDirection().multiply(1.3);
            pearl.setVelocity(velocity);

            // Sound & message
            player.playSound(player.getLocation(),
                    Sound.ENTITY_ENDER_PEARL_THROW, 1f, 1f);
//            player.sendMessage("§5The pearl takes control!");
        });


        addEvent("real_explosion", player -> {
            var world = player.getWorld();
            var loc = player.getLocation();

            // Temporary immunity
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.RESISTANCE,
                    40,   // 2 seconds
                    10,   // Resistance XI = near-invincible
                    false,
                    false,
                    false
            ));

            player.setVelocity(new Vector(0, 0, 0));

            // REAL explosion (block damage ON)
            world.createExplosion(
                    loc,
                    4.0f,   // power
                    false,  // set true if you want fire
                    true    // block damage
            );

            player.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1f);
//            player.sendMessage("§cBOOM! §7For real this time!.");
        });

        addEvent("spawn_creeper", player -> {
            var world = player.getWorld();
            var base = player.getLocation().getBlock().getLocation();

            List<Location> validSpots = new ArrayList<>();

            int px = base.getBlockX();
            int py = base.getBlockY();
            int pz = base.getBlockZ();

            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {

                    // Skip player's own block
                    if (dx == 0 && dz == 0) continue;

                    int x = px + dx;
                    int z = pz + dz;

                    Block ground = world.getBlockAt(x, py - 1, z);
                    Block feet   = world.getBlockAt(x, py, z);
                    Block head   = world.getBlockAt(x, py + 1, z);

                    // Valid spawn check
                    if (!ground.getType().isSolid()) continue;
                    if (!feet.getType().isAir()) continue;
                    if (!head.getType().isAir()) continue;

                    validSpots.add(new Location(world, x + 0.5, py, z + 0.5));
                }
            }

            Location spawnLoc;

            if (validSpots.isEmpty()) {
                spawnLoc = player.getLocation();
            } else {
                spawnLoc = validSpots.get(
                        random.nextInt(validSpots.size())
                );
            }

            var creeper = (org.bukkit.entity.Creeper) world.spawnEntity(
                    spawnLoc,
                    org.bukkit.entity.EntityType.CREEPER
            );

            creeper.setTarget(player);

            world.playSound(spawnLoc,
                    Sound.ENTITY_CREEPER_PRIMED, 1f, 1f);

//            player.sendMessage("§aSomething spawns nearby...");
        });

        addEvent("lightning_strike", player -> {
            var world = player.getWorld();
            var loc = player.getLocation();

            world.strikeLightning(loc);

            player.playSound(loc,
                    Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1f, 1f);

//            player.sendMessage("§e⚡ Thunder crashes from above!");
        });

        addEvent("falling_anvil", player -> {
            var world = player.getWorld();
            var base = player.getLocation();

            int maxHeight = world.getMaxHeight() - 1;
            int startY = base.getBlockY();

            // Find first solid block above player
            int y = startY;
            while (y < maxHeight) {
                Block block = world.getBlockAt(
                        base.getBlockX(),
                        y,
                        base.getBlockZ()
                );

                if (!block.getType().isAir()) {
                    break;
                }
                y++;
            }

            // Spawn anvil just below ceiling (or fallback above player)
            int spawnY = Math.min(Math.max(startY + 3, y - 1), startY + 10);

            var spawnLoc = base.clone().add(0, spawnY - startY, 0);

            Block block = world.getBlockAt(spawnLoc);
            if (block.getType().isAir()) {
                block.setType(Material.ANVIL);
            }

            player.playSound(player.getLocation(),
                    Sound.BLOCK_ANVIL_LAND, 1f, 0.7f);

//            player.sendMessage("§7Something heavy drops from above...");
        });
    }

    private void addEvent(String id, Consumer<Player> action) {
        int weight = plugin.getConfig().getInt("chaos." + id, 0);
        if (weight > 0) {
            chaosEvents.add(new ChaosEvent(id, weight, action));
        }
    }
}