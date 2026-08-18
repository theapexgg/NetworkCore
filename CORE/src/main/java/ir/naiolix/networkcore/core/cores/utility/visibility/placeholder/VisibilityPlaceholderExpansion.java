package ir.naiolix.networkcore.core.cores.utility.visibility.placeholder;

import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityService;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityState;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class VisibilityPlaceholderExpansion extends PlaceholderExpansion {

    private final VisibilityService visibility;

    public VisibilityPlaceholderExpansion(VisibilityService visibility) {
        this.visibility = visibility;
    }

    @Override
    public String getIdentifier() {
        return "networkcore";
    }

    @Override
    public String getAuthor() {
        return "Naiolix";
    }

    @Override
    public String getVersion() {
        return "1.0-Beta";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String parameters) {
        if (player == null || parameters == null) {
            return "";
        }

        UUID playerId = player.getUniqueId();
        String realName = player.getName() == null ? "" : player.getName();
        Optional<VisibilityState> state = this.visibility.state(playerId);
        String visibleName = this.visibility.displayName(playerId, realName);
        String key = parameters.toLowerCase(Locale.ROOT).trim();

        return switch (key) {
            case "name", "username", "visible_name", "tab_name" -> visibleName;
            case "display_name", "visible_display_name" -> displayName(state, visibleName);
            case "real_name" -> realName;
            case "disguise_name" -> state
                .filter(VisibilityState::disguised)
                .map(VisibilityState::visibleName)
                .orElse(realName);
            case "disguise_rank", "rank" -> state
                .filter(VisibilityState::disguised)
                .map(VisibilityState::rank)
                .orElse("");
            case "disguise_prefix", "prefix" -> state
                .filter(VisibilityState::disguised)
                .map(VisibilityState::prefix)
                .orElse("");
            case "disguise_suffix", "suffix" -> state
                .filter(VisibilityState::disguised)
                .map(VisibilityState::suffix)
                .orElse("");
            case "disguised" -> Boolean.toString(
                state.map(VisibilityState::disguised).orElse(false)
            );
            case "vanished" -> Boolean.toString(
                state.map(VisibilityState::vanished).orElse(false)
            );
            default -> null;
        };
    }

    private String displayName(Optional<VisibilityState> state, String visibleName) {
        if (state.isEmpty() || !state.get().disguised()) {
            return visibleName;
        }

        VisibilityState value = state.get();
        return value.prefix() + visibleName + value.suffix();
    }
}
