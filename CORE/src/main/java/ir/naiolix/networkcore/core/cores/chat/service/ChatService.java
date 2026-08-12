package ir.naiolix.networkcore.core.cores.chat.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.PlayerNetworkService;
import ir.naiolix.networkcore.common.payload.ChatMessagePayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.model.ChatSendResult;
import ir.naiolix.networkcore.core.cores.messaging.mute.MuteQueryService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import ir.naiolix.networkcore.util.frequency.FrequencyService;
import ir.naiolix.networkcore.util.frequency.FrequencyType;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

public final class ChatService {

    private final NetworkCorePlugin plugin;
    private final NetworkService network;
    private final PlayerNetworkService players;
    private final LuckPermsHook luckPerms;
    private final MuteQueryService muteQuery;
    private final FrequencyService frequency;
    private final Supplier<ChatSettings> settings;
    private final ChatMessageService messages;
    private final ChatStateService state;
    private final ChatFormatService formatter;
    private NetworkSubscription subscription;

    public ChatService(
        NetworkCorePlugin plugin,
        NetworkService network,
        PlayerNetworkService players,
        LuckPermsHook luckPerms,
        MuteQueryService muteQuery,
        FrequencyService frequency,
        Supplier<ChatSettings> settings,
        ChatMessageService messages,
        ChatStateService state,
        ChatFormatService formatter
    ) {
        this.plugin = plugin;
        this.network = network;
        this.players = players;
        this.luckPerms = luckPerms;
        this.muteQuery = muteQuery;
        this.frequency = frequency;
        this.settings = settings;
        this.messages = messages;
        this.state = state;
        this.formatter = formatter;
    }

