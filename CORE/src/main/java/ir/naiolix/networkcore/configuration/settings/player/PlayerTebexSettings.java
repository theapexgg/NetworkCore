package ir.naiolix.networkcore.configuration.settings.player;

import java.util.List;
import java.util.Objects;

public record PlayerTebexSettings(
    boolean enabled,
    String secret,
    boolean giveItem,
    String storeUrl,
    List<String> giftcardAliases,
    String giftcardPermission,
    String giftcardAdminPermission
) {

    public PlayerTebexSettings {
        if (secret == null) {
            secret = "";
        }
        if (storeUrl == null || storeUrl.isBlank()) {
            storeUrl = "https://store.theapex.gg";
        }
        giftcardAliases = giftcardAliases == null
            ? List.of()
            : List.copyOf(giftcardAliases);
        if (giftcardPermission == null) {
            giftcardPermission = "";
        }
        Objects.requireNonNull(giftcardAdminPermission, "giftcardAdminPermission");
    }

    public boolean configured() {
        String value = secret.trim();
        return !value.isEmpty() && !"change-me".equalsIgnoreCase(value);
    }
}
