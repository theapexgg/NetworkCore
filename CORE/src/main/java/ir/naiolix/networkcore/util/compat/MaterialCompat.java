package ir.naiolix.networkcore.util.compat;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class MaterialCompat {

    private static final Map<String, LegacySpec> LEGACY = new HashMap<>();

    static {
        alias("CLOCK", "WATCH");
        alias("ENDER_EYE", "EYE_OF_ENDER");
        alias("OAK_SIGN", "SIGN");
        alias("OAK_DOOR", "WOOD_DOOR");
        alias("RED_BED", "BED");
        alias("SPYGLASS", "EYE_OF_ENDER");
        data("PLAYER_HEAD", "SKULL_ITEM", 3);
        data("SKELETON_SKULL", "SKULL_ITEM", 0);
        data("WITHER_SKELETON_SKULL", "SKULL_ITEM", 1);
        data("ZOMBIE_HEAD", "SKULL_ITEM", 2);
        data("CREEPER_HEAD", "SKULL_ITEM", 4);

        String[] colors = {
            "WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK",
            "GRAY", "LIGHT_GRAY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED",
            "BLACK"
        };
        int[] blockData = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};
        int[] dyeData = {15, 14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0};

        for (int index = 0; index < colors.length; index++) {
            String color = colors[index];
            data(color + "_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", blockData[index]);
            data(color + "_STAINED_GLASS", "STAINED_GLASS", blockData[index]);
            data(color + "_WOOL", "WOOL", blockData[index]);
            data(color + "_TERRACOTTA", "STAINED_CLAY", blockData[index]);
            data(color + "_DYE", "INK_SACK", dyeData[index]);
            alias(color + "_BED", "BED");
        }
        alias("TERRACOTTA", "HARD_CLAY");
    }

    private MaterialCompat() {
    }

    public static ItemStack item(String name) {
        ParsedMaterial parsed = parse(name);
        String normalized = normalize(parsed.name());
        Material direct = match(normalized);

        if (direct != null) {
            return new ItemStack(direct, 1, (short) parsed.data());
        }

        LegacySpec legacy = LEGACY.get(normalized);

        if (legacy == null) {
            return new ItemStack(Material.STONE);
        }

        Material material = match(legacy.material());

        if (material == null) {
            return new ItemStack(Material.STONE);
        }

        int data = parsed.explicitData() ? parsed.data() : legacy.data();
        return new ItemStack(material, 1, (short) data);
    }

    public static Material material(String name) {
        return item(name).getType();
    }

    public static boolean isAir(Material material) {
        return material == null || material == Material.AIR;
    }

    public static boolean isAir(ItemStack item) {
        return item == null || isAir(item.getType());
    }

    private static Material match(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }

        try {
            return Material.matchMaterial(name);
        } catch (RuntimeException ignored) {
            try {
                return Material.valueOf(name);
            } catch (RuntimeException ignoredAgain) {
                return null;
            }
        }
    }

    private static ParsedMaterial parse(String value) {
        if (value == null) {
            return new ParsedMaterial("STONE", 0, false);
        }

        String trimmed = value.trim();
        int separator = trimmed.lastIndexOf(':');

        if (separator > 0 && separator < trimmed.length() - 1) {
            String suffix = trimmed.substring(separator + 1);

            try {
                int data = Integer.parseInt(suffix);
                return new ParsedMaterial(trimmed.substring(0, separator), data, true);
            } catch (NumberFormatException ignored) {
            }
        }

        return new ParsedMaterial(trimmed, 0, false);
    }

    private static String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "STONE";
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT)
            .replace(' ', '_')
            .replace('-', '_');
        int namespace = normalized.indexOf(':');
        return namespace >= 0 ? normalized.substring(namespace + 1) : normalized;
    }

    private static void alias(String modern, String legacy) {
        LEGACY.put(modern, new LegacySpec(legacy, 0));
    }

    private static void data(String modern, String legacy, int data) {
        LEGACY.put(modern, new LegacySpec(legacy, data));
    }

    private record LegacySpec(String material, int data) {
    }

    private record ParsedMaterial(String name, int data, boolean explicitData) {
    }
}
