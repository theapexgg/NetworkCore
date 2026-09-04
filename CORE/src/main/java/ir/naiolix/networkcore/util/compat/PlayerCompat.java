package ir.naiolix.networkcore.util.compat;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class PlayerCompat {

    private static final Method GET_HANDLE;
    private static final Method GET_ID;
    private static final Method GET_PROFILE;
    private static final Field PLAYER_CONNECTION;
    private static final Method SEND_PACKET;
    private static final Constructor<?> DESTROY_PACKET;
    private static final Constructor<?> PLAYER_INFO_PACKET;
    private static final Class<?> ENTITY_PLAYER;
    private static final Object REMOVE_PLAYER_ACTION;
    private static volatile Field skullProfileField;

    static {
        Method getHandle = null;
        Method getId = null;
        Method getProfile = null;
        Field playerConnection = null;
        Method sendPacket = null;
        Constructor<?> destroyPacket = null;
        Constructor<?> playerInfoPacket = null;
        Class<?> entityPlayer = null;
        Object removePlayerAction = null;

        try {
            Class<?> craftPlayer = Class.forName("org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer");
            entityPlayer = Class.forName("net.minecraft.server.v1_8_R3.EntityPlayer");
            Class<?> packet = Class.forName("net.minecraft.server.v1_8_R3.Packet");
            Class<?> destroy = Class.forName("net.minecraft.server.v1_8_R3.PacketPlayOutEntityDestroy");
            Class<?> playerInfo = Class.forName("net.minecraft.server.v1_8_R3.PacketPlayOutPlayerInfo");
            Class<?> action = Class.forName(
                "net.minecraft.server.v1_8_R3.PacketPlayOutPlayerInfo$EnumPlayerInfoAction"
            );

            getHandle = craftPlayer.getMethod("getHandle");
            getId = entityPlayer.getMethod("getId");
            getProfile = craftPlayer.getMethod("getProfile");
            playerConnection = entityPlayer.getField("playerConnection");
            sendPacket = playerConnection.getType().getMethod("sendPacket", packet);
            destroyPacket = destroy.getConstructor(int[].class);
            playerInfoPacket = playerInfo.getConstructor(action, entityPlayer.arrayType());
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object actionConstant = Enum.valueOf((Class) action, "REMOVE_PLAYER");
            removePlayerAction = actionConstant;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Non-1.8 runtime — packet helpers stay no-ops.
        }

        GET_HANDLE = getHandle;
        GET_ID = getId;
        GET_PROFILE = getProfile;
        PLAYER_CONNECTION = playerConnection;
        SEND_PACKET = sendPacket;
        DESTROY_PACKET = destroyPacket;
        PLAYER_INFO_PACKET = playerInfoPacket;
        ENTITY_PLAYER = entityPlayer;
        REMOVE_PLAYER_ACTION = removePlayerAction;
    }

    private PlayerCompat() {
    }

    @SuppressWarnings("deprecation")
    public static void hide(Player viewer, Player target) {
        viewer.hidePlayer(target);
        destroyEntity(viewer, target);
    }

    @SuppressWarnings("deprecation")
    public static void show(Player viewer, Player target) {
        viewer.showPlayer(target);
    }

    /**
     * Force-drop the player model (and tab entry) on every other client.
     * 1.8 does not send destroy to viewers that had the player hidden.
     */
    public static void destroyForViewers(Player player) {
        if (player == null) {
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(player)) {
                continue;
            }

            destroyEntity(viewer, player);
            removeFromTab(viewer, player);
        }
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

    /**
     * Bake the online player's GameProfile onto a skull. Never calls
     * {@code SkullMeta.setOwner} — that can block 1.8 on Mojang.
     */
    public static void skullOwner(SkullMeta meta, Player player) {
        if (meta == null || player == null || GET_PROFILE == null) {
            return;
        }

        try {
            Object profile = GET_PROFILE.invoke(player);
            if (profile == null) {
                return;
            }

            Field field = gameProfileField(meta.getClass());
            if (field == null) {
                return;
            }

            field.set(meta, profile);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Leave the skull as Steve rather than hitch the tick.
        }
    }

    public static int ping(Player player) {
        try {
            Object handle;
            if (GET_HANDLE != null) {
                handle = GET_HANDLE.invoke(player);
            } else {
                handle = player.getClass().getMethod("getHandle").invoke(player);
            }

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

    private static void destroyEntity(Player viewer, Player target) {
        if (GET_HANDLE == null || GET_ID == null || DESTROY_PACKET == null || SEND_PACKET == null) {
            return;
        }

        try {
            Object handle = GET_HANDLE.invoke(target);
            int entityId = (Integer) GET_ID.invoke(handle);
            Object packet = DESTROY_PACKET.newInstance((Object) new int[]{entityId});
            send(viewer, packet);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    private static void removeFromTab(Player viewer, Player target) {
        if (GET_HANDLE == null
            || PLAYER_INFO_PACKET == null
            || REMOVE_PLAYER_ACTION == null
            || ENTITY_PLAYER == null) {
            return;
        }

        try {
            Object handle = GET_HANDLE.invoke(target);
            Object array = Array.newInstance(ENTITY_PLAYER, 1);
            Array.set(array, 0, handle);
            Object packet = PLAYER_INFO_PACKET.newInstance(REMOVE_PLAYER_ACTION, array);
            send(viewer, packet);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    private static void send(Player viewer, Object packet) throws ReflectiveOperationException {
        Object handle = GET_HANDLE.invoke(viewer);
        Object connection = PLAYER_CONNECTION.get(handle);
        SEND_PACKET.invoke(connection, packet);
    }

    private static Field gameProfileField(Class<?> type) {
        Field cached = skullProfileField;
        if (cached != null) {
            return cached;
        }

        Class<?> current = type;
        while (current != null) {
            for (Field field : current.getDeclaredFields()) {
                if (field.getType().getName().equals("com.mojang.authlib.GameProfile")) {
                    field.setAccessible(true);
                    skullProfileField = field;
                    return field;
                }
            }
            current = current.getSuperclass();
        }
        return null;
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
