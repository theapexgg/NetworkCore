package ir.naiolix.networkcore.api.player;

import java.util.List;

/**
 * Apex Coins wallet + prize ledgers (network-owned).
 */
public record NetworkPlayerWallet(
    int apexCoins,
    List<NetworkAwardedBalance> awardedBalances,
    List<NetworkTebexGiftCard> tebexGiftCards
) {

    public NetworkPlayerWallet {
        if (apexCoins < 0) {
            apexCoins = 0;
        }
        if (awardedBalances == null) {
            awardedBalances = List.of();
        } else {
            awardedBalances = List.copyOf(awardedBalances);
        }
        if (tebexGiftCards == null) {
            tebexGiftCards = List.of();
        } else {
            tebexGiftCards = List.copyOf(tebexGiftCards);
        }
    }

    public static NetworkPlayerWallet empty() {
        return new NetworkPlayerWallet(0, List.of(), List.of());
    }
}
