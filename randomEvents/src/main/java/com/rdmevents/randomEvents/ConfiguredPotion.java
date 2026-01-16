package com.rdmevents.randomEvents;

import org.bukkit.potion.PotionEffectType;

public record ConfiguredPotion(
    PotionEffectType type,
    int minDurationSeconds,
    int maxDurationSeconds,
    int minAmplifier,
    int maxAmplifier
) {}
