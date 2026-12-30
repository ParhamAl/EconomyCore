package com.economycore;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.NumberFormatUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ColorAndNumberTest {

    @Test
    void parsesShortAndFullAmounts() {
        assertEquals(100.0, NumberFormatUtil.parseAmount("100"), 0.001);
        assertEquals(1500.0, NumberFormatUtil.parseAmount("1.5K"), 0.001);
        assertEquals(2_000_000.0, NumberFormatUtil.parseAmount("2m"), 0.001);
        assertEquals(3_250_000_000.0, NumberFormatUtil.parseAmount("$3.25B"), 0.001);
        assertEquals(1_000_000_000_000.0, NumberFormatUtil.parseAmount("1T"), 0.001);
        assertTrue(Double.isNaN(NumberFormatUtil.parseAmount("abc")));
        assertTrue(Double.isNaN(NumberFormatUtil.parseAmount("")));
    }

    @Test
    void formatsShortAndDurations() {
        assertEquals("29.85k", NumberFormatUtil.formatShort(29850));
        assertEquals("1.5m", NumberFormatUtil.formatShort(1_500_000));
        assertEquals("2.4b", NumberFormatUtil.formatShort(2_400_000_000.0));
        assertEquals("20h 6m", NumberFormatUtil.formatDuration(20 * 3600 + 6 * 60));
        assertEquals("57m 45s", NumberFormatUtil.formatDuration(57 * 60 + 45));
        assertEquals("3d 4h", NumberFormatUtil.formatDuration(3 * 86400 + 4 * 3600));
        assertEquals("23h 59m 59s", NumberFormatUtil.formatDurationExact(23 * 3600 + 59 * 60 + 59));
        assertEquals("1d 0h 0m 0s", NumberFormatUtil.formatDurationExact(86400));
        assertEquals("9s", NumberFormatUtil.formatDurationExact(9));
    }

    @Test
    void smallCapsPreservesNonLatinScriptsAndPlaceholders() {
        String en = ColorUtil.toSmallCaps("&8Settings {player}");
        assertTrue(en.contains("{player}"));
        assertTrue(en.contains("ѕᴇᴛᴛɪɴɢѕ"));

        String fa = ColorUtil.toSmallCaps("تنظیمات فارسی {player}");
        assertEquals("تنظیمات فارسی {player}", fa);

        String ru = ColorUtil.toSmallCaps("Настройки");
        assertEquals("Настройки", ru);

        String zh = ColorUtil.toSmallCaps("设置菜单");
        assertEquals("设置菜单", zh);
    }

    @Test
    void colorizeHandlesHexAndGradient() {
        String hex = ColorUtil.colorize("&#00FC00Money");
        assertTrue(hex.contains("§x"));
        assertTrue(hex.endsWith("Money"));

        String grad = ColorUtil.colorize("<gradient:#0069d6:#1dcefd>SMP</gradient>");
        assertTrue(grad.contains("§x"));
        assertEquals("SMP", ColorUtil.stripColors(grad));
    }
}
