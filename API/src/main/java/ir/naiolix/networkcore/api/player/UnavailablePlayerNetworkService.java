package ir.naiolix.networkcore.api.player;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class UnavailablePlayerNetworkService implements PlayerNetworkService {

    public static final UnavailablePlayerNetworkService INSTANCE =
        new UnavailablePlayerNetworkService();

    private UnavailablePlayerNetworkService() {
    }

    private static <T> CompletionStage<T> unavailable() {
        return CompletableFuture.failedFuture(
            new IllegalStateException("NetworkCore player service is unavailable.")
        );
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(String playerName) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(UUID uniqueId) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(String playerName) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public Collection<NetworkPlayerSnapshot> onlinePlayers() {
        return List.of();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> grantProfileXp(UUID uniqueId, String name, int amount) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setProfileXp(UUID uniqueId, String name, int profileXp) {
        return unavailable();
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> grantPassiveProfileXp(
        UUID uniqueId,
        String name,
        int amount
    ) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> findWallet(UUID uniqueId) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> setApexCoins(UUID uniqueId, String name, int amount) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> grantApexCoins(UUID uniqueId, String name, int amount) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> addAwardedBalance(
        UUID uniqueId,
        String name,
        NetworkAwardedBalance entry
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> addTebexGiftCard(
        UUID uniqueId,
        String name,
        NetworkTebexGiftCard card
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> voidTebexGiftCard(UUID uniqueId, int cardId) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerWallet> updateTebexGiftCard(
        UUID uniqueId,
        int cardId,
        double remaining,
        boolean voided
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<Integer> allocateFirstJoinNumber() {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> ensureFirstJoin(
        UUID uniqueId,
        String name,
        Instant firstJoinAt,
        int joinNumber
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> addPlaytimeSeconds(
        UUID uniqueId,
        String name,
        long seconds
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> markPlaytimeClaimed(
        UUID uniqueId,
        String name,
        String claimId
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setDailyStreak(
        UUID uniqueId,
        String name,
        int streak,
        long lastDailyClaimMs
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> linkDiscord(
        UUID uniqueId,
        String name,
        String discordId,
        Instant linkedAt
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> unlinkDiscord(UUID uniqueId, String name) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setDiscordVerifyRewardClaimed(
        UUID uniqueId,
        String name,
        boolean claimed
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<Optional<NetworkPlayerActivity>> findByDiscordId(String discordId) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> grantOwnedTag(
        UUID uniqueId,
        String name,
        String tagId
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setActiveTag(
        UUID uniqueId,
        String name,
        String tagId
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setNickname(
        UUID uniqueId,
        String name,
        String nickname
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> setChatColor(
        UUID uniqueId,
        String name,
        String chatColor
    ) {
        return unavailable();
    }

    @Override
    public CompletionStage<NetworkPlayerActivity> upsertGlobals(
        UUID uniqueId,
        String name,
        NetworkPlayerGlobals globals,
        NetworkPlayerWallet wallet
    ) {
        return unavailable();
    }
}
