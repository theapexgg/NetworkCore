package ir.naiolix.networkcore.util.compat;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class PlayerCompat {

    private PlayerCompat() {
    }

    @SuppressWarnings("deprecation")
    public static void hide(Player viewer, Player target) {
        viewer.hidePlayer(target);
    }

    @SuppressWarnings("deprecation")
    public static void show(Player viewer, Player target) {
        viewer.showPlayer(target);
    }

    public static String displayName(Player player) {
        return player.getDisplayName();
    }

    public static void displayName(Player player, String value) {
        player.setDisplayName(value);
    }

    public static String listName(Player player) {
        return player.getPlayerListName();
    }

    public static void listName(Player player, String value) {
        player.setPlayerListName(LegacyText.limit(value, 16));
    }

    public static void kick(Player player, Component component) {
        player.kickPlayer(LegacyText.serialize(component));
    }

    public static void kick(Player player, String message) {
        player.kickPlayer(message == null ? "" : message);
    }

    @SuppressWarnings("deprecation")
    public static void skullOwner(SkullMeta meta, Player player) {
        if (meta != null && player != null) {
            meta.setOwner(player.getName());
        }
    }

    public static int ping(Player player) {
        try {
            Method getHandle = player.getClass().getMethod("getHandle");
            Object handle = getHandle.invoke(player);

            for (String fieldName : new String[]{"ping", "e", "latency"}) {
                Field field = findField(handle.getClass(), fieldName);

                if (field == null) {
                    continue;
                }

                field.setAccessible(true);
                Object value = field.get(handle);
                if (value instanceof Number number) {
                    return Math.max(0, number.intValue());
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Return a safe value on server implementations without exposed ping state.
        }

        return 0;
    }

    private static Field findField(Class<?> type, String name) {
        Class<?> current = type;

        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }

        return null;
    }
}
