package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.menus.PunishmentMenuService;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.model.ActivePunishment;
import ir.naiolix.networkcore.core.cores.punishment.service.DurationFormatter;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

@CommandSpec(
    name = "punishments",
    permission = "networkcore.punishment.history",
    description = "List every player with an active punishment.",
    senderTypes = {SenderType.ALL}
)
public final class PunishmentsCommand extends BasePunishmentCommand {

    private final PunishmentServiceImpl service;
    private final PunishmentMenuService menus;

    public PunishmentsCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        CommandTargetResolver targetResolver,
        PunishmentMenuService menus
    ) {
        super(settings, messages);
        this.service = service;
        this.menus = menus;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();
        builder.addSuggest(1, "BAN");
        builder.addSuggest(1, "MUTE");
        builder.addSuggest(1, "BLACKLIST");
        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        PunishmentType filter = null;
        if (!arguments.isEmpty()) {
            try {
                filter = PunishmentType.valueOf(arguments.get(0).toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                failed(sender, arguments, Failed.INVALID_ARGUMENT);
                return;
            }
            if (filter != PunishmentType.BAN
                && filter != PunishmentType.MUTE
                && filter != PunishmentType.BLACKLIST) {
                failed(sender, arguments, Failed.INVALID_ARGUMENT);
                return;
            }
        }

        if (sender instanceof Player player) {
            this.menus.openActiveList(player, filter);
            return;
        }

        sendConsole(sender, filter);
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, "<gray>Use <yellow>/punishments [BAN|MUTE|BLACKLIST]</yellow>.");
    }

    private void sendConsole(CommandSender sender, PunishmentType filter) {
        List<ActivePunishment> actives = this.service.cachedActives(filter);
        String label = filter == null ? "ALL" : filter.name();
        messageService().send(
            sender,
            "<gray>Active punishments <dark_gray>(</dark_gray><white>"
                + label + "</white><dark_gray>)</dark_gray><gray>: <white>"
                + actives.size() + "</white><gray>.</gray>"
        );

        int shown = 0;
        for (ActivePunishment active : actives) {
            if (shown++ >= 50) {
                messageService().send(
                    sender,
                    "<gray>... and <white>" + (actives.size() - 50) + "</white> more.</gray>"
                );
                break;
            }
            String name = active.targetName() == null || active.targetName().isBlank()
                ? active.targetKey()
                : active.targetName();
            messageService().send(
                sender,
                "<yellow>" + name + "</yellow> <dark_gray>»</dark_gray> <red>"
                    + active.type().name() + "</red> <gray>"
                    + DurationFormatter.describe(active.expiresAt())
                    + "</gray> <dark_gray>—</dark_gray> <white>"
                    + active.reason() + "</white>"
            );
        }
    }
}
