package ir.naiolix.networkcore.core.cores.utility.visibility;

import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class VisibilityNames {

    private VisibilityNames() {
    }

    public static String visibleName(UUID playerId, String fallback) {
        Optional<VisibilityService> service = service();

        if (service.isEmpty()) {
            return fallback;
        }

        return service.get().state(playerId)
            .map(VisibilityState::visibleName)
            .filter(name -> !name.isBlank())
            .orElse(fallback);
    }


    public static String visiblePrefix(UUID playerId, String fallback) {
        Optional<VisibilityService> service = service();

        if (service.isEmpty()) {
            return fallback;
        }

        return service.get().prefix(playerId, fallback);
    }

    public static String visibleSuffix(UUID playerId, String fallback) {
        Optional<VisibilityService> service = service();

        if (service.isEmpty()) {
            return fallback;
        }

        return service.get().suffix(playerId, fallback);
    }

    public static String visibleRank(UUID playerId, String fallback) {
        Optional<VisibilityService> service = service();

        if (service.isEmpty()) {
            return fallback;
        }

        return service.get().state(playerId)
            .filter(VisibilityState::disguised)
            .map(VisibilityState::rank)
            .filter(rank -> !rank.isBlank())
            .orElse(fallback);
    }

    public static String lookupName(String input) {
        return realNameForInput(input).orElse(input);
    }

    public static Optional<String> realNameForInput(String input) {
        String value = input == null ? "" : input.trim();

        if (value.isBlank()) {
            return Optional.empty();
        }

        Optional<VisibilityService> service = service();

        if (service.isEmpty()) {
            return Optional.empty();
        }

        Optional<String> exact = service.get().states()
            .stream()
            .filter(state -> matchesExact(state, value))
            .map(VisibilityState::playerName)
            .findFirst();

        if (exact.isPresent()) {
            return exact;
        }

        String normalized = value.toLowerCase(java.util.Locale.ROOT);
        return service.get().states()
            .stream()
            .filter(state -> startsWith(state, normalized))
            .sorted(Comparator.comparing(
                VisibilityState::visibleName,
                String.CASE_INSENSITIVE_ORDER
            ))
            .map(VisibilityState::playerName)
            .findFirst();
    }

    public static Optional<NetworkPlayerSnapshot> networkPlayer(
        String input,
        Collection<NetworkPlayerSnapshot> players
    ) {
        String value = input == null ? "" : input.trim();

        if (value.isBlank()) {
            return Optional.empty();
        }

        Optional<NetworkPlayerSnapshot> exact = players.stream()
            .filter(player -> player.name().equalsIgnoreCase(value)
                || visibleName(player.uniqueId(), player.name()).equalsIgnoreCase(value))
            .findFirst();

        if (exact.isPresent()) {
            return exact;
        }

        String lookup = lookupName(value);
        Optional<NetworkPlayerSnapshot> lookupExact = players.stream()
            .filter(player -> player.name().equalsIgnoreCase(lookup))
            .findFirst();

        if (lookupExact.isPresent()) {
            return lookupExact;
        }

        String normalized = value.toLowerCase(java.util.Locale.ROOT);
        return players.stream()
            .filter(player -> player.name().toLowerCase(java.util.Locale.ROOT).startsWith(normalized)
                || visibleName(player.uniqueId(), player.name())
                    .toLowerCase(java.util.Locale.ROOT).startsWith(normalized))
            .sorted(Comparator.comparing(
                player -> visibleName(player.uniqueId(), player.name()),
                String.CASE_INSENSITIVE_ORDER
            ))
            .findFirst();
    }

    public static List<String> suggestNetwork(
        CommandSender sender,
        Collection<NetworkPlayerSnapshot> players,
        boolean contactOnly
    ) {
        return players.stream()
            .filter(player -> contactOnly
                ? canContact(sender, player.uniqueId())
                : canSee(sender, player.uniqueId()))
            .map(player -> visibleName(player.uniqueId(), player.name()))
            .distinct()
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    public static List<String> suggestLocal(CommandSender sender, boolean contactOnly) {
        return Bukkit.getOnlinePlayers()
            .stream()
            .filter(player -> contactOnly
                ? canContact(sender, player.getUniqueId())
                : canSee(sender, player.getUniqueId()))
            .map(player -> visibleName(player.getUniqueId(), player.getName()))
            .distinct()
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    public static Optional<String> visibleSuggestion(CommandSender sender, String suggestion) {
        Optional<VisibilityService> service = service();

        if (service.isEmpty() || suggestion == null || suggestion.isBlank()) {
            return Optional.ofNullable(suggestion);
        }

        Optional<VisibilityState> state = service.get().states()
            .stream()
            .filter(value -> value.playerName().equalsIgnoreCase(suggestion))
            .findFirst();

        if (state.isEmpty()) {
            return Optional.of(suggestion);
        }

        VisibilityState value = state.get();

        if (!canSee(sender, value.playerId())) {
            return Optional.empty();
        }

        return Optional.of(value.visibleName());
    }

    public static boolean canSee(CommandSender sender, UUID targetId) {
        Optional<VisibilityService> service = service();

        if (service.isEmpty()) {
            return true;
        }

        return service.get().canSee(new CommandSenderView(sender), targetId);
    }

    public static boolean isVanished(UUID targetId) {
        Optional<VisibilityService> service = service();
        return service.map(value -> value.isVanished(targetId)).orElse(false);
    }

    public static boolean canContact(CommandSender sender, UUID targetId) {
        Optional<VisibilityService> service = service();

        if (service.isEmpty()) {
            return true;
        }

        return service.get().canContact(new CommandSenderView(sender), targetId);
    }

    public static Optional<Player> localPlayer(String input) {
        String lookup = lookupName(input);
        Player exact = Bukkit.getPlayerExact(lookup);

        if (exact != null) {
            return Optional.of(exact);
        }

        String normalized = lookup.toLowerCase(java.util.Locale.ROOT);
        return Bukkit.getOnlinePlayers()
            .stream()
            .filter(player -> player.getName().toLowerCase(java.util.Locale.ROOT)
                .startsWith(normalized))
            .map(Player.class::cast)
            .findFirst();
    }

    private static boolean matchesExact(VisibilityState state, String value) {
        return state.playerName().equalsIgnoreCase(value)
            || state.visibleName().equalsIgnoreCase(value);
    }

    private static boolean startsWith(VisibilityState state, String value) {
        return state.playerName().toLowerCase(java.util.Locale.ROOT).startsWith(value)
            || state.visibleName().toLowerCase(java.util.Locale.ROOT).startsWith(value);
    }

    private static Optional<VisibilityService> service() {
        UtilityCore core = UtilityCore.current();

        if (core == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(core.visibility());
    }
}
