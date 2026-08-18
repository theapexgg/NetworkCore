package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.util.compat.InventoryCompat;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "more",
    permission = "networkcore.utility.more",
    description = "Fill the held item stack.",
    senderTypes = {SenderType.PLAYER}
)
public final class MoreCommand extends BaseUtilityCommand {

    public MoreCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().more(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        ItemStack item = InventoryCompat.mainHand(player.getInventory());

        if (item.getType() == Material.AIR) {
            messages().send(sender, settings().messages().invalidItem());
            return;
        }

        int amount = item.getMaxStackSize();
        item.setAmount(amount);
        messages().send(sender, settings().messages().more(), Map.of(
            "amount",
            Integer.toString(amount)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().more(), Map.of("amount", "64"));
    }
}
