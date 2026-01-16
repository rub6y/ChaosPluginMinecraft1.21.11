package com.rdmevents.randomEvents;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerChaosListener implements Listener {

    private final ChaosManager chaosManager;

    public PlayerChaosListener(ChaosManager chaosManager) {
        this.chaosManager = chaosManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        chaosManager.startChaos(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        chaosManager.stopChaos(event.getPlayer());
    }
}