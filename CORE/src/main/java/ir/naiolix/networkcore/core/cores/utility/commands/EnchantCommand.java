package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "enchant",
    permission = "networkcore.utility.enchant",
    description = "Enchant the held item.",
    senderTypes = {SenderType.PLAYER}
)
public final class EnchantCommand extends BaseUtilityCommand {

    public EnchantCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().enchant(), messages, targets);
    }

    @Override
    protected void executeUtility(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Enchantment enchantment = findEnchantment(arguments.get(0));

        if (enchantment == null) {
            messages().send(sender, settings().messages().invalidItem());
            return;
        }

        int level = arguments.size() < 2 ? 1 : parseLevel(arguments.get(1));

        if (level < 1) {
            messages().send(sender, settings().messages().invalidNumber());
            return;
        }

        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item.getType() == Material.AIR) {
            messages().send(sender, settings().messages().invalidItem());
            return;
        }

        item.addUnsafeEnchantment(enchantment, level);
        messages().send(sender, settings().messages().enchanted(), Map.of(
            "enchant",
            arguments.get(0),
            "level",
            Integer.toString(level)
        ));
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpEnchant());
    }

    private Enchantment findEnchantment(String input) {
        String key = input.toLowerCase(Locale.ROOT).replace(' ', '_');
        return Enchantment.getByKey(NamespacedKey.minecraft(key));
    }

    private int parseLevel(String input) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException exception) {
            return -1;
        }
    }
}
