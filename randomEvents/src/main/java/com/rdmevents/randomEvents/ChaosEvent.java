package com.rdmevents.randomEvents;

import org.bukkit.entity.Player;

import java.util.function.Consumer;

public class ChaosEvent {

    private final String id;
    private final int weight;
    private final Consumer<Player> action;

    public ChaosEvent(String id, int weight, Consumer<Player> action) {
        this.id = id;
        this.weight = weight;
        this.action = action;
    }

    public int getWeight() {
        return weight;
    }

    public void execute(Player player) {
        action.accept(player);
    }

    public String getId() {
        return id;
    }
}