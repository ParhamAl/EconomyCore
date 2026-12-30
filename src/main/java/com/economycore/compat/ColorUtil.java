package com.economycore.compat;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.awt.Color;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Universal color, gradient, MiniMessage-subset, small-caps, actionbar, and hover/click formatter.
 * Zero direct net.md_5.bungee imports so it runs identically on pure CraftBukkit, Bukkit,
 * Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas (MC 1.16.5 - 1.21.11+ / 26.x).
 */
public final class ColorUtil {

    private static final Pattern GRADIENT_PATTERN = Pattern.compile(
            "<gradient:((?:#[0-9a-fA-F]{6}:?)+)>(.*?)</gradient>", Pattern.DOTALL);
    private static final Pattern MINI_HEX_PATTERN = Pattern.compile("<#([0-9a-fA-F]{6})>");
    private static final Pattern AMP_HEX_PATTERN = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern HEX_BRACKET_PATTERN = Pattern.compile("\\{#([0-9a-fA-F]{6})}");
    private static final Pattern LEGACY_STRIP = Pattern.compile("§x(?:§[0-9a-fA-F]){6}|§[0-9a-fA-Fk-oK-OrR]|&[0-9a-fA-Fk-oK-OrR]|&#[0-9a-fA-F]{6}");

    // Exact EconomySMP Core small-caps map (only converts plain ASCII a-z / A-Z)
    private static final char[] SMALL_CAPS_MAP = {
            'ᴀ', 'ʙ', 'ᴄ', 'ᴅ', 'ᴇ', 'ꜰ', 'ɢ', 'ʜ', 'ɪ', 'ᴊ',
            'ᴋ', 'ʟ', 'ᴍ', 'ɴ', 'ᴏ', 'ᴘ', 'ǫ', 'ʀ', 'ѕ', 'ᴛ',
            'ᴜ', 'ᴠ', 'ᴡ', 'x', 'ʏ', 'ᴢ'
    };

    private ColorUtil() {
    }

    public static String colorize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String text = input;

        // 1. MiniMessage gradients: <gradient:#0069d6:#1dcefd>EconomySMP</gradient>
        text = applyGradients(text);

        // 2. Common MiniMessage formatting tags
        text = text.replace("<bold>", "&l").replace("<b>", "&l").replace("</bold>", "&r").replace("</b>", "&r")
                .replace("<italic>", "&o").replace("<i>", "&o").replace("</italic>", "&r").replace("</i>", "&r")
                .replace("<underlined>", "&n").replace("<u>", "&n").replace("</underlined>", "&r").replace("</u>", "&r")
                .replace("<strikethrough>", "&m").replace("<st>", "&m").replace("</strikethrough>", "&r").replace("</st>", "&r")
                .replace("<obfuscated>", "&k").replace("<obf>", "&k").replace("</obfuscated>", "&r").replace("</obf>", "&r")
                .replace("<reset>", "&r")
                .replace("<black>", "&0").replace("<dark_blue>", "&1").replace("<dark_green>", "&2")
                .replace("<dark_aqua>", "&3").replace("<dark_red>", "&4").replace("<dark_purple>", "&5")
                .replace("<gold>", "&6").replace("<gray>", "&7").replace("<dark_gray>", "&8")
                .replace("<blue>", "&9").replace("<green>", "&a").replace("<aqua>", "&b")
                .replace("<red>", "&c").replace("<light_purple>", "&d").replace("<yellow>", "&e")
                .replace("<white>", "&f");

        // 3. MiniMessage hex tags: <#RRGGBB>
        text = replaceHex(text, MINI_HEX_PATTERN);
        // 4. EconomySMP Core hex tags: &#RRGGBB
        text = replaceHex(text, AMP_HEX_PATTERN);
        // 5. Alternate hex tags: {#RRGGBB}
        text = replaceHex(text, HEX_BRACKET_PATTERN);

