package ir.naiolix.networkcore.core.cores.messaging.service;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.messaging.MessagingService;
import ir.naiolix.networkcore.api.messaging.PrivateMessageResult;
import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkPublishResult;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.PrivateMessagePayload;
import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.cores.messaging.cache.ReplyCache;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.core.cores.messaging.model.ReplyTarget;
import ir.naiolix.networkcore.core.cores.messaging.mute.MuteQueryService;
import ir.naiolix.networkcore.core.cores.messaging.repository.IgnoreRepository;
import ir.naiolix.networkcore.core.cores.player.service.PlayerNetworkApiService;
import ir.naiolix.networkcore.core.cores.utility.UtilityCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.CommandSenderView;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.util.frequency.FrequencyService;
import ir.naiolix.networkcore.util.frequency.FrequencyType;
import org.bukkit.Bukkit;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

public final class PrivateMessageService implements MessagingService {

    private static final Duration REPLY_TTL = Duration.ofMinutes(30L);

    private final NetworkCorePlugin plugin;
    private final NetworkService networkService;
    private final PlayerNetworkApiService playerService;
    private final IgnoreRepository ignoreRepository;
    private final ReplyCache replyCache;
    private final MuteQueryService muteQueryService;
    private final FrequencyService frequencyService;
    private final Supplier<MessagingSettings> settings;
    private final MessagingMessageService messages;
    private final PrivateMessageDeliveryService deliveryService;
    private NetworkSubscription subscription;

    public PrivateMessageService(
        NetworkCorePlugin plugin,
        NetworkService networkService,
        PlayerNetworkApiService playerService,
        IgnoreRepository ignoreRepository,
        ReplyCache replyCache,
        MuteQueryService muteQueryService,
        FrequencyService frequencyService,
        Supplier<MessagingSettings> settings,
        MessagingMessageService messages
    ) {
        this.plugin = plugin;
        this.networkService = networkService;
        this.playerService = playerService;
        this.ignoreRepository = ignoreRepository;
        this.replyCache = replyCache;
        this.muteQueryService = muteQueryService;
        this.frequencyService = frequencyService;
        this.settings = settings;
        this.messages = messages;
        this.deliveryService = new PrivateMessageDeliveryService(
            plugin,
            replyCache,
            settings,
            messages
        );
    }

    public void start() {
        this.subscription = this.networkService.subscribe(
            NetworkChannel.PRIVATE_MESSAGE,
            this::handleNetworkMessage
        );
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }

