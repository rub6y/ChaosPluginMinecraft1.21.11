package com.rdmevents.randomEvents;

import org.bukkit.plugin.java.JavaPlugin;

public final class RandomEvents extends JavaPlugin {

    private ChaosManager chaosManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        chaosManager = new ChaosManager(this);

        getServer().getPluginManager().registerEvents(
                new PlayerChaosListener(chaosManager), this
        );

        // Start chaos for players already online (reload-safe)
        getServer().getOnlinePlayers().forEach(chaosManager::startChaos);

        getLogger().info("RandomEvents enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("RandomEvents disabled!");
    }
}
