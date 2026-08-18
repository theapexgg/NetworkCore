package ir.naiolix.networkcore.util.compat;

import org.bukkit.enchantments.Enchantment;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class EnchantmentCompat {

    private static final Map<String, String> LEGACY_NAMES = new HashMap<>();

    static {
        alias("protection", "PROTECTION_ENVIRONMENTAL");
        alias("fire_protection", "PROTECTION_FIRE");
        alias("feather_falling", "PROTECTION_FALL");
        alias("blast_protection", "PROTECTION_EXPLOSIONS");
        alias("projectile_protection", "PROTECTION_PROJECTILE");
        alias("respiration", "OXYGEN");
        alias("aqua_affinity", "WATER_WORKER");
        alias("thorns", "THORNS");
        alias("depth_strider", "DEPTH_STRIDER");
        alias("sharpness", "DAMAGE_ALL");
        alias("smite", "DAMAGE_UNDEAD");
        alias("bane_of_arthropods", "DAMAGE_ARTHROPODS");
        alias("knockback", "KNOCKBACK");
        alias("fire_aspect", "FIRE_ASPECT");
        alias("looting", "LOOT_BONUS_MOBS");
        alias("efficiency", "DIG_SPEED");
        alias("silk_touch", "SILK_TOUCH");
        alias("unbreaking", "DURABILITY");
        alias("fortune", "LOOT_BONUS_BLOCKS");
        alias("power", "ARROW_DAMAGE");
        alias("punch", "ARROW_KNOCKBACK");
        alias("flame", "ARROW_FIRE");
        alias("infinity", "ARROW_INFINITE");
        alias("luck_of_the_sea", "LUCK");
        alias("lure", "LURE");
    }

    private EnchantmentCompat() {
    }

    @SuppressWarnings("deprecation")
    public static Enchantment find(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }

        String normalized = input.trim().toLowerCase(Locale.ROOT)
            .replace(' ', '_')
            .replace('-', '_');
        int namespace = normalized.indexOf(':');
        if (namespace >= 0) {
            normalized = normalized.substring(namespace + 1);
        }

        String legacy = LEGACY_NAMES.getOrDefault(normalized, normalized.toUpperCase(Locale.ROOT));
        return Enchantment.getByName(legacy);
    }

    private static void alias(String modern, String legacy) {
        LEGACY_NAMES.put(modern, legacy);
    }
}
