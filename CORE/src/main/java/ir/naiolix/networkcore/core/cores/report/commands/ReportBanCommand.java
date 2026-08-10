package ir.naiolix.networkcore.core.cores.report.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkPlayerActivity;
import ir.naiolix.networkcore.api.player.NetworkPlayerSnapshot;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.report.message.ReportMessageService;
import ir.naiolix.networkcore.core.cores.report.service.ReportServiceImpl;
import ir.naiolix.networkcore.libraries.command.AbstractCommand;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.SenderType;
import ir.naiolix.networkcore.libraries.command.annotation.CommandSpec;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@CommandSpec(
    name = "reportban",
    permission = "networkcore.reports.ban",
    description = "Ban a player from creating reports.",
    senderTypes = {SenderType.ALL}
)
public final class ReportBanCommand extends AbstractCommand {

    private static final UUID CONSOLE_ID = new UUID(0L, 0L);

    private final ReportServiceImpl reports;
    private final ReportMessageService messages;
    private final boolean revoke;

    public ReportBanCommand(
        ReportServiceImpl reports,
        ReportMessageService messages,
        boolean revoke
    ) {
        this.reports = reports;
        this.messages = messages;
        this.revoke = revoke;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        if (arguments.size() <= 1) {
            VisibilityNames.suggestNetwork(
                sender,
                PlayerCore.getInstance().players().onlinePlayers(),
                false
            ).forEach(name -> builder.addSuggest(1, name));
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        String targetName = VisibilityNames.lookupName(arguments.getFirst());
        String reason = arguments.size() < 2
            ? "No Reason"
            : String.join(" ", arguments.subList(1, arguments.size()));
        resolve(targetName, sender, reason);
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        String message = this.revoke
            ? NetworkCorePlugin.getInstance().configuration().reportSettings().messages()
                .helpUnreportBan()
            : NetworkCorePlugin.getInstance().configuration().reportSettings().messages()
                .helpReportBan();
        this.messages.send(sender, message);
    }

    @Override
    public void help(CommandSender sender) {
        failed(sender, List.of(), Failed.INVALID_ARGUMENT);
    }

    private void resolve(String input, CommandSender sender, String reason) {
        PlayerCore playerCore = PlayerCore.getInstance();
        String lookup = VisibilityNames.lookupName(input);
        playerCore.players().findOnline(lookup).whenComplete((online, throwable) -> {
            if (throwable == null && online.isPresent()) {
                NetworkPlayerSnapshot snapshot = online.get();
                apply(sender, snapshot.uniqueId(), snapshot.name(), reason);
                return;
            }

            playerCore.players().findActivity(lookup)
                .whenComplete((activity, activityError) -> {
                if (activityError != null || activity.isEmpty()) {
                    Bukkit.getScheduler().runTask(
                        NetworkCorePlugin.getInstance(),
                        () -> this.messages.send(
                            sender,
                            NetworkCorePlugin.getInstance().configuration().reportSettings()
                                .messages().playerNotFound()
                        )
                    );
                    return;
                }

                NetworkPlayerActivity record = activity.get();
                apply(sender, record.uniqueId(), record.name(), reason);
            });
        });
    }

    private void apply(CommandSender sender, UUID targetId, String targetName, String reason) {
        UUID issuerId = sender instanceof Player player ? player.getUniqueId() : CONSOLE_ID;

        if (this.revoke) {
            this.reports.unreportBan(targetId, issuerId, reason)
                .whenComplete((changed, throwable) ->
                    Bukkit.getScheduler().runTask(NetworkCorePlugin.getInstance(), () ->
                        finishRevoke(sender, targetName, reason, changed, throwable)
                    )
                );
            return;
        }

        this.reports.reportBan(targetId, targetName, issuerId, senderName(sender), reason)
            .whenComplete((changed, throwable) -> Bukkit.getScheduler().runTask(
                NetworkCorePlugin.getInstance(),
                () -> finishBan(sender, targetName, reason, throwable)
            ));
    }

    private String senderName(CommandSender sender) {
        if (sender instanceof Player player) {
            return VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        }

        return sender.getName();
    }

    private void finishBan(
        CommandSender sender,
        String targetName,
        String reason,
        Throwable throwable
    ) {
        if (throwable != null) {
            this.messages.send(sender, "<red>Could not report-ban that player.");
            return;
        }

        this.messages.send(
            sender,
            NetworkCorePlugin.getInstance().configuration().reportSettings().messages()
                .reportBanCreated(),
            Map.of("player", targetName, "reason", reason)
        );
    }

    private void finishRevoke(
        CommandSender sender,
        String targetName,
        String reason,
        boolean changed,
        Throwable throwable
    ) {
        if (throwable != null) {
            this.messages.send(sender, "<red>Could not unreport-ban that player.");
            return;
        }

        if (!changed) {
            this.messages.send(
                sender,
                NetworkCorePlugin.getInstance().configuration().reportSettings().messages()
                    .reportBanNotActive()
            );
            return;
        }

        this.messages.send(
            sender,
            NetworkCorePlugin.getInstance().configuration().reportSettings().messages()
                .reportBanRevoked(),
            Map.of("player", targetName, "reason", reason)
        );
    }
}
