package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.util.compat.MaterialCompat;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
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
    name = "item",
    permission = "networkcore.utility.item",
    description = "Give yourself an item.",
    senderTypes = {SenderType.PLAYER}
)
public final class ItemCommand extends BaseUtilityCommand {

    public ItemCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().item(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        ItemStack template = MaterialCompat.item(arguments.get(0));
        Material material = template.getType();

        if (MaterialCompat.isAir(template)) {
            messages().send(sender, settings().messages().invalidItem());
            return;
        }

        int amount = arguments.size() < 2 ? 1 : parseAmount(arguments.get(1));

        if (amount < 1 || amount > settings().policy().maxGiveAmount()) {
            messages().send(sender, settings().messages().invalidNumber());
            return;
        }

        Player player = (Player) sender;
        give(player, template, amount);
        messages().send(sender, settings().messages().given(), Map.of(
            "player",
            player.getName(),
            "item",
            material.name().toLowerCase(),
            "amount",
            Integer.toString(amount)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpItem());
    }

    private void give(Player player, ItemStack template, int amount) {
        int remaining = amount;
        int maxStack = template.getType().getMaxStackSize();

        while (remaining > 0) {
            int stackAmount = Math.min(maxStack, remaining);
            ItemStack item = template.clone();
            item.setAmount(stackAmount);
            player.getInventory().addItem(item);
            remaining -= stackAmount;
        }
    }

    private int parseAmount(String input) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException exception) {
            return -1;
        }
    }
}
