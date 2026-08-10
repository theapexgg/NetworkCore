package ir.naiolix.networkcore.util.text;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.Optional;

public final class PlaceholderBridge {

    private static volatile Optional<Method> setPlaceholders = Optional.empty();
    private static volatile boolean resolved;

    private PlaceholderBridge() {
    }

    public static String apply(Player player, String input) {
        if (player == null || input == null || input.isBlank()) {
            return input;
        }

        Optional<Method> method = method();

        if (method.isEmpty()) {
            return input;
        }

        try {
            Object value = method.get().invoke(null, player, input);
            return value instanceof String parsed ? parsed : input;
        } catch (ReflectiveOperationException exception) {
            return input;
        }
    }

    private static Optional<Method> method() {
        if (resolved) {
            return setPlaceholders;
        }

        resolved = true;

        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            setPlaceholders = Optional.empty();
            return setPlaceholders;
        }

        try {
            Class<?> api = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method method = api.getMethod("setPlaceholders", Player.class, String.class);
            setPlaceholders = Optional.of(method);
        } catch (ReflectiveOperationException exception) {
            setPlaceholders = Optional.empty();
        }

        return setPlaceholders;
    }
}
