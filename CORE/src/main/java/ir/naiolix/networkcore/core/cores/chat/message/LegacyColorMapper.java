package ir.naiolix.networkcore.core.cores.chat.message;

import org.bukkit.ChatColor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

public final class LegacyColorMapper {

    private static final Map<Character, String> COLORS = Map.ofEntries(
        Map.entry('0', "black"),
        Map.entry('1', "dark_blue"),
        Map.entry('2', "dark_green"),
        Map.entry('3', "dark_aqua"),
        Map.entry('4', "dark_red"),
        Map.entry('5', "dark_purple"),
        Map.entry('6', "gold"),
        Map.entry('7', "gray"),
        Map.entry('8', "dark_gray"),
        Map.entry('9', "blue"),
        Map.entry('a', "green"),
        Map.entry('b', "aqua"),
        Map.entry('c', "red"),
        Map.entry('d', "light_purple"),
        Map.entry('e', "yellow"),
        Map.entry('f', "white"),
        Map.entry('l', "bold"),
        Map.entry('o', "italic"),
        Map.entry('n', "underlined"),
        Map.entry('m', "strikethrough"),
        Map.entry('k', "obfuscated")
    );

    private LegacyColorMapper() {
    }

    public static String toMiniMessage(String value) {
        return toMiniMessage(value, true);
    }

    /**
     * Converts section-sign color codes only. Ampersand codes stay literal
     * (used for chat bodies where & translation is permission-gated at send time).
     */
    public static String sectionToMiniMessage(String value) {
        return toMiniMessage(value, false);
    }

    /**
     * Last color code only ({@code &4&l} → {@code &4}). Decorations are dropped.
     */
    public static String colorOnly(String legacy) {
        if (legacy == null || legacy.isBlank()) {
            return "&f";
        }

        String normalized = legacy.replace(ChatColor.COLOR_CHAR, '&');
        String last = "&f";

        for (int index = 0; index < normalized.length() - 1; index++) {
            if (normalized.charAt(index) != '&') {
                continue;
            }

            char code = Character.toLowerCase(normalized.charAt(index + 1));

            if ("0123456789abcdef".indexOf(code) >= 0) {
                last = "&" + code;
            }
        }

        return last;
    }

    /**
     * Wraps MiniMessage content in a legacy color, closing the color tag.
     */
    public static String wrap(String legacyColor, String miniBody) {
        Conversion color = convert(colorOnly(legacyColor), true);
        String body = miniBody == null ? "" : miniBody;
        return color.text + body + close(color.open);
    }

    private static String toMiniMessage(String value, boolean ampersand) {
        Conversion conversion = convert(value, ampersand);
        return conversion.text + close(conversion.open);
    }

    private static Conversion convert(String value, boolean ampersand) {
        if (value == null || value.isBlank()) {
            return new Conversion("", new ArrayDeque<>());
        }

        StringBuilder builder = new StringBuilder(value.length());
        Deque<String> open = new ArrayDeque<>();

        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            boolean colorToken = current == '§' || (ampersand && current == '&');

            if (colorToken && index + 1 < value.length()) {
                char code = Character.toLowerCase(value.charAt(index + 1));

                if (code == 'r') {
                    builder.append(close(open));
                    open.clear();
                    index++;
                    continue;
                }

                String tag = COLORS.get(code);

                if (tag != null) {
                    if (isColor(code)) {
                        builder.append(close(open));
                        open.clear();
                    }

                    builder.append('<').append(tag).append('>');
                    open.addLast(tag);
                    index++;
                    continue;
                }
            }

            builder.append(current);
        }

        return new Conversion(builder.toString(), open);
    }

    private static boolean isColor(char code) {
        return "0123456789abcdef".indexOf(code) >= 0;
    }

    private static String close(Deque<String> open) {
        StringBuilder builder = new StringBuilder();

        while (!open.isEmpty()) {
            builder.append("</").append(open.removeLast()).append('>');
        }

        return builder.toString();
    }

    private record Conversion(String text, Deque<String> open) {
    }
}
