package ir.naiolix.networkcore.util.compat;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.plugin.PluginManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.Map;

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

    public static void takeUnprefixed(CommandMap commandMap, String label) {
        if (label == null || label.isBlank()) {
            return;
        }

        String key = label.toLowerCase(java.util.Locale.ROOT);
        Class<?> type = commandMap.getClass();

        while (type != null) {
            try {
                Field field = type.getDeclaredField("knownCommands");
                field.setAccessible(true);
                Object value = field.get(commandMap);

                if (value instanceof Map<?, ?> mappings) {
                    mappings.remove(key);
                }
                return;
            } catch (NoSuchFieldException exception) {
                type = type.getSuperclass();
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return;
            }
        }
    }

    public static void unregister(CommandMap commandMap, Command command) {
        removeKnownCommandMappings(commandMap, command);
        command.unregister(commandMap);
        syncCommands();
    }

    public static void unregisterStale(
        CommandMap commandMap,
        String implementationClassName,
        String commandName
    ) {
        Class<?> type = commandMap.getClass();
        Command stale = null;

        while (type != null) {
            try {
                Field field = type.getDeclaredField("knownCommands");
                field.setAccessible(true);
                Object value = field.get(commandMap);

                if (value instanceof Map<?, ?> mappings) {
                    Iterator<? extends Map.Entry<?, ?>> iterator = mappings.entrySet().iterator();
                    while (iterator.hasNext()) {
                        Map.Entry<?, ?> entry = iterator.next();
                        Object mapped = entry.getValue();

                        if (!(mapped instanceof Command existing)) {
                            continue;
                        }

                        if (!existing.getClass().getName().equals(implementationClassName)) {
                            continue;
                        }

                        if (!existing.getName().equalsIgnoreCase(commandName)) {
                            continue;
                        }

                        stale = existing;
                        iterator.remove();
                    }
                }
                break;
            } catch (NoSuchFieldException exception) {
                type = type.getSuperclass();
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return;
            }
        }

        if (stale != null) {
            stale.unregister(commandMap);
            syncCommands();
        }
    }

    private static void removeKnownCommandMappings(CommandMap commandMap, Command command) {
        Class<?> type = commandMap.getClass();

        while (type != null) {
            try {
                Field field = type.getDeclaredField("knownCommands");
                field.setAccessible(true);
                Object value = field.get(commandMap);

                if (value instanceof Map<?, ?> mappings) {
                    Iterator<? extends Map.Entry<?, ?>> iterator = mappings.entrySet().iterator();
                    while (iterator.hasNext()) {
                        Map.Entry<?, ?> entry = iterator.next();
                        if (entry.getValue() == command) {
                            iterator.remove();
                        }
                    }
                }
                return;
            } catch (NoSuchFieldException exception) {
                type = type.getSuperclass();
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return;
            }
        }
    }

    private static void syncCommands() {
        Object server = Bukkit.getServer();

        try {
            Method method = server.getClass().getMethod("syncCommands");
            method.invoke(server);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Legacy Bukkit/Spigot versions do not expose command-tree synchronization.
        }
    }
}
