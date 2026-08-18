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
import java.util.Optional;
import java.util.function.Supplier;

@CommandSpec(
    name = "give",
    permission = "networkcore.utility.give",
    description = "Give an item to a player.",
    senderTypes = {SenderType.ALL}
)
public final class GiveCommand extends BaseUtilityCommand {

    public GiveCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().give(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.size() < 2) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Optional<Player> target = targets().resolve(arguments.get(0));

        if (target.isEmpty()) {
            failed(sender, arguments, Failed.PLAYER_NOT_FOUND);
            return;
        }

        ItemStack template = MaterialCompat.item(arguments.get(1));
        Material material = template.getType();

        if (MaterialCompat.isAir(template)) {
            messages().send(sender, settings().messages().invalidItem());
            return;
        }

        int amount = arguments.size() < 3 ? 1 : parseAmount(arguments.get(2));
        int maxAmount = settings().policy().maxGiveAmount();

        if (amount < 1 || amount > maxAmount) {
            messages().send(sender, settings().messages().invalidNumber());
            return;
        }

        Player player = target.get();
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
        messages().send(sender, settings().messages().helpGive());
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
