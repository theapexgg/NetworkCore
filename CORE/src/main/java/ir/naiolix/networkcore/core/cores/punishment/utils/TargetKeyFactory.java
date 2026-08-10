package ir.naiolix.networkcore.core.cores.punishment.utils;

import ir.naiolix.networkcore.api.punishment.PunishmentTargetType;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public final class TargetKeyFactory {

    private static final Pattern SIMPLE_IPV4 = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");

    private TargetKeyFactory() {
    }

    public static PunishmentTargetType targetType(String input) {
        String value = input == null ? "" : input.trim();

        if (SIMPLE_IPV4.matcher(value).matches() || value.contains(":")) {
            return PunishmentTargetType.IP;
        }

        return PunishmentTargetType.PLAYER;
    }

    public static String player(UUID uniqueId) {
        return "player:" + uniqueId;
    }

    public static String ip(String ip) {
        return "ip:" + sha256(ip.trim().toLowerCase(Locale.ROOT));
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }
}
