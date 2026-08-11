package ir.naiolix.networkcore.api.player;

/**
 * Staff-awarded AC ledger entry (gift cards, vouchers, payouts).
 */
public record NetworkAwardedBalance(
    String label,
    double usdValue,
    long grantedAt,
    String source
) {

    public NetworkAwardedBalance {
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("label cannot be blank");
        }
        if (source == null) {
            source = "";
        }
    }
}