        this.replyCache.clear();
    }

    @Override
    public CompletionStage<PrivateMessageResult> sendPrivateMessage(
        UUID senderId,
        String senderName,
        String targetName,
        String message
    ) {
        String cleanMessage = cleanMessage(message);

        if (cleanMessage.isBlank()) {
            return completed(PrivateMessageResult.EMPTY_MESSAGE);
        }

        if (!rateLimit(senderId)) {
            return completed(PrivateMessageResult.RATE_LIMITED);
        }

        return this.muteQueryService.muted(senderId)
            .thenCompose(muted -> muted
                ? completed(PrivateMessageResult.SENDER_MUTED)
                : resolveAndSend(senderId, senderName, targetName, cleanMessage));
    }

    public CompletionStage<PrivateMessageResult> reply(
        UUID senderId,
        String senderName,
        String message
    ) {
        Optional<ReplyTarget> replyTarget = this.replyCache.find(senderId, REPLY_TTL);

        if (replyTarget.isEmpty()) {
            return completed(PrivateMessageResult.TARGET_NOT_FOUND);
        }

        ReplyTarget target = replyTarget.get();
        return sendPrivateMessage(senderId, senderName, target.name(), message);
    }

    @Override
    public CompletionStage<Boolean> isIgnoring(UUID viewerId, UUID targetId) {
        return this.ignoreRepository.isIgnoring(viewerId, targetId);
    }

    @Override
    public CompletionStage<Boolean> ignore(
        UUID viewerId,
        String viewerName,
        UUID targetId,
        String targetName
    ) {
        return this.ignoreRepository.ignore(viewerId, viewerName, targetId, targetName);
    }

    @Override
    public CompletionStage<Boolean> unignore(UUID viewerId, UUID targetId) {
        return this.ignoreRepository.unignore(viewerId, targetId);
    }

    @Override
    public CompletionStage<List<String>> ignoredNames(UUID viewerId) {
        return this.ignoreRepository.ignoredNames(viewerId);
    }

    public Optional<ReplyTarget> replyTarget(UUID playerId) {
        return this.replyCache.find(playerId, REPLY_TTL);
    }

    private CompletionStage<PrivateMessageResult> resolveAndSend(
        UUID senderId,
        String senderName,
        String targetName,
        String cleanMessage
    ) {
        String lookupName = VisibilityNames.lookupName(targetName);
        return this.playerService.findOnline(lookupName).thenCompose(optionalTarget -> {
            NetworkPlayerSnapshot target = optionalTarget
                .or(() -> VisibilityNames.networkPlayer(
                    targetName,
                    this.playerService.onlinePlayers()
                ))
                .orElse(null);

            if (target == null) {
                return completed(PrivateMessageResult.TARGET_NOT_FOUND);
            }

            if (target.uniqueId().equals(senderId)
                && this.settings.get().privateMessages().blockSelfMessage()) {
                return completed(PrivateMessageResult.SELF_MESSAGE);
            }

            if (!canContactVanished(senderId, target.uniqueId())) {
                return completed(PrivateMessageResult.TARGET_VANISHED);
            }

            return this.ignoreRepository.isIgnoring(target.uniqueId(), senderId)
                .handle((ignored, throwable) -> throwable == null && Boolean.TRUE.equals(ignored))
                .thenCompose(ignored -> ignored
                    ? completed(PrivateMessageResult.TARGET_IGNORING)
                    : publish(senderId, senderName, target, cleanMessage));
        });
    }

    private CompletionStage<PrivateMessageResult> publish(
        UUID senderId,
        String senderName,
        NetworkPlayerSnapshot target,
        String cleanMessage
    ) {
        PrivateMessagePayload payload = new PrivateMessagePayload(
            PayloadKind.PRIVATE_MESSAGE,
            UUID.randomUUID().toString(),
            senderId.toString(),
            VisibilityNames.visibleName(senderId, senderName),
            target.uniqueId().toString(),
            target.name(),
            this.networkService.localServer().nodeId(),
            target.serverId(),
            cleanMessage,
            System.currentTimeMillis()
        );

        return this.networkService.publish(
            NetworkChannel.PRIVATE_MESSAGE,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        ).thenApply(result -> handlePublishResult(result, senderId, senderName, target, payload));
    }

    private PrivateMessageResult handlePublishResult(
        NetworkPublishResult result,
        UUID senderId,
        String senderName,
        NetworkPlayerSnapshot target,
        PrivateMessagePayload payload
    ) {
        if (result == NetworkPublishResult.REJECTED || result == NetworkPublishResult.FAILED) {
            return PrivateMessageResult.TRANSPORT_UNAVAILABLE;
        }

        this.deliveryService.rememberReply(
            senderId,
            target.uniqueId(),
            target.name(),
            target.serverId()
        );
        this.deliveryService.sendSenderReceipt(
            senderId,
            VisibilityNames.visibleName(target.uniqueId(), target.name()),
            payload.message()
        );
        return PrivateMessageResult.SENT;
    }

    private void handleNetworkMessage(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.PRIVATE_MESSAGE) {
            return;
        }

        PayloadCodec.decode(message.payload(), PrivateMessagePayload.class)
            .ifPresent(this.deliveryService::deliverPayload);
    }

    private String cleanMessage(String input) {
        String value = input == null ? "" : input.trim();
        int maxLength = this.settings.get().privateMessages().maxMessageLength();

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength);
    }

    private boolean rateLimit(UUID playerId) {
        return this.frequencyService.allow(
            playerId,
            FrequencyType.PRIVATE_MESSAGE,
            this.settings.get().privateMessages().rateLimit()
        );
    }

    private boolean canContactVanished(UUID senderId, UUID targetId) {
        UtilityCore core = UtilityCore.current();

        if (core == null || core.visibility() == null) {
            return true;
        }

        org.bukkit.entity.Player sender = Bukkit.getPlayer(senderId);

        if (sender == null) {
            return !core.visibility().isVanished(targetId);
        }

        return core.visibility().canContact(new CommandSenderView(sender), targetId);
    }

    private CompletableFuture<PrivateMessageResult> completed(PrivateMessageResult result) {
        return CompletableFuture.completedFuture(result);
    }
}
