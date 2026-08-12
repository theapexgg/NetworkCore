package ir.naiolix.networkcore.core.cores.chat.message;

/**
 * Apex-compatible profile level color thresholds for chat tags.
 */
public final class ProfileLevelColor {

    private ProfileLevelColor() {
    }

    public static String tagged(int level) {
        int safe = Math.max(1, level);

        if (safe >= 100) {
            return "<red>" + safe + "</red>";
        }
        if (safe >= 75) {
            return "<light_purple>" + safe + "</light_purple>";
        }
        if (safe >= 50) {
            return "<aqua>" + safe + "</aqua>";
        }
        if (safe >= 30) {
            return "<green>" + safe + "</green>";
        }
        if (safe >= 10) {
            return "<gold>" + safe + "</gold>";
        }
        return "<gray>" + safe + "</gray>";
    }
}
