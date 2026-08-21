package ir.naiolix.networkcore.core.cores.chat.message;

import java.util.Map;

public final class LegacyColorMapper {

    private static final Map<Character, String> COLORS = Map.ofEntries(
        Map.entry('0', "<black>"),
        Map.entry('1', "<dark_blue>"),
        Map.entry('2', "<dark_green>"),
        Map.entry('3', "<dark_aqua>"),
        Map.entry('4', "<dark_red>"),
        Map.entry('5', "<dark_purple>"),
        Map.entry('6', "<gold>"),
        Map.entry('7', "<gray>"),
        Map.entry('8', "<dark_gray>"),
        Map.entry('9', "<blue>"),
        Map.entry('a', "<green>"),
        Map.entry('b', "<aqua>"),
        Map.entry('c', "<red>"),
        Map.entry('d', "<light_purple>"),
        Map.entry('e', "<yellow>"),
        Map.entry('f', "<white>"),
        Map.entry('l', "<bold>"),
        Map.entry('o', "<italic>"),
        Map.entry('n', "<underlined>"),
        Map.entry('m', "<strikethrough>"),
        Map.entry('k', "<obfuscated>"),
        Map.entry('r', "<reset>")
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

    private static String toMiniMessage(String value, boolean ampersand) {
        if (value == null || value.isBlank()) {
            return "";
        }

        StringBuilder builder = new StringBuilder(value.length());

        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            boolean colorToken = current == '§' || (ampersand && current == '&');

            if (colorToken && index + 1 < value.length()) {
                String replacement = COLORS.get(Character.toLowerCase(value.charAt(index + 1)));

                if (replacement != null) {
                    builder.append(replacement);
                    index++;
                    continue;
                }
            }

            builder.append(current);
        }

        return builder.toString();
    }
}
