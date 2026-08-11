package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.PlayerFile;
import ir.naiolix.networkcore.configuration.settings.player.PlayerCommandSettings;
import ir.naiolix.networkcore.configuration.settings.player.PlayerMessages;
import ir.naiolix.networkcore.configuration.settings.player.PlayerNetworkSettings;
import ir.naiolix.networkcore.configuration.settings.player.PlayerProgressionSettings;
import ir.naiolix.networkcore.configuration.settings.player.PlayerSettings;
import ir.naiolix.networkcore.configuration.settings.player.PlayerTebexSettings;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class PlayerSettingsResolver {

    public PlayerSettings resolve() {
        PlayerCommandSettings commands = new PlayerCommandSettings(
            list(PlayerFile.COMMANDS.HUB_ALIASES),
            list(PlayerFile.COMMANDS.LOBBY_ALIASES),
            list(PlayerFile.COMMANDS.SERVER_ALIASES),
            list(PlayerFile.COMMANDS.FIND_ALIASES),
            list(PlayerFile.COMMANDS.SEEN_ALIASES),
            list(PlayerFile.COMMANDS.PING_ALIASES),
            PlayerFile.COMMANDS.HUB_PERMISSION,
            PlayerFile.COMMANDS.LOBBY_PERMISSION,
            PlayerFile.COMMANDS.SERVER_PERMISSION,
            PlayerFile.COMMANDS.FIND_PERMISSION,
            PlayerFile.COMMANDS.SEEN_PERMISSION,
            PlayerFile.COMMANDS.PING_PERMISSION
        );
        PlayerNetworkSettings network = new PlayerNetworkSettings(
            PlayerFile.NETWORK.HUB_SERVER,
            set(PlayerFile.NETWORK.KNOWN_SERVERS),
            displayNames(PlayerFile.NETWORK.SERVER_DISPLAY_NAMES),
            set(PlayerFile.NETWORK.HIDDEN_SERVERS),
            PlayerFile.NETWORK.HIDDEN_BYPASS_PERMISSION,
            Duration.ofMillis(PlayerFile.NETWORK.HEARTBEAT_INTERVAL_MS),
            Duration.ofMillis(PlayerFile.NETWORK.STALE_SERVER_AFTER_MS),
            Duration.ofMillis(PlayerFile.NETWORK.PLAYER_CACHE_TTL_MS)
        );
        PlayerMessages messages = messages();
        PlayerProgressionSettings progression = new PlayerProgressionSettings(
            PlayerFile.PROGRESSION.XP_PER_LEVEL_1_50,
            PlayerFile.PROGRESSION.XP_PER_LEVEL_50_100,
            PlayerFile.PROGRESSION.XP_PER_LEVEL_100_PLUS,
            PlayerFile.PROGRESSION.XP_PER_LEVEL_100_PLUS_GROWTH_EVERY,
            PlayerFile.PROGRESSION.XP_PER_LEVEL_100_PLUS_GROWTH,
            PlayerFile.PROGRESSION.XP_PER_LEVEL_CENTURY_BONUS,
            PlayerFile.PROGRESSION.PROFILE_XP_SCALE_AT_100_PLUS,
            PlayerFile.PROGRESSION.PROFILE_XP_PASSIVE_DISABLED_AT_100_PLUS,
            PlayerFile.PROGRESSION.APEX_IMPORT_DATABASE
        );
        PlayerTebexSettings tebex = new PlayerTebexSettings(
            PlayerFile.TEBEX.ENABLED,
            PlayerFile.TEBEX.SECRET,
            PlayerFile.TEBEX.GIVE_ITEM,
            PlayerFile.TEBEX.STORE_URL,
            list(PlayerFile.TEBEX.GIFTCARD_ALIASES),
            PlayerFile.TEBEX.GIFTCARD_PERMISSION,
            PlayerFile.TEBEX.GIFTCARD_ADMIN_PERMISSION
        );

        return new PlayerSettings(commands, network, messages, progression, tebex);
    }

    private PlayerMessages messages() {
        return new PlayerMessages(
            PlayerFile.MESSAGES.ONLY_PLAYER,
            PlayerFile.MESSAGES.NO_PERMISSION,
            PlayerFile.MESSAGES.INVALID_ARGUMENT,
            PlayerFile.MESSAGES.PLAYER_NOT_FOUND,
            PlayerFile.MESSAGES.ERROR,
            PlayerFile.MESSAGES.TRANSFER_REQUESTED,
            PlayerFile.MESSAGES.TRANSFER_DENIED,
            PlayerFile.MESSAGES.SERVER_UNKNOWN,
            PlayerFile.MESSAGES.SERVER_CURRENT,
            PlayerFile.MESSAGES.FIND_ONLINE,
            PlayerFile.MESSAGES.FIND_OFFLINE,
            PlayerFile.MESSAGES.SEEN_ONLINE,
            PlayerFile.MESSAGES.SEEN_OFFLINE,
            PlayerFile.MESSAGES.PING,
            PlayerFile.MESSAGES.HELP_HUB,
            PlayerFile.MESSAGES.HELP_SERVER,
            PlayerFile.MESSAGES.HELP_FIND,
            PlayerFile.MESSAGES.HELP_SEEN,
            PlayerFile.MESSAGES.HELP_PING
        );
    }

    private List<String> list(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .toList();
    }

    private Map<String, String> displayNames(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && value.contains("="))
            .map(String::trim)
            .collect(Collectors.toUnmodifiableMap(
                value -> value.substring(0, value.indexOf('=')).trim(),
                value -> value.substring(value.indexOf('=') + 1).trim()
            ));
    }

    private Set<String> set(Collection<String> values) {
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .collect(Collectors.toUnmodifiableSet());
    }
}
