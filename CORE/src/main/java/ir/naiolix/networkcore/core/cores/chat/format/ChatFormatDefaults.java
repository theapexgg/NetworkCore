package ir.naiolix.networkcore.core.cores.chat.format;

/**
 * Apex-compatible public chat layout used by NetworkCore on non-Teams servers.
 */
public final class ChatFormatDefaults {

    public static final String PUBLIC_CHAT = "{tag}<dark_gray>[</dark_gray>{level}<dark_gray>]</dark_gray> "
        + "{clantag}{prefix}{player}{suffix}<dark_gray> » </dark_gray>{message}";

    private ChatFormatDefaults() {
    }

    /**
     * Detects the pre-Apex NetworkCore layout: [server] lp_prefix yellow-name.
     */
    public static boolean isLegacyPublicChat(String format) {
        if (format == null || format.isBlank()) {
            return true;
        }

        String value = format.trim();
        boolean hasServer = value.contains("{server}");
        boolean hasLevel = value.contains("{level}");
        boolean forcedYellowName = value.contains("<yellow>{player}</yellow>");

        return (hasServer && !hasLevel) || (forcedYellowName && !hasLevel);
    }

    public static String normalizePublicChat(String format) {
        if (isLegacyPublicChat(format)) {
            return PUBLIC_CHAT;
        }

        String value = format.trim();

        if (value.contains("<yellow>{player}</yellow>")) {
            value = value.replace("<yellow>{player}</yellow>", "{player}");
        }

        if (!value.contains("{clantag}")) {
            int prefixAt = value.indexOf("{prefix}");
            if (prefixAt >= 0) {
                value = value.substring(0, prefixAt) + "{clantag}" + value.substring(prefixAt);
            }
        }

        return value;
    }
}
