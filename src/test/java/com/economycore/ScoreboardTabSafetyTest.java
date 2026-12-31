package com.economycore;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoreboardTabSafetyTest {

    @Test
    void safeLegacyTitleCollapsesGradientWithin128Chars() {
        String rawGradient = "&#0069d6&lE&#0374da&lc&#067fdf&lo&#0a8be3&ln&#0d96e7&lo&#10a1ec&lm&#13acf0&ly&#17b8f4&lS&#1ac3f9&lM&#1dcefd&lP";
        String colorized = ColorUtil.colorize(rawGradient);
        assertTrue(colorized.length() > 128, "Expected raw per-letter hex gradient to exceed 128 chars");

        String safe = CompatUtil.safeLegacyTitle(colorized, 128);
        assertTrue(safe.length() <= 128, "Safe legacy title exceeded 128 chars: " + safe.length());
        assertFalse(safe.endsWith("§"), "Safe title must not end with dangling section sign");
        assertTrue(ColorUtil.stripColors(safe).contains("EconomySMP"), "Plain text EconomySMP must be preserved");
    }

    @Test
    void splitLegacyPrefixSuffixPreservesColorsAndBounds() {
        String line = ColorUtil.colorize("&#00FC00&l$ &fMoney &#00FC00$1,234,567,890.00     &#A303F9[ACTIVE BOOSTER 23h 59m 59s]");
        String[] parts = CompatUtil.splitLegacyPrefixSuffix(line, 64);
        assertEquals(2, parts.length);
        assertTrue(parts[0].length() <= 64, "Prefix exceeded 64 chars: " + parts[0].length());
        assertTrue(parts[1].length() <= 64, "Suffix exceeded 64 chars: " + parts[1].length());
        assertFalse(parts[0].endsWith("§"), "Prefix must not cut inside section escape");
        assertFalse(parts[1].endsWith("§"), "Suffix must not cut inside section escape");
    }

    @Test
    void scoreboardAndTablistConfigsAreEnabledAndComplete() {
        YamlConfiguration sb = YamlConfiguration.loadConfiguration(
                new InputStreamReader(getClass().getResourceAsStream("/scoreboard.yml"), StandardCharsets.UTF_8));
        assertTrue(sb.getBoolean("SCOREBOARD.ENABLED", false), "SCOREBOARD.ENABLED must be true");
        List<String> titles = sb.getStringList("SCOREBOARD.TITLE");
        List<String> lines = sb.getStringList("SCOREBOARD.LINES");
        assertFalse(titles.isEmpty(), "SCOREBOARD.TITLE must not be empty");
        assertFalse(lines.isEmpty(), "SCOREBOARD.LINES must not be empty");

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(
                new InputStreamReader(getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
        assertTrue(cfg.getBoolean("TABLIST.ENABLED", false), "TABLIST.ENABLED must be true");
        assertFalse(cfg.getString("TABLIST.HEADER", "").isBlank(), "TABLIST.HEADER must not be blank");
        assertFalse(cfg.getString("TABLIST.FOOTER", "").isBlank(), "TABLIST.FOOTER must not be blank");
    }

    @Test
    void toAdventureComponentDeserializesMultiHexGradient() {
        String colorized = ColorUtil.colorize("&#0069d6&lE&#0374da&lc&#067fdf&lo&#0a8be3&ln&#0d96e7&lo&#10a1ec&lm&#13acf0&ly&#17b8f4&lS&#1ac3f9&lM&#1dcefd&lP");
        Object comp = CompatUtil.toAdventureComponent(colorized);
        assertNotNull(comp, "Expected Paper Adventure Component deserialization to succeed");
    }

    @Test
    void safeLegacyTitleHandlesNullEmptyAndEdgeDanglingCodes() {
        assertEquals("", CompatUtil.safeLegacyTitle(null, 128));
        assertEquals("", CompatUtil.safeLegacyTitle("", 128));
        String veryLong = "§a" + "A".repeat(200) + "§";
        String safe = CompatUtil.safeLegacyTitle(veryLong, 64);
        assertTrue(safe.length() <= 64);
        assertFalse(safe.endsWith("§"));
    }
}
