package ir.naiolix.networkcore.api.player;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

public interface PlayerNetworkService {

    CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(String playerName);

    CompletionStage<Optional<NetworkPlayerSnapshot>> findOnline(UUID uniqueId);

    CompletionStage<Optional<NetworkPlayerActivity>> findActivity(String playerName);

    CompletionStage<Optional<NetworkPlayerActivity>> findActivity(UUID uniqueId);

    Collection<NetworkPlayerSnapshot> onlinePlayers();

    CompletionStage<NetworkPlayerActivity> grantProfileXp(
        UUID uniqueId,
        String name,
        int amount
    );

    CompletionStage<NetworkPlayerActivity> setProfileXp(
        UUID uniqueId,
        String name,
        int profileXp
    );

    CompletionStage<Optional<NetworkPlayerActivity>> grantPassiveProfileXp(
        UUID uniqueId,
        String name,
        int amount
    );

    // ── Wallet / Apex Coins ─────────────────────────────────────────────────

    CompletionStage<NetworkPlayerWallet> findWallet(UUID uniqueId);

    CompletionStage<NetworkPlayerWallet> setApexCoins(UUID uniqueId, String name, int amount);

    CompletionStage<NetworkPlayerWallet> grantApexCoins(UUID uniqueId, String name, int amount);

    CompletionStage<NetworkPlayerWallet> addAwardedBalance(
        UUID uniqueId,
        String name,
        NetworkAwardedBalance entry
    );

    CompletionStage<NetworkPlayerWallet> addTebexGiftCard(
        UUID uniqueId,
        String name,
        NetworkTebexGiftCard card
    );

    CompletionStage<NetworkPlayerWallet> voidTebexGiftCard(UUID uniqueId, int cardId);

    CompletionStage<NetworkPlayerWallet> updateTebexGiftCard(
        UUID uniqueId,
        int cardId,
        double remaining,
        boolean voided
    );

    // ── Join identity ───────────────────────────────────────────────────────

    CompletionStage<Integer> allocateFirstJoinNumber();

    CompletionStage<NetworkPlayerActivity> ensureFirstJoin(
        UUID uniqueId,
        String name,
        Instant firstJoinAt,
        int joinNumber
    );

    // ── Playtime / retention ────────────────────────────────────────────────

    CompletionStage<NetworkPlayerActivity> addPlaytimeSeconds(
        UUID uniqueId,
        String name,
        long seconds
    );

    CompletionStage<NetworkPlayerActivity> markPlaytimeClaimed(
        UUID uniqueId,
        String name,
        String claimId
    );

    CompletionStage<NetworkPlayerActivity> setDailyStreak(
        UUID uniqueId,
        String name,
        int streak,
        long lastDailyClaimMs
    );

    // ── Discord ─────────────────────────────────────────────────────────────

    CompletionStage<NetworkPlayerActivity> linkDiscord(
        UUID uniqueId,
        String name,
        String discordId,
        Instant linkedAt
    );

    CompletionStage<NetworkPlayerActivity> unlinkDiscord(UUID uniqueId, String name);

    CompletionStage<NetworkPlayerActivity> setDiscordVerifyRewardClaimed(
        UUID uniqueId,
        String name,
        boolean claimed
    );

    CompletionStage<Optional<NetworkPlayerActivity>> findByDiscordId(String discordId);

    // ── Cosmetics ───────────────────────────────────────────────────────────

    CompletionStage<NetworkPlayerActivity> grantOwnedTag(
        UUID uniqueId,
        String name,
        String tagId
    );

    CompletionStage<NetworkPlayerActivity> setActiveTag(
        UUID uniqueId,
        String name,
        String tagId
    );

    CompletionStage<NetworkPlayerActivity> setNickname(
        UUID uniqueId,
        String name,
        String nickname
    );

    CompletionStage<NetworkPlayerActivity> setChatColor(
        UUID uniqueId,
        String name,
        String chatColor
    );

    /**
     * Bulk upsert used by Apex import / admin sync of network globals.
     */
    CompletionStage<NetworkPlayerActivity> upsertGlobals(
        UUID uniqueId,
        String name,
        NetworkPlayerGlobals globals,
        NetworkPlayerWallet wallet
    );
}
