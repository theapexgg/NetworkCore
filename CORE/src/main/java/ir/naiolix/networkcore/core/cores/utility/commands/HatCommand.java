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
import java.util.function.Supplier;

@CommandSpec(
    name = "hat",
    permission = "networkcore.utility.hat",
    description = "Wear the item in your hand.",
    senderTypes = {SenderType.PLAYER}
)
public final class HatCommand extends BaseUtilityCommand {

    public HatCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().hat(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        ItemStack hand = InventoryCompat.mainHand(player.getInventory());

        if (hand == null || hand.getType() == Material.AIR) {
            messages().send(sender, settings().messages().hatEmpty());
            return;
        }

        ItemStack helmet = player.getInventory().getHelmet();
        player.getInventory().setHelmet(hand.clone());
        InventoryCompat.mainHand(player.getInventory(), helmet);
        messages().send(sender, settings().messages().hat());
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().hat());
    }
}
