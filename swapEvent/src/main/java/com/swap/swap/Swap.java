package com.swap.swap;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public final class Swap extends JavaPlugin {

    private long minIntervalSeconds;
    private long maxIntervalSeconds;

    private int swapChancePercent;
    private int swapItemsChance;

    private final Random random = new Random();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfigValues();
        scheduleNextSwap();
    }

    private void loadConfigValues() {
        minIntervalSeconds = getConfig().getLong("swap.min_interval_seconds", 60);
        maxIntervalSeconds = getConfig().getLong("swap.max_interval_seconds", 120);
        swapChancePercent = getConfig().getInt("swap.swap_chance_percent", 100);
        swapItemsChance = getConfig().getInt("swap.swap_item_chance", 0);

        if (minIntervalSeconds < 1) minIntervalSeconds = 60;
        if (maxIntervalSeconds < minIntervalSeconds) {
            getLogger().warning("max_interval_seconds < min_interval_seconds, fixing config");
            maxIntervalSeconds = minIntervalSeconds;
        }

        if (swapChancePercent < 0) swapChancePercent = 0;
        if (swapChancePercent > 100) swapChancePercent = 100;

        if (swapItemsChance < 0) swapItemsChance = 0;
        if (swapItemsChance > 100) swapItemsChance = 100;

    }

    private long getNextDelayTicks() {
        long seconds = random.nextLong(
                minIntervalSeconds,
                maxIntervalSeconds + 1
        );
        return seconds * 20;
    }

    private void scheduleNextSwap() {
        Bukkit.getScheduler().runTaskLater(
                this,
                this::runSwap,
                getNextDelayTicks()
        );
    }

    private void runSwap() {
        swapPlayers();
        scheduleNextSwap();
    }

    private void swapPlayers() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.size() < 2) {
            getLogger().info("Not enough players to preform swap!");
            return;
        }

        getLogger().info("preforming swap");

        Collections.shuffle(players);

        for (int i = 0; i + 1 < players.size(); i += 2) {
            Player p1 = players.get(i);
            Player p2 = players.get(i + 1);

            if (!p1.isOnline() || !p2.isOnline()) continue;

            if (random.nextInt(100) >= swapChancePercent) {
                continue;
            } else {
                getLogger().info("debug msg");
            }

            Location loc1 = p1.getLocation();
            Location loc2 = p2.getLocation();

            if (p1.isInsideVehicle()) p1.leaveVehicle();
            if (p2.isInsideVehicle()) p2.leaveVehicle();

            p1.teleport(loc2);
            p2.teleport(loc1);
        }

        Collections.shuffle(players);

        for (int i = 0; i + 1 < players.size(); i += 2) {
            Player p1 = players.get(i);
            Player p2 = players.get(i + 1);

            if (!p1.isOnline() || !p2.isOnline()) continue;

            if (random.nextInt(100) <= swapItemsChance) {
                continue;
            } else {
                getLogger().info("NOT SWAPING");
            }
            getLogger().info("SWAPING");
            swapInventories(p1, p2);

        }
    }

    private void swapInventories(Player p1, Player p2) {
        var inv1 = p1.getInventory();
        var inv2 = p2.getInventory();

        int size = inv1.getSize(); // includes everything

        ItemStack[] temp = new ItemStack[size];

        // Clone p1 inventory
        for (int i = 0; i < size; i++) {
            ItemStack item = inv1.getItem(i);
            temp[i] = (item == null) ? null : item.clone();
        }

        // Move p2 -> p1
        for (int i = 0; i < size; i++) {
            ItemStack item = inv2.getItem(i);
            inv1.setItem(i, (item == null) ? null : item.clone());
        }

        // Move temp -> p2
        for (int i = 0; i < size; i++) {
            inv2.setItem(i, temp[i]);
        }

        p1.updateInventory();
        p2.updateInventory();
    }
}