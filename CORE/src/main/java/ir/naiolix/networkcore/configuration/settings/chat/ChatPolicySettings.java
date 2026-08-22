package ir.naiolix.networkcore.configuration.settings.chat;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record ChatPolicySettings(
    boolean enabled,
    boolean globalChat,
    boolean receiveNetworkChat,
    List<String> deferOnServerPrefixes,
    boolean useLuckPermsPrefix,
    boolean useLuckPermsSuffix,
    boolean mentionHighlight,
    boolean mentionSound,
    boolean broadcastChatLock,
    int maxMessageLength,
    Duration chatCooldown,
    Duration defaultSlowChat,
    int clearChatLines,
    String chatBypassPermission,
    String chatLockBypassPermission,
    String slowChatBypassPermission,
    String mentionSoundName,
    boolean antiSwearEnabled,
    String antiSwearAction,
    String antiSwearReplacement,
    String antiSwearBypassPermission,
    List<String> blockedWords
) {

    public ChatPolicySettings {
        Objects.requireNonNull(deferOnServerPrefixes, "deferOnServerPrefixes");
        Objects.requireNonNull(chatCooldown, "chatCooldown");
        Objects.requireNonNull(defaultSlowChat, "defaultSlowChat");
        Objects.requireNonNull(chatBypassPermission, "chatBypassPermission");
        Objects.requireNonNull(chatLockBypassPermission, "chatLockBypassPermission");
        Objects.requireNonNull(slowChatBypassPermission, "slowChatBypassPermission");
        Objects.requireNonNull(mentionSoundName, "mentionSoundName");
        Objects.requireNonNull(antiSwearAction, "antiSwearAction");
        Objects.requireNonNull(antiSwearReplacement, "antiSwearReplacement");
        Objects.requireNonNull(antiSwearBypassPermission, "antiSwearBypassPermission");
        deferOnServerPrefixes = List.copyOf(deferOnServerPrefixes);
        blockedWords = List.copyOf(blockedWords);

        if (maxMessageLength < 1) {
            throw new IllegalArgumentException("maxMessageLength must be positive");
        }

        if (clearChatLines < 1) {
            throw new IllegalArgumentException("clearChatLines must be positive");
        }
    }

    public boolean deferredOn(String serverId) {
        if (serverId == null || serverId.isBlank() || deferOnServerPrefixes.isEmpty()) {
            return false;
        }

        String lower = serverId.toLowerCase(Locale.ROOT);

        for (String prefix : deferOnServerPrefixes) {
            if (prefix == null || prefix.isBlank()) {
                continue;
            }

            if (lower.startsWith(prefix.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }

        return false;
    }

    /**
     * Whether NetworkCore formats public chat on this node.
     * Deferred realms (Teams) keep Apex formatting; lock / slow / filter still apply.
     */
    public boolean ownsPublicChat(String serverId) {
        return enabled && !deferredOn(serverId);
    }

    public boolean acceptsNetworkChat(String serverId) {
        return enabled && receiveNetworkChat && !deferredOn(serverId);
    }
}
