package ir.naiolix.networkcore.core.cores.player.service;

import ir.naiolix.networkcore.api.player.NetworkAwardedBalance;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerGlobals;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.api.player.NetworkPlayerWallet;
import ir.naiolix.networkcore.api.player.NetworkTebexGiftCard;
import ir.naiolix.networkcore.api.player.PlayerNetworkService;
import ir.naiolix.networkcore.api.player.ProfileProgressionCurve;
import ir.naiolix.networkcore.core.cores.player.cache.PlayerPresenceCache;
import ir.naiolix.networkcore.core.cores.player.repository.PlayerActivityRepository;
import ir.naiolix.networkcore.core.cores.player.repository.PlayerGlobalsRepository;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

public final class PlayerNetworkApiService implements PlayerNetworkService {

    private final PlayerPresenceCache presenceCache;
    private final PlayerActivityRepository activityRepository;
    private final PlayerGlobalsRepository globalsRepository;
    private final Supplier<ProfileProgressionCurve> curve;

    public PlayerNetworkApiService(
        PlayerPresenceCache presenceCache,
        PlayerActivityRepository activityRepository,
        PlayerGlobalsRepository globalsRepository,
        Supplier<ProfileProgressionCurve> curve
    ) {
        this.presenceCache = presenceCache;
        this.activityRepository = activityRepository;
        this.globalsRepository = globalsRepository;
        this.curve = curve;
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(String playerName) {
        Optional<NetworkPlayerSnapshot> direct = this.presenceCache.find(
            VisibilityNames.lookupName(playerName)
        );

        if (direct.isPresent()) {
            return CompletableFuture.completedFuture(direct);
        }

        return CompletableFuture.completedFuture(
            VisibilityNames.networkPlayer(playerName, this.presenceCache.onlinePlayers())
        );
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(UUID uniqueId) {
        return CompletableFuture.completedFuture(this.presenceCache.find(uniqueId));
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(String playerName) {
        return this.activityRepository.findActivity(VisibilityNames.lookupName(playerName));
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId) {
        return this.activityRepository.findActivity(uniqueId);
    }

    @Override
    public Collection<NetworkPlayerSnapshot> onlinePlayers() {
        return this.presenceCache.onlinePlayers();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> grantProfileXp(
        UUID uniqueId,
        String name,
        int amount
    ) {
        return this.activityRepository.grantProfileXp(uniqueId, name, amount);
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setProfileXp(
        UUID uniqueId,
        String name,
        int profileXp
    ) {
        return this.activityRepository.setProfileXp(uniqueId, name, profileXp);
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> grantPassiveProfileXp(
        UUID uniqueId,
        String name,
        int amount
    ) {
        return this.activityRepository.grantPassiveProfileXp(uniqueId, name, amount);
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> findWallet(UUID uniqueId) {
        return this.globalsRepository.findWallet(uniqueId);
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> setApexCoins(UUID uniqueId, String name, int amount) {
        return this.globalsRepository.setApexCoins(uniqueId, name, amount);
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> grantApexCoins(
        UUID uniqueId,
        String name,
        int amount
    ) {
        return this.globalsRepository.grantApexCoins(uniqueId, name, amount);
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> addAwardedBalance(
        UUID uniqueId,
        String name,
        NetworkAwardedBalance entry
    ) {
        return this.globalsRepository.addAwardedBalance(uniqueId, name, entry);
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> addTebexGiftCard(
        UUID uniqueId,
        String name,
        NetworkTebexGiftCard card
    ) {
        return this.globalsRepository.addTebexGiftCard(uniqueId, name, card);
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> voidTebexGiftCard(UUID uniqueId, int cardId) {
        return this.globalsRepository.voidTebexGiftCard(uniqueId, cardId);
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> updateTebexGiftCard(
        UUID uniqueId,
        int cardId,
        double remaining,
        boolean voided
    ) {
        return this.globalsRepository.updateTebexGiftCard(uniqueId, cardId, remaining, voided);
    }

    @Override
    public CompletionStage<Integer> allocateFirstJoinNumber() {
        return this.globalsRepository.allocateFirstJoinNumber();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> ensureFirstJoin(
        UUID uniqueId,
        String name,
        Instant firstJoinAt,
        int joinNumber
    ) {
        return this.globalsRepository.ensureFirstJoin(
            uniqueId,
            name,
            firstJoinAt,
            joinNumber,
            this.curve.get()
        );
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> addPlaytimeSeconds(
        UUID uniqueId,
        String name,
        long seconds
    ) {
        return this.globalsRepository.addPlaytimeSeconds(
            uniqueId,
            name,
            seconds,
            this.curve.get()
        );
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> markPlaytimeClaimed(
        UUID uniqueId,
        String name,
        String claimId
    ) {
        return this.globalsRepository.markPlaytimeClaimed(
            uniqueId,
            name,
            claimId,
            this.curve.get()
        );
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setDailyStreak(
        UUID uniqueId,
        String name,
        int streak,
        long lastDailyClaimMs
    ) {
        return this.globalsRepository.setDailyStreak(
            uniqueId,
            name,
            streak,
            lastDailyClaimMs,
            this.curve.get()
        );
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> linkDiscord(
        UUID uniqueId,
        String name,
        String discordId,
        Instant linkedAt
    ) {
        return this.globalsRepository.linkDiscord(
            uniqueId,
            name,
            discordId,
            linkedAt,
            this.curve.get()
        );
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> unlinkDiscord(UUID uniqueId, String name) {
        return this.globalsRepository.unlinkDiscord(uniqueId, name, this.curve.get());
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setDiscordVerifyRewardClaimed(
        UUID uniqueId,
        String name,
        boolean claimed
    ) {
        return this.globalsRepository.setDiscordVerifyRewardClaimed(
            uniqueId,
            name,
            claimed,
            this.curve.get()
        );
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findByDiscordId(String discordId) {
        return this.globalsRepository.findByDiscordId(discordId, this.curve.get());
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> grantOwnedTag(
        UUID uniqueId,
        String name,
        String tagId
    ) {
        return this.globalsRepository.grantOwnedTag(uniqueId, name, tagId, this.curve.get());
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setActiveTag(
        UUID uniqueId,
        String name,
        String tagId
    ) {
        return this.globalsRepository.setActiveTag(uniqueId, name, tagId, this.curve.get());
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setNickname(
        UUID uniqueId,
        String name,
        String nickname
    ) {
        return this.globalsRepository.setNickname(uniqueId, name, nickname, this.curve.get());
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setChatColor(
        UUID uniqueId,
        String name,
        String chatColor
    ) {
        return this.globalsRepository.setChatColor(uniqueId, name, chatColor, this.curve.get());
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> upsertGlobals(
        UUID uniqueId,
        String name,
        NetworkPlayerGlobals globals,
        NetworkPlayerWallet wallet
    ) {
        return this.globalsRepository.upsertGlobals(
            uniqueId,
            name,
            globals,
            wallet,
            this.curve.get()
        );
    }
}
