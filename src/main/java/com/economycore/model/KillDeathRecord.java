package com.economycore.model;

import java.util.UUID;

public record KillDeathRecord(
        long id,
        UUID playerUuid,
        boolean isKill,
        String otherName,
        String cause,
        String weapon,
        String coords,
        String deathMessage,
        long timestamp
) {}
