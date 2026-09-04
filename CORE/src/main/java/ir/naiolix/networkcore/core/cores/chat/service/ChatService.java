package ir.naiolix.networkcore.core.cores.chat.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.common.payload.ChatMessagePayload;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.message.LegacyColorMapper;
import ir.naiolix.networkcore.core.cores.chat.model.ChatGateResult;
import ir.naiolix.networkcore.core.cores.chat.model.ChatSendResult;
import ir.naiolix.networkcore.core.cores.messaging.mute.MuteQueryService;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import ir.naiolix.networkcore.util.compat.LegacyText;
import ir.naiolix.networkcore.util.compat.PlayerCompat;
import ir.naiolix.networkcore.util.compat.SoundCompat;
import ir.naiolix.networkcore.util.frequency.FrequencyService;
import ir.naiolix.networkcore.util.frequency.FrequencyType;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ChatService {

    private final NetworkCorePlugin plugin;
    private final NetworkService network;
    private final LuckPermsHook luckPerms;
    private final MuteQueryService muteQuery;
    private final FrequencyService frequency;
    private final Supplier<ChatSettings> settings;
    private final ChatMessageService messages;
    private final ChatStateService state;
    private final ChatFormatService formatter;
    private final Map<UUID, NetworkPlayerActivity> activityCache;
    private NetworkSubscription subscription;

    public ChatService(
        NetworkCorePlugin plugin,
        NetworkService network,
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
        this.luckPerms = luckPerms;
        this.muteQuery = muteQuery;
        this.frequency = frequency;
        this.settings = settings;
        this.messages = messages;
        this.state = state;
        this.formatter = formatter;
        this.activityCache = new ConcurrentHashMap<>();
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

        this.activityCache.clear();
    }

    public boolean ownsPublicChat() {
        if (apexCorePresent()) {
            return false;
        }
        return this.settings.get().policy().ownsPublicChat(localServerId());
    }

    public boolean moderationEnabled() {
        return this.settings.get().policy().enabled();
    }

    public CompletionStage<ChatSendResult> chat(Player player, String rawMessage) {
        ChatSettings current = this.settings.get();

        if (!ownsPublicChat()) {
            return CompletableFuture.completedFuture(ChatSendResult.FAILED);
        }

        ChatGateResult gate = gatePublicChat(player, rawMessage);

        if (!gate.allowed()) {
            return CompletableFuture.completedFuture(gate.result());
        }

        String filteredMessage = gate.message();

        return this.muteQuery.muted(player.getUniqueId())
            .thenCompose(muted -> muted
                ? muted(player, current)
                : loadActivity(player).thenCompose(activity ->
                    publish(player, filteredMessage, current, activity.orElse(null))));
    }

    /**
     * Lock / slow / rate-limit / anti-swear. Used on every realm, including Teams
     * where ApexCore owns public-chat formatting.
     */
    public ChatGateResult gatePublicChat(Player player, String rawMessage) {
        ChatSettings current = this.settings.get();
        String message = clean(rawMessage, current.policy().maxMessageLength());

        if (message.isBlank()) {
            notify(player, current.messages().emptyMessage());
            return ChatGateResult.deny(ChatSendResult.EMPTY);
        }

        boolean locked = this.state.locked();
        boolean bypassLock = canBypass(player, current.policy().chatLockBypassPermission());

        if (locked && !bypassLock) {
            notify(player, current.messages().chatLocked());
            return ChatGateResult.deny(ChatSendResult.LOCKED);
        }

        Duration remaining = slowRemaining(player, current);

        if (!remaining.isZero() && !remaining.isNegative()) {
            notify(player, current.messages().slowChatWait(), Map.of(
                "seconds",
                Long.toString(Math.max(1L, remaining.toSeconds()))
            ));
            return ChatGateResult.deny(ChatSendResult.SLOW_MODE);
        }

        if (!rateLimit(player, current)) {
            notify(player, current.messages().rateLimited());
            return ChatGateResult.deny(ChatSendResult.RATE_LIMITED);
        }

        AntiSwearResult filtered = filterSwear(player, message, current);

        if (filtered.blocked()) {
            notify(player, current.messages().swearBlocked());
            return ChatGateResult.deny(ChatSendResult.FAILED);
        }

        return ChatGateResult.allow(filtered.message());
    }

    public void rememberChat(Player player) {
        this.state.markChat(player.getUniqueId());
    }

    public void clearChat(CommandSender sender) {
        int lines = this.settings.get().policy().clearChatLines();

        for (Player player : Bukkit.getOnlinePlayers()) {
            for (int index = 0; index < lines; index++) {
                LegacyText.send(player, Component.empty());
            }
        }

        broadcastLocal(this.settings.get().messages().chatCleared(), Map.of(
            "player",
            senderName(sender)
        ));
    }

    public boolean toggleLock(CommandSender actor) {
        boolean next = !this.state.locked();
        setLock(next, actor);
        return next;
    }

    public void setLock(boolean locked, CommandSender actor) {
        this.state.locked(locked);
        ChatSettings current = this.settings.get();
        String template = locked
            ? current.messages().chatLockEnabled()
            : current.messages().chatLockDisabled();
        announce(actor, template, Map.of(), current.policy().broadcastChatLock());
    }

    public void setSlowMode(Duration delay, CommandSender actor) {
        this.state.slowMode(delay);
        ChatSettings current = this.settings.get();

        if (this.state.slowMode().isZero()) {
            announce(actor, current.messages().slowChatDisabled(), Map.of(), true);
            return;
        }

        announce(actor, current.messages().slowChatSet(), Map.of(
            "seconds",
            Long.toString(Math.max(0L, this.state.slowMode().toSeconds()))
        ), true);
    }

    public boolean toggleSpy(Player player) {
        return this.state.toggleSpy(player.getUniqueId());
    }

    public void clearPlayer(Player player) {
        this.state.clear(player.getUniqueId());
        this.activityCache.remove(player.getUniqueId());
    }

    public void invalidateActivity(UUID playerId) {
        if (playerId != null) {
            this.activityCache.remove(playerId);
        }
    }

    private CompletionStage<ChatSendResult> muted(Player player, ChatSettings current) {
        notify(player, current.messages().muted());
        return CompletableFuture.completedFuture(ChatSendResult.MUTED);
    }

    private CompletionStage<Optional<NetworkPlayerActivity>> loadActivity(Player player) {
        NetworkPlayerActivity cached = this.activityCache.get(player.getUniqueId());
        if (cached != null) {
            return CompletableFuture.completedFuture(Optional.of(cached));
        }

        try {
            return PlayerCore.getInstance().players().findActivity(player.getUniqueId())
                .thenApply(activity -> {
                    activity.ifPresent(value -> this.activityCache.put(player.getUniqueId(), value));
                    return activity;
                });
        } catch (IllegalStateException exception) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
    }

    private CompletionStage<ChatSendResult> publish(
        Player player,
        String message,
        ChatSettings current,
        NetworkPlayerActivity activity
    ) {
        String chatColor = resolveChatColor(player, activity);
        message = stripInjectedChatColor(message, chatColor);

        if (canUseMessageColors(player)) {
            message = ChatColor.translateAlternateColorCodes('&', message);
        }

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
        String chatColor = resolveChatColor(player, activity);
        String tag = activity == null || activity.globals() == null
            ? null
            : activity.globals().activeTag();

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
            chatColor,
            tag
        );
    }

    private void handleNetworkChat(NetworkMessage message) {
        if (apexCorePresent() || !this.settings.get().policy().acceptsNetworkChat(localServerId())) {
            return;
        }

        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.CHAT_MESSAGE) {
            return;
        }

        PayloadCodec.decode(message.payload(), ChatMessagePayload.class)
            .ifPresent(payload -> schedule(() -> deliver(payload)));
    }

    private void deliver(ChatMessagePayload payload) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            LegacyText.send(player, this.formatter.publicMessage(payload, player));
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

        LegacyText.send(player, this.formatter.spyMessage(payload));
    }

    private void playMention(Player player, ChatMessagePayload payload) {
        if (!this.settings.get().policy().mentionSound()) {
            return;
        }

        if (!this.formatter.mentions(payload, player)) {
            return;
        }

        Sound sound = resolveMentionSound();

        if (sound != null) {
            player.playSound(player.getLocation(), sound, 1.0F, 1.2F);
        }
    }

    private AntiSwearResult filterSwear(Player player, String message, ChatSettings current) {
        if (!current.policy().antiSwearEnabled()
            || canBypass(player, current.policy().antiSwearBypassPermission())) {
            return new AntiSwearResult(message, false);
        }

        String filtered = message;

        for (String blocked : current.policy().blockedWords()) {
            if (blocked == null || blocked.isBlank()) {
                continue;
            }

            String lower = filtered.toLowerCase(Locale.ROOT);
            String word = blocked.toLowerCase(Locale.ROOT);

            if (!lower.contains(word)) {
                continue;
            }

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
            PlayerCompat.displayName(player)
        );
    }

    private String senderName(CommandSender sender) {
        if (sender instanceof Player player) {
            return VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        }

        return sender.getName();
    }

    private String localServerId() {
        return this.network.localServer().nodeId();
    }

    /** ApexCore formats [item] / [inv] itself — NetworkCore must not MiniMessage the body. */
    private boolean apexCorePresent() {
        return Bukkit.getPluginManager().isPluginEnabled("ApexCore");
    }

    private Sound resolveMentionSound() {
        Sound sound = SoundCompat.find(this.settings.get().policy().mentionSoundName());
        return sound == null ? SoundCompat.mentionFallback() : sound;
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

    private String resolveChatColor(Player player, NetworkPlayerActivity activity) {
        String configured = activity == null || activity.globals() == null
            ? "&f"
            : activity.globals().chatColor();
        return LegacyColorMapper.colorOnly(configured);
    }

    private boolean canUseMessageColors(Player player) {
        return player.isOp()
            || canBypass(player, "networkcore.chat.color")
            || canBypass(player, "apex.chat.color");
    }

    private String stripInjectedChatColor(String message, String chatColor) {
        if (message == null || message.isEmpty()) {
            return message;
        }

        String body = message;
        String color = chatColor == null || chatColor.isBlank()
            ? ""
            : chatColor.replace(ChatColor.COLOR_CHAR, '&').trim();

        if (!color.isEmpty() && body.startsWith(color)) {
            body = body.substring(color.length());
        }

        // Chat-color UIs often prepend &f&l even when the effective color is plain white.
        for (String injected : new String[] {"&f&l", "&l&f", "&f&o", "&o&f"}) {
            if (body.regionMatches(true, 0, injected, 0, injected.length())) {
                body = body.substring(injected.length());
                break;
            }
        }

        while (body.length() >= 2) {
            char marker = body.charAt(0);
            if (marker != '&' && marker != ChatColor.COLOR_CHAR) {
                break;
            }

            char code = Character.toLowerCase(body.charAt(1));
            if ("0123456789abcdefklmnor".indexOf(code) < 0) {
                break;
            }

            body = body.substring(2);
        }

        return body;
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

    private void announce(
        CommandSender actor,
        String template,
        Map<String, String> replacements,
        boolean broadcast
    ) {
        if (broadcast) {
            broadcastLocal(template, replacements);
            if (!(actor instanceof Player)) {
                this.messages.send(actor, template, replacements);
            }
            return;
        }

        this.messages.send(actor, template, replacements);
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
