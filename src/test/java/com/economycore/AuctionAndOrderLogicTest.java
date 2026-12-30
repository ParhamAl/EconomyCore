package com.economycore;

import com.economycore.manager.AuctionManager;
import com.economycore.manager.OrderManager;
import com.economycore.model.CuboidArea;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuctionAndOrderLogicTest {

    @Test
    void auctionTaxMath() {
        assertEquals(950.0, AuctionManager.computeNetPayout(1000.0, 5.0), 0.001);
        assertEquals(1000.0, AuctionManager.computeNetPayout(1000.0, 0.0), 0.001);
        assertEquals(10.0, AuctionManager.computeNetPayout(1000.0, 99.0), 0.001);
    }

    @Test
    void orderEscrowAndRefundMath() {
        assertEquals(6400.0, OrderManager.computeTotalEscrow(64, 100.0), 0.001);
        assertEquals(4400.0, OrderManager.computeRefund(64, 20, 100.0), 0.001);
        assertEquals(0.0, OrderManager.computeRefund(64, 64, 100.0), 0.001);
    }

    @Test
    void cuboidContainmentWorksWithUnorderedCorners() {
        CuboidArea area = new CuboidArea("spawn1", CuboidArea.AreaType.SPAWN, "world",
                10, 60, 10, -10, 80, -10, "world", null);
        assertTrue(area.contains("world", 0, 65, 0));
        assertTrue(area.contains("world", -10, 60, 10));
        assertFalse(area.contains("world", 11, 65, 0));
        assertFalse(area.contains("world_nether", 0, 65, 0));
    }
}
