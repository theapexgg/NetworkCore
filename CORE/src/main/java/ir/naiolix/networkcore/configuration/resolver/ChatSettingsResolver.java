package ir.naiolix.networkcore.configuration.resolver;

import ir.naiolix.networkcore.configuration.files.ChatFile;
import ir.naiolix.networkcore.configuration.settings.chat.ChatCommandSettings;
import ir.naiolix.networkcore.configuration.settings.chat.ChatCommandState;
import ir.naiolix.networkcore.configuration.settings.chat.ChatFormatSettings;
import ir.naiolix.networkcore.configuration.settings.chat.ChatMessages;
import ir.naiolix.networkcore.configuration.settings.chat.ChatPolicySettings;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.format.ChatFormatDefaults;

import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class ChatSettingsResolver {

    private final Supplier<Map<String, String>> catalogTagDisplays;

    public ChatSettingsResolver() {
        this(Map::of);
    }

    public ChatSettingsResolver(Supplier<Map<String, String>> catalogTagDisplays) {
        this.catalogTagDisplays = catalogTagDisplays == null ? Map::of : catalogTagDisplays;
    }

    public ChatSettings resolve() {
        ChatCommandSettings commands = new ChatCommandSettings(
            state(
                ChatFile.COMMANDS.CLEAR_CHAT_ENABLED,
                ChatFile.COMMANDS.CLEAR_CHAT_ALIASES,
                ChatFile.COMMANDS.CLEAR_CHAT_PERMISSION
            ),
            state(
                ChatFile.COMMANDS.CHAT_LOCK_ENABLED,
                ChatFile.COMMANDS.CHAT_LOCK_ALIASES,
                ChatFile.COMMANDS.CHAT_LOCK_PERMISSION
            ),
            state(
                ChatFile.COMMANDS.SLOW_CHAT_ENABLED,
                ChatFile.COMMANDS.SLOW_CHAT_ALIASES,
                ChatFile.COMMANDS.SLOW_CHAT_PERMISSION
            ),
            state(
                ChatFile.COMMANDS.CHAT_SPY_ENABLED,
                ChatFile.COMMANDS.CHAT_SPY_ALIASES,
                ChatFile.COMMANDS.CHAT_SPY_PERMISSION
            )
        );
        ChatPolicySettings policy = new ChatPolicySettings(
            ChatFile.POLICY.ENABLED,
            ChatFile.POLICY.GLOBAL_CHAT,
            ChatFile.POLICY.RECEIVE_NETWORK_CHAT,
            list(ChatFile.POLICY.DEFER_ON_SERVER_PREFIXES),
            ChatFile.POLICY.USE_LUCKPERMS_PREFIX,
            ChatFile.POLICY.USE_LUCKPERMS_SUFFIX,
            ChatFile.POLICY.MENTION_HIGHLIGHT,
            ChatFile.POLICY.MENTION_SOUND,
            ChatFile.POLICY.BROADCAST_CHAT_LOCK,
            ChatFile.POLICY.MAX_MESSAGE_LENGTH,
            Duration.ofMillis(ChatFile.POLICY.CHAT_COOLDOWN_MS),
            Duration.ofSeconds(ChatFile.POLICY.DEFAULT_SLOW_CHAT_SECONDS),
            ChatFile.POLICY.CLEAR_CHAT_LINES,
            ChatFile.POLICY.CHAT_BYPASS_PERMISSION,
            ChatFile.POLICY.CHAT_LOCK_BYPASS_PERMISSION,
            ChatFile.POLICY.SLOW_CHAT_BYPASS_PERMISSION,
            ChatFile.POLICY.MENTION_SOUND_NAME,
            ChatFile.POLICY.ANTI_SWEAR_ENABLED,
            ChatFile.POLICY.ANTI_SWEAR_ACTION,
            ChatFile.POLICY.ANTI_SWEAR_REPLACEMENT,
            ChatFile.POLICY.ANTI_SWEAR_BYPASS_PERMISSION,
            list(ChatFile.POLICY.BLOCKED_WORDS)
        );
        ChatFormatSettings format = new ChatFormatSettings(
            ChatFormatDefaults.normalizePublicChat(ChatFile.FORMAT.PUBLIC_CHAT),
            ChatFile.FORMAT.SPY_CHAT,
            ChatFile.FORMAT.MENTION,
            mergeTagDisplays()
        );
        ChatMessages messages = new ChatMessages(
            ChatFile.MESSAGES.ONLY_PLAYER,
            ChatFile.MESSAGES.NO_PERMISSION,
            ChatFile.MESSAGES.INVALID_ARGUMENT,
            ChatFile.MESSAGES.PLAYER_NOT_FOUND,
            ChatFile.MESSAGES.COMMAND_DISABLED,
            ChatFile.MESSAGES.ERROR,
            ChatFile.MESSAGES.EMPTY_MESSAGE,
            ChatFile.MESSAGES.MUTED,
            ChatFile.MESSAGES.SWEAR_BLOCKED,
            ChatFile.MESSAGES.RATE_LIMITED,
            ChatFile.MESSAGES.CHAT_LOCKED,
            ChatFile.MESSAGES.CHAT_LOCK_ENABLED,
            ChatFile.MESSAGES.CHAT_LOCK_DISABLED,
            ChatFile.MESSAGES.CHAT_CLEARED,
            ChatFile.MESSAGES.SLOW_CHAT_SET,
            ChatFile.MESSAGES.SLOW_CHAT_DISABLED,
            ChatFile.MESSAGES.SLOW_CHAT_WAIT,
            ChatFile.MESSAGES.CHAT_SPY_ENABLED,
            ChatFile.MESSAGES.CHAT_SPY_DISABLED,
            ChatFile.MESSAGES.HELP_CLEAR_CHAT,
            ChatFile.MESSAGES.HELP_CHAT_LOCK,
            ChatFile.MESSAGES.HELP_SLOW_CHAT,
            ChatFile.MESSAGES.HELP_CHAT_SPY
        );

        return new ChatSettings(commands, policy, format, messages);
    }

    private Map<String, String> mergeTagDisplays() {
        Map<String, String> catalog = this.catalogTagDisplays.get();
        Map<String, String> merged = new LinkedHashMap<>(
            catalog == null ? Map.of() : catalog
        );

        if (ChatFile.FORMAT.TAG_DISPLAYS != null) {
            for (Map.Entry<String, String> entry : ChatFile.FORMAT.TAG_DISPLAYS.entrySet()) {
                if (entry.getKey() == null || entry.getKey().isBlank()) {
                    continue;
                }

                if (entry.getValue() == null || entry.getValue().isBlank()) {
                    continue;
                }

                merged.put(entry.getKey().toLowerCase(Locale.ROOT), entry.getValue().trim());
            }
        }

        return Map.copyOf(merged);
    }

    private List<String> list(Collection<String> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private ChatCommandState state(
        boolean enabled,
        Collection<String> aliases,
        String permission
    ) {
        List<String> safeAliases = aliases == null ? List.of() : List.copyOf(aliases);
        String safePermission = permission == null ? "" : permission;

        return new ChatCommandState(enabled, safeAliases, safePermission);
    }
}