        // 6. Legacy & codes
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public static List<String> colorize(List<String> lines) {
        if (lines == null) {
            return new ArrayList<>();
        }
        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(colorize(line));
        }
        return out;
    }

    private static String applyGradients(String text) {
        Matcher matcher = GRADIENT_PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String[] hexStops = matcher.group(1).split(":");
            String content = matcher.group(2);
            String rendered = renderGradient(content, hexStops);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(rendered));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String renderGradient(String content, String[] hexStops) {
        if (content.isEmpty() || hexStops.length < 2) {
            return content;
        }
        Color[] colors = new Color[hexStops.length];
        for (int i = 0; i < hexStops.length; i++) {
            colors[i] = Color.decode(hexStops[i]);
        }

        // Preserve inline formatting like &l inside gradient content
        StringBuilder activeFormat = new StringBuilder();
        StringBuilder visible = new StringBuilder();
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if ((c == '&' || c == '§') && i + 1 < content.length()) {
                char code = Character.toLowerCase(content.charAt(i + 1));
                if ("klmno".indexOf(code) >= 0) {
                    activeFormat.append('§').append(code);
                    i++;
                    continue;
                }
            }
            visible.append(c);
        }

        String raw = visible.toString();
        int len = raw.length();
        if (len == 0) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        String fmt = activeFormat.toString();
        for (int i = 0; i < len; i++) {
            char c = raw.charAt(i);
            if (c == ' ') {
                out.append(' ');
                continue;
            }
            float progress = len == 1 ? 0f : (float) i / (float) (len - 1);
            Color cAt = interpolate(colors, progress);
            out.append(toSectionHex(cAt.getRed(), cAt.getGreen(), cAt.getBlue())).append(fmt).append(c);
        }
        return out.toString();
    }

    private static Color interpolate(Color[] stops, float t) {
        float scaled = t * (stops.length - 1);
        int idx = Math.min((int) scaled, stops.length - 2);
        float local = scaled - idx;
        Color a = stops[idx];
        Color b = stops[idx + 1];
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * local);
        int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * local);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * local);
        return new Color(clamp(r), clamp(g), clamp(bl));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static String replaceHex(String input, Pattern pattern) {
        Matcher matcher = pattern.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String hex = matcher.group(1);
            int rgb = Integer.parseInt(hex, 16);
            String sec = toSectionHex((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(sec));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String toSectionHex(int r, int g, int b) {
        String hex = String.format("%02x%02x%02x", r, g, b);
        StringBuilder sb = new StringBuilder("§x");
        for (int i = 0; i < hex.length(); i++) {
            sb.append('§').append(hex.charAt(i));
        }
        return sb.toString();
    }

    /**
     * Converts only plain ASCII Latin letters to EconomySMP Core small-caps glyphs.
     * Color codes, placeholders ({...} or %...%), Persian, Arabic, Russian, and Chinese are left untouched.
     */
    public static String toSmallCaps(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        boolean inPlaceholder = false;
        char placeholderEnd = 0;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if ((c == '&' || c == '§') && i + 1 < input.length()) {
                char next = input.charAt(i + 1);
                if (next == '#' && i + 7 < input.length()) {
                    sb.append(input, i, i + 8);
                    i += 7;
                    continue;
                }
                sb.append(c).append(next);
                i++;
                continue;
            }
            if (!inPlaceholder && (c == '{' || c == '%')) {
                inPlaceholder = true;
                placeholderEnd = (c == '{') ? '}' : '%';
                sb.append(c);
                continue;
            }
            if (inPlaceholder) {
                sb.append(c);
                if (c == placeholderEnd) {
                    inPlaceholder = false;
                }
                continue;
            }
            if (c >= 'a' && c <= 'z') {
                sb.append(SMALL_CAPS_MAP[c - 'a']);
            } else if (c >= 'A' && c <= 'Z') {
                sb.append(SMALL_CAPS_MAP[c - 'A']);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String stripColors(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return LEGACY_STRIP.matcher(input).replaceAll("");
    }

    public static void sendActionBar(Player player, String message) {
        if (player == null || message == null) {
            return;
        }
        String colored = colorize(message);
        try {
            Object spigot = player.getClass().getMethod("spigot").invoke(player);
            Class<?> msgTypeClass = Class.forName("net.md_5.bungee.api.ChatMessageType");
            Class<?> baseCompClass = Class.forName("net.md_5.bungee.api.chat.BaseComponent");
            Class<?> textCompClass = Class.forName("net.md_5.bungee.api.chat.TextComponent");
            @SuppressWarnings("unchecked")
            Object actionBar = Enum.valueOf((Class<Enum>) msgTypeClass, "ACTION_BAR");
            Object components = textCompClass.getMethod("fromLegacyText", String.class).invoke(null, colored);
            Method sendMsg = spigot.getClass().getMethod("sendMessage", msgTypeClass, baseCompClass.arrayType());
            sendMsg.invoke(spigot, actionBar, components);
        } catch (Throwable ignored) {
            // Pure CraftBukkit without Bungee chat API: skip actionbar gracefully
        }
    }

    public static void sendClickableHoverMessage(Player player, String displayText, String hoverText, String clickCommand) {
        sendInteractiveMessage(player, displayText, hoverText, clickCommand, "RUN_COMMAND");
    }

    public static void sendSuggestHoverMessage(Player player, String displayText, String hoverText, String suggestCommand) {
        sendInteractiveMessage(player, displayText, hoverText, suggestCommand, "SUGGEST_COMMAND");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void sendInteractiveMessage(Player player, String displayText, String hoverText, String command, String actionName) {
        if (player == null || displayText == null) {
            return;
        }
        String coloredDisplay = colorize(displayText);
        try {
            Class<?> baseCompClass = Class.forName("net.md_5.bungee.api.chat.BaseComponent");
            Class<?> textCompClass = Class.forName("net.md_5.bungee.api.chat.TextComponent");
            Object components = textCompClass.getMethod("fromLegacyText", String.class).invoke(null, coloredDisplay);
            Constructor<?> rootCtor = textCompClass.getConstructor(baseCompClass.arrayType());
            Object root = rootCtor.newInstance(components);

            if (hoverText != null && !hoverText.isEmpty()) {
                Object hoverComponents = textCompClass.getMethod("fromLegacyText", String.class).invoke(null, colorize(hoverText));
                Class<?> hoverClass = Class.forName("net.md_5.bungee.api.chat.HoverEvent");
                Class<?> hoverActionClass = Class.forName("net.md_5.bungee.api.chat.HoverEvent$Action");
                Object showText = Enum.valueOf((Class<Enum>) hoverActionClass, "SHOW_TEXT");
                Object hoverEvent;
                try {
                    Class<?> contentClass = Class.forName("net.md_5.bungee.api.chat.hover.content.Content");
                    Class<?> textContentClass = Class.forName("net.md_5.bungee.api.chat.hover.content.Text");
                    Object textContent = textContentClass.getConstructor(baseCompClass.arrayType()).newInstance(hoverComponents);
                    Object contentArr = Array.newInstance(contentClass, 1);
                    Array.set(contentArr, 0, textContent);
                    hoverEvent = hoverClass.getConstructor(hoverActionClass, contentArr.getClass()).newInstance(showText, contentArr);
                } catch (Throwable legacyFallback) {
                    hoverEvent = hoverClass.getConstructor(hoverActionClass, baseCompClass.arrayType()).newInstance(showText, hoverComponents);
                }
                baseCompClass.getMethod("setHoverEvent", hoverClass).invoke(root, hoverEvent);
            }

            if (command != null && !command.isEmpty()) {
                Class<?> clickClass = Class.forName("net.md_5.bungee.api.chat.ClickEvent");
                Class<?> clickActionClass = Class.forName("net.md_5.bungee.api.chat.ClickEvent$Action");
                Object clickAction = Enum.valueOf((Class<Enum>) clickActionClass, actionName);
                Object clickEvent = clickClass.getConstructor(clickActionClass, String.class).newInstance(clickAction, command);
                baseCompClass.getMethod("setClickEvent", clickClass).invoke(root, clickEvent);
            }

            Object spigot = player.getClass().getMethod("spigot").invoke(player);
            spigot.getClass().getMethod("sendMessage", baseCompClass).invoke(spigot, root);
        } catch (Throwable ignored) {
            // Pure CraftBukkit fallback
            player.sendMessage(coloredDisplay);
        }
    }

    public static String replacePlaceholders(String input, Object... kvPairs) {
        if (input == null || input.isEmpty() || kvPairs == null || kvPairs.length < 2) {
            return input == null ? "" : input;
        }
        String out = input;
        for (int i = 0; i + 1 < kvPairs.length; i += 2) {
            String key = String.valueOf(kvPairs[i]);
            String val = String.valueOf(kvPairs[i + 1]);
            out = out.replace("{" + key + "}", val).replace("%" + key + "%", val);
        }
        return out;
    }
}
