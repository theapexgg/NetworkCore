package ir.naiolix.networkcore.util.compat;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.plugin.PluginManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class CommandMapCompat {

    private CommandMapCompat() {
    }

    public static CommandMap commandMap() {
        Object server = Bukkit.getServer();

        try {
            Method method = server.getClass().getMethod("getCommandMap");
            Object result = method.invoke(server);
            if (result instanceof CommandMap commandMap) {
                return commandMap;
            }
        } catch (ReflectiveOperationException ignored) {
            // Fall through to the SimplePluginManager field used by legacy Bukkit.
        }

        PluginManager pluginManager = Bukkit.getPluginManager();
        Class<?> type = pluginManager.getClass();

        while (type != null) {
            try {
                Field field = type.getDeclaredField("commandMap");
                field.setAccessible(true);
                Object result = field.get(pluginManager);
                if (result instanceof CommandMap commandMap) {
                    return commandMap;
                }
                break;
            } catch (NoSuchFieldException exception) {
                type = type.getSuperclass();
            } catch (ReflectiveOperationException exception) {
                break;
            }
        }

        throw new IllegalStateException("Unable to access the Bukkit command map.");
    }
}
