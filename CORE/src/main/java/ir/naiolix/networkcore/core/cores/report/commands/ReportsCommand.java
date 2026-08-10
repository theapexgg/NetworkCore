package ir.naiolix.networkcore.core.cores.report.commands;

import ir.naiolix.networkcore.core.cores.report.menus.ReportMenuService;
import ir.naiolix.networkcore.core.cores.report.message.ReportMessageService;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

@CommandSpec(
    name = "reports",
    permission = "networkcore.reports.view",
    description = "Open active network reports.",
    senderTypes = {SenderType.PLAYER}
)
public final class ReportsCommand extends AbstractCommand {

    private final ReportMenuService menus;
    private final ReportMessageService messages;

    public ReportsCommand(ReportMenuService menus, ReportMessageService messages) {
        this.menus = menus;
        this.messages = messages;
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (!(sender instanceof Player player)) {
            failed(sender, arguments, Failed.SENDER_NOT_SUPPORTED);
            return;
        }

        this.menus.open(player);
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        this.messages.send(sender, "<red>You cannot open reports here.");
    }

    @Override
    public void help(CommandSender sender) {
        this.messages.send(sender, "<gray>Use <yellow>/reports</yellow>.");
    }
}
