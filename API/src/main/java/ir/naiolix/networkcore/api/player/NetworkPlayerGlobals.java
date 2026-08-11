package ir.naiolix.networkcore.api.player;

import java.time.Instant;
import java.util.List;

/**
 * Network-owned permanent player globals (not KitPvP-seasonal).
 * NameMC claims stay realm-local in ApexCore.
 */
public record NetworkPlayerGlobals(
    int apexCoins,
    Instant firstJoinAt,
    int joinNumber,
    long playtimeSeconds,
    List<String> claimedPlaytime,
    int dailyStreak,
    long lastDailyClaim,
    boolean discordLinked,
    Instant discordLinkedAt,
    String discordId,
    boolean discordVerifyRewardClaimed,
    List<String> ownedTags,
    String activeTag,
    String nickname,
    String chatColor
) {

    public static NetworkPlayerGlobals empty() {
        return new NetworkPlayerGlobals(
            0,
            null,
            0,
            0L,
            List.of(),
            0,
            0L,
            false,
            null,
            null,
            false,
            List.of(),
            null,
            null,
            "&f"
        );
    }

    public NetworkPlayerGlobals {
        if (apexCoins < 0) {
            apexCoins = 0;
        }
        if (joinNumber < 0) {
            joinNumber = 0;
        }
        if (playtimeSeconds < 0L) {
            playtimeSeconds = 0L;
        }
        if (claimedPlaytime == null) {
            claimedPlaytime = List.of();
        } else {
            claimedPlaytime = List.copyOf(claimedPlaytime);
        }
        if (dailyStreak < 0) {
            dailyStreak = 0;
        }
        if (lastDailyClaim < 0L) {
            lastDailyClaim = 0L;
        }
        if (ownedTags == null) {
            ownedTags = List.of();
        } else {
            ownedTags = List.copyOf(ownedTags);
        }
        if (chatColor == null || chatColor.isBlank()) {
            chatColor = "&f";
        }
        if (discordId != null && discordId.isBlank()) {
            discordId = null;
        }
        if (activeTag != null && activeTag.isBlank()) {
            activeTag = null;
        }
        if (nickname != null && nickname.isBlank()) {
            nickname = null;
        }
    }
}