    public void start() {
        this.subscription = this.network.subscribe(NetworkChannel.CHAT, this::handleNetworkChat);
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }
    }

    public CompletionStage<ChatSendResult> chat(Player player, String rawMessage) {
        ChatSettings current = this.settings.get();

        if (!current.policy().enabled()) {
            return CompletableFuture.completedFuture(ChatSendResult.FAILED);
        }

        String message = clean(rawMessage, current.policy().maxMessageLength());

        if (message.isBlank()) {
            notify(player, current.messages().emptyMessage());
            return CompletableFuture.completedFuture(ChatSendResult.EMPTY);
        }

        boolean locked = this.state.locked();
        boolean bypassLock = canBypass(player, current.policy().chatLockBypassPermission());

        if (locked && !bypassLock) {
            notify(player, current.messages().chatLocked());
            return CompletableFuture.completedFuture(ChatSendResult.LOCKED);
        }

        Duration remaining = slowRemaining(player, current);

        if (!remaining.isZero() && !remaining.isNegative()) {
            notify(player, current.messages().slowChatWait(), Map.of(
                "seconds",
                Long.toString(Math.max(1L, remaining.toSeconds()))
            ));
            return CompletableFuture.completedFuture(ChatSendResult.SLOW_MODE);
        }

        if (!rateLimit(player, current)) {
            notify(player, current.messages().rateLimited());
            return CompletableFuture.completedFuture(ChatSendResult.RATE_LIMITED);
        }

        AntiSwearResult filtered = filterSwear(player, message, current);

        if (filtered.blocked()) {
            notify(player, current.messages().swearBlocked());
            return CompletableFuture.completedFuture(ChatSendResult.FAILED);
        }

        String filteredMessage = filtered.message();

        return this.muteQuery.muted(player.getUniqueId())
            .thenCompose(muted -> muted
                ? muted(player, current)
                : publish(player, filteredMessage, current));
    }

    public void clearChat(CommandSender sender) {
        int lines = this.settings.get().policy().clearChatLines();

        for (Player player : Bukkit.getOnlinePlayers()) {
            for (int index = 0; index < lines; index++) {
                player.sendMessage(Component.empty());
            }
        }

        broadcastLocal(this.settings.get().messages().chatCleared(), Map.of(
            "player",
            senderName(sender)
        ));
    }

    public boolean toggleLock() {
        boolean next = !this.state.locked();
        this.state.locked(next);
        return next;
    }

    public void setLock(boolean locked) {
        this.state.locked(locked);
    }

    public void setSlowMode(Duration delay) {
        this.state.slowMode(delay);
    }

    public boolean toggleSpy(Player player) {
        return this.state.toggleSpy(player.getUniqueId());
    }

    public void clearPlayer(Player player) {
        this.state.clear(player.getUniqueId());
    }

    private CompletionStage<ChatSendResult> muted(Player player, ChatSettings current) {
        notify(player, current.messages().muted());
        return CompletableFuture.completedFuture(ChatSendResult.MUTED);
    }

    private CompletionStage<ChatSendResult> publish(
        Player player,
        String message,
        ChatSettings current
    ) {
        return this.players.findActivity(player.getUniqueId())
            .exceptionally(error -> Optional.empty())
            .thenCompose(activity -> publish(player, message, current, activity.orElse(null)));
    }

    private CompletionStage<ChatSendResult> publish(
        Player player,
        String message,
        ChatSettings current,
        NetworkPlayerActivity activity
    ) {
        ChatMessagePayload payload = payload(player, message, current, activity);
        String target = current.policy().globalChat()
            ? "*"
            : this.network.localServer().nodeId();

        this.state.markChat(player.getUniqueId());

        return this.network.publish(
            NetworkChannel.CHAT,
            NetworkMessageType.EVENT,
            target,
            PayloadCodec.encode(payload)
        ).thenApply(result -> published(result, payload));
    }

    private ChatSendResult published(NetworkPublishResult result, ChatMessagePayload payload) {
        if (result == NetworkPublishResult.REJECTED || result == NetworkPublishResult.FAILED) {
            schedule(() -> deliver(payload));
            return ChatSendResult.FAILED;
        }

        return ChatSendResult.SENT;
    }

    private ChatMessagePayload payload(
        Player player,
        String message,
        ChatSettings current,
        NetworkPlayerActivity activity
    ) {
        String realPrefix = current.policy().useLuckPermsPrefix()
            ? this.luckPerms.prefix(player.getUniqueId()).orElse("")
            : "";
        String realSuffix = current.policy().useLuckPermsSuffix()
            ? this.luckPerms.suffix(player.getUniqueId()).orElse("")
            : "";
        String prefix = VisibilityNames.visiblePrefix(player.getUniqueId(), realPrefix);
        String suffix = VisibilityNames.visibleSuffix(player.getUniqueId(), realSuffix);
        int profileLevel = activity == null ? 1 : Math.max(1, activity.profileLevel());
        String chatColor = activity == null || activity.globals() == null
            ? "&f"
            : activity.globals().chatColor();

        return new ChatMessagePayload(
            PayloadKind.CHAT_MESSAGE,
            UUID.randomUUID().toString(),
            player.getUniqueId().toString(),
            chatName(player),
            this.network.localServer().nodeId(),
            prefix,
            suffix,
            message,
            System.currentTimeMillis(),
            profileLevel,
            chatColor == null || chatColor.isBlank() ? "&f" : chatColor
        );
    }

    private void handleNetworkChat(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.CHAT_MESSAGE) {
            return;
        }

        PayloadCodec.decode(message.payload(), ChatMessagePayload.class)
            .ifPresent(payload -> schedule(() -> deliver(payload)));
    }

    private void deliver(ChatMessagePayload payload) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(this.formatter.publicMessage(payload, player));
            playMention(player, payload);
            deliverSpy(player, payload);
        }
    }

    private void deliverSpy(Player player, ChatMessagePayload payload) {
        if (!this.state.spying(player.getUniqueId())) {
            return;
        }

        if (player.getUniqueId().toString().equals(payload.senderId())) {
            return;
        }

        player.sendMessage(this.formatter.spyMessage(payload));
    }

    private void playMention(Player player, ChatMessagePayload payload) {
        if (!this.settings.get().policy().mentionSound()) {
            return;
        }

        if (!this.formatter.mentions(payload, player)) {
            return;
        }

        Sound sound = resolveMentionSound();
        player.playSound(player.getLocation(), sound, 1.0F, 1.2F);
    }

    private AntiSwearResult filterSwear(Player player, String message, ChatSettings current) {
        if (!current.policy().antiSwearEnabled()
            || canBypass(player, current.policy().antiSwearBypassPermission())) {
            return new AntiSwearResult(message, false);
        }

        String filtered = message;
        boolean matched = false;

        for (String blocked : current.policy().blockedWords()) {
            if (blocked == null || blocked.isBlank()) {
                continue;
            }

            String lower = filtered.toLowerCase(Locale.ROOT);
            String word = blocked.toLowerCase(Locale.ROOT);

            if (!lower.contains(word)) {
                continue;
            }

            matched = true;

            if (current.policy().antiSwearAction().equalsIgnoreCase("BLOCK")) {
                return new AntiSwearResult(message, true);
            }

            String replacement = current.policy().antiSwearReplacement();
            filtered = replaceInsensitive(filtered, blocked, replacement);
        }

        return new AntiSwearResult(filtered, false);
    }

    private String replaceInsensitive(String message, String needle, String replacement) {
        return message.replaceAll(
            "(?i)" + java.util.regex.Pattern.quote(needle),
            java.util.regex.Matcher.quoteReplacement(replacement)
        );
    }

    private String chatName(Player player) {
        return VisibilityNames.visibleName(
            player.getUniqueId(),
            PlainTextComponentSerializer.plainText().serialize(player.displayName())
        );
    }

    private String senderName(CommandSender sender) {
        if (sender instanceof Player player) {
            return VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        }

        return sender.getName();
    }

    private Sound resolveMentionSound() {
        try {
            return Sound.valueOf(this.settings.get().policy().mentionSoundName());
        } catch (RuntimeException exception) {
            return Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        }
    }

    private Duration slowRemaining(Player player, ChatSettings current) {
        if (canBypass(player, current.policy().slowChatBypassPermission())) {
            return Duration.ZERO;
        }

        return this.state.remainingSlow(player.getUniqueId(), this.state.slowMode());
    }

    private boolean rateLimit(Player player, ChatSettings current) {
        if (canBypass(player, current.policy().chatBypassPermission())) {
            return true;
        }

        return this.frequency.allow(
            player.getUniqueId(),
            FrequencyType.CHAT,
            current.policy().chatCooldown()
        );
    }

    private boolean canBypass(Player player, String permission) {
        if (permission == null || permission.isBlank()) {
            return false;
        }

        return player.hasPermission(permission)
            || this.luckPerms.hasPermission(player.getUniqueId(), permission);
    }

    private void notify(Player player, String template) {
        notify(player, template, Map.of());
    }

    private void notify(Player player, String template, Map<String, String> replacements) {
        schedule(() -> this.messages.send(player, template, replacements));
    }

    private void broadcastLocal(String template, Map<String, String> replacements) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.messages.send(player, template, replacements);
        }
    }

    private void schedule(Runnable action) {
        if (Bukkit.isPrimaryThread()) {
            action.run();
            return;
        }

        this.plugin.getServer().getScheduler().runTask(this.plugin, action);
    }

    private record AntiSwearResult(String message, boolean blocked) {
    }

    private String clean(String input, int maxLength) {
        String value = input == null ? "" : input.trim();

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength);
    }
}
