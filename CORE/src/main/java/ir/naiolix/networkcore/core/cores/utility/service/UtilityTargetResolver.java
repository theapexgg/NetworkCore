package ir.naiolix.networkcore.core.cores.utility.service;

import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

public final class UtilityTargetResolver {

    public Optional<Player> resolve(String input) {
        return VisibilityNames.localPlayer(input);
    }

    public List<String> onlineNames() {
        return onlineNames(null);
    }

    public List<String> onlineNames(CommandSender sender) {
        return VisibilityNames.suggestLocal(sender, false);
    }
}
