package ir.naiolix.networkcore.api.player;

/**
 * Tebex gift card bound to a network player.
 */
public record NetworkTebexGiftCard(
    int id,
    String code,
    double amount,
    double remaining,
    String currency,
    String note,
    long createdAt,
    String createdBy,
    boolean voided
) {

    public NetworkTebexGiftCard {
        if (code == null) {
            code = "";
        }
        if (currency == null || currency.isBlank()) {
            currency = "USD";
        }
        if (note == null) {
            note = "";
        }
        if (createdBy == null || createdBy.isBlank()) {
            createdBy = "system";
        }
    }
}
