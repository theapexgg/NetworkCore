package ir.naiolix.networkcore.core.cores.utility.commands;

import ir.naiolix.networkcore.configuration.settings.utility.UtilitySettings;
import ir.naiolix.networkcore.core.cores.utility.message.UtilityMessageService;
import ir.naiolix.networkcore.core.cores.utility.service.UtilityTargetResolver;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@CommandSpec(
    name = "repair",
    permission = "networkcore.utility.repair",
    description = "Repair the item in hand or inventory.",
    senderTypes = {SenderType.PLAYER}
)
public final class RepairCommand extends BaseUtilityCommand {

    public RepairCommand(
        Supplier<UtilitySettings> settings,
        UtilityMessageService messages,
        UtilityTargetResolver targets
    ) {
        super(settings, value -> value.commands().repair(), messages, targets);
    }

    @Override
    public void executeUtility(CommandSender sender, List<String> arguments) {
        Player player = (Player) sender;
        String mode = arguments.isEmpty() ? "hand" : arguments.get(0).toLowerCase();
        int repaired = "all".equals(mode)
            ? repairAll(player)
            : repair(player.getInventory().getItemInMainHand());

        if (repaired <= 0) {
            messages().send(sender, settings().messages().nothingToRepair());
            return;
        }

        messages().send(sender, settings().messages().repaired(), Map.of("mode", mode));
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        return SuggestsBuilder.builder()
            .addSuggest(1, "hand")
            .addSuggest(1, "all")
            .build();
    }

    @Override
    public void help(CommandSender sender) {
        messages().send(sender, settings().messages().helpRepair());
    }

    private int repairAll(Player player) {
        int repaired = 0;

        for (ItemStack item : player.getInventory().getContents()) {
            repaired += repair(item);
        }

        if (settings().policy().repairAllArmor()) {
            for (ItemStack item : player.getInventory().getArmorContents()) {
                repaired += repair(item);
            }
        }

        return repaired;
    }

    private int repair(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();

        if (!(meta instanceof Damageable damageable) || !damageable.hasDamage()) {
            return 0;
        }

        damageable.setDamage(0);
        item.setItemMeta(meta);
        return 1;
    }
}
