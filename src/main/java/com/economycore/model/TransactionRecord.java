package com.economycore.model;

import java.util.UUID;

public record TransactionRecord(
        long id,
        UUID playerUuid,
        String currency, // MONEY or SHARDS
        String type,     // PAY_SENT, PAY_RECEIVED, SHOP_BUY, SELL, AH_BUY, AH_SELL, ORDER_CREATE, ORDER_DELIVER, BOUNTY, ADMIN
        double amount,
        double balanceAfter,
        String relatedPlayer,
        String description,
        long timestamp
) {}
