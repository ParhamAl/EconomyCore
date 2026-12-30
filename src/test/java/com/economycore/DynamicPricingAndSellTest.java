package com.economycore;

import com.economycore.manager.DynamicPricingManager;
import com.economycore.manager.SellManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DynamicPricingAndSellTest {

    @Test
    void dynamicPricingRespectsFloorAndCeiling() {
        double decayed = DynamicPricingManager.computeDecay(1.0, 1000, 0.00005, 0.20, 1.60);
        assertEquals(0.95, decayed, 0.0001);

        double floored = DynamicPricingManager.computeDecay(0.25, 10000, 0.00005, 0.20, 1.60);
        assertEquals(0.20, floored, 0.0001);

        double recovered = DynamicPricingManager.computeRecovery(0.80, 0.015, 0.20, 1.60);
        assertEquals(0.815, recovered, 0.0001);

        double cappedAtOne = DynamicPricingManager.computeRecovery(0.995, 0.015, 0.20, 1.60);
        assertEquals(1.0, cappedAtOne, 0.0001);
    }

    @Test
    void sellMultiplierLevelsComputeCorrectly() {
        double[] goals = SellManager.DEFAULT_LEVEL_GOALS;
        assertEquals(20, goals.length);
        assertEquals(0, SellManager.computeLevel(0, goals));
        assertEquals(1, SellManager.computeLevel(25_000, goals));
        assertEquals(20, SellManager.computeLevel(640_000_000_000.0, goals));
        assertEquals(1.0, SellManager.computeMultiplierForLevel(0), 0.001);
        assertEquals(3.0, SellManager.computeMultiplierForLevel(20), 0.001);
    }
}
