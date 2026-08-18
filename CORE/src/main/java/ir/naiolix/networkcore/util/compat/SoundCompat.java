package ir.naiolix.networkcore.util.compat;

import org.bukkit.Sound;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class SoundCompat {

    private static final Map<String, String> LEGACY = new HashMap<>();

    static {
        LEGACY.put("ENTITY_EXPERIENCE_ORB_PICKUP", "ORB_PICKUP");
        LEGACY.put("BLOCK_NOTE_BLOCK_PLING", "NOTE_PLING");
        LEGACY.put("BLOCK_NOTE_BLOCK_HAT", "NOTE_STICKS");
        LEGACY.put("ENTITY_PLAYER_LEVELUP", "LEVEL_UP");
        LEGACY.put("ENTITY_ITEM_PICKUP", "ITEM_PICKUP");
        LEGACY.put("UI_BUTTON_CLICK", "CLICK");
    }

    private SoundCompat() {
    }

    public static Sound find(String input) {
        String normalized = input == null ? "" : input.trim().toUpperCase(Locale.ROOT);

        try {
            return Sound.valueOf(normalized);
        } catch (RuntimeException ignored) {
            String legacy = LEGACY.get(normalized);

            if (legacy != null) {
                try {
                    return Sound.valueOf(legacy);
                } catch (RuntimeException ignoredAgain) {
                    return null;
                }
            }

            return null;
        }
    }

    public static Sound mentionFallback() {
        Sound sound = find("ENTITY_EXPERIENCE_ORB_PICKUP");
        return sound != null ? sound : find("ORB_PICKUP");
    }
}
