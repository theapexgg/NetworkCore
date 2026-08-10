package ir.naiolix.networkcore.configuration.settings.chat;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

public record ChatPolicySettings(
    boolean enabled,
    boolean globalChat,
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
        Objects.requireNonNull(chatCooldown, "chatCooldown");
        Objects.requireNonNull(defaultSlowChat, "defaultSlowChat");
        Objects.requireNonNull(chatBypassPermission, "chatBypassPermission");
        Objects.requireNonNull(chatLockBypassPermission, "chatLockBypassPermission");
        Objects.requireNonNull(slowChatBypassPermission, "slowChatBypassPermission");
        Objects.requireNonNull(mentionSoundName, "mentionSoundName");
        Objects.requireNonNull(antiSwearAction, "antiSwearAction");
        Objects.requireNonNull(antiSwearReplacement, "antiSwearReplacement");
        Objects.requireNonNull(antiSwearBypassPermission, "antiSwearBypassPermission");
        blockedWords = List.copyOf(blockedWords);

        if (maxMessageLength < 1) {
            throw new IllegalArgumentException("maxMessageLength must be positive");
        }

        if (clearChatLines < 1) {
            throw new IllegalArgumentException("clearChatLines must be positive");
        }
    }
}
