package ir.naiolix.networkcore.core.cores.report.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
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
import ir.naiolix.networkcore.util.frequency.FrequencyService;
import ir.naiolix.networkcore.util.frequency.FrequencyType;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@CommandSpec(
    name = "report",
    permission = "",
    description = "Report a player to network staff.",
    senderTypes = {SenderType.PLAYER}
)
public final class ReportCommand extends AbstractCommand {

    private final ReportServiceImpl reports;
    private final ReportMessageService messages;
    private final FrequencyService frequency;

    public ReportCommand(
        ReportServiceImpl reports,
        ReportMessageService messages,
        FrequencyService frequency
    ) {
        this.reports = reports;
        this.messages = messages;
        this.frequency = frequency;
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
        if (!(sender instanceof Player player)) {
            failed(sender, arguments, Failed.SENDER_NOT_SUPPORTED);
            return;
        }

        if (arguments.isEmpty()) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        Duration cooldown = NetworkCorePlugin.getInstance()
            .configuration()
            .reportSettings()
            .policy()
            .reportCooldown();

        if (!this.frequency.allow(player.getUniqueId(), FrequencyType.REPORT, cooldown)) {
            this.messages.send(player, settingsMessageCooldown(), Map.of(
                "time",
                describe(cooldown)
            ));
            return;
        }

        this.reports.reportBanReason(player.getUniqueId()).whenComplete((banReason, throwable) -> {
            if (throwable != null || banReason.isPresent()) {
                Bukkit.getScheduler().runTask(
                    NetworkCorePlugin.getInstance(),
                    () -> this.messages.send(player, settingsMessageReportBanned(), Map.of(
                        "reason",
                        banReason.orElse("Report abuse")
                    ))
                );
                return;
            }

            resolveTarget(player, arguments);
        });
    }

    @Override
    public void failed(CommandSender sender, List<String> arguments, Failed failed) {
        this.messages.send(sender, settingsMessageHelp());
    }

    @Override
    public void help(CommandSender sender) {
        failed(sender, List.of(), Failed.INVALID_ARGUMENT);
    }

    private void resolveTarget(Player reporter, List<String> arguments) {
        String targetName = VisibilityNames.lookupName(arguments.getFirst());
        String reason = arguments.size() < 2
            ? "No Reason"
            : String.join(" ", arguments.subList(1, arguments.size()));
        PlayerCore playerCore = PlayerCore.getInstance();
        playerCore.players().findOnline(targetName).whenComplete((target, throwable) -> {
            if (throwable != null || target.isEmpty()) {
                Bukkit.getScheduler().runTask(
                    NetworkCorePlugin.getInstance(),
                    () -> this.messages.send(reporter, settingsMessagePlayerNotFound())
                );
                return;
            }

            create(reporter, target.get(), reason);
        });
    }

    private void create(Player reporter, NetworkPlayerSnapshot target, String reason) {
        this.reports.create(
            reporter.getUniqueId(),
            VisibilityNames.visibleName(reporter.getUniqueId(), reporter.getName()),
            target.uniqueId(),
            VisibilityNames.visibleName(target.uniqueId(), target.name()),
            target.serverId(),
            reason
        ).whenComplete((record, throwable) -> Bukkit.getScheduler().runTask(
            NetworkCorePlugin.getInstance(),
            () -> finish(reporter, target, reason, throwable)
        ));
    }

    private void finish(
        Player reporter,
        NetworkPlayerSnapshot target,
        String reason,
        Throwable throwable
    ) {
        if (throwable != null) {
            this.messages.send(reporter, "<red>Could not create that report.");
            return;
        }

        this.messages.send(reporter, settingsMessageReported(), Map.of(
            "target",
            VisibilityNames.visibleName(target.uniqueId(), target.name()),
            "reason",
            reason
        ));
    }

    private String describe(Duration duration) {
        long seconds = Math.max(1L, duration.toSeconds());
        long minutes = seconds / 60L;

        if (minutes > 0L) {
            return minutes + "m";
        }

        return seconds + "s";
    }

    private String settingsMessageReported() {
        return reportMessages().reported();
    }

    private String settingsMessageCooldown() {
        return reportMessages().cooldown();
    }

    private String settingsMessageReportBanned() {
        return reportMessages().reportBanned();
    }

    private String settingsMessagePlayerNotFound() {
        return reportMessages().playerNotFound();
    }

    private String settingsMessageHelp() {
        return reportMessages().helpReport();
    }

    private ir.naiolix.networkcore.configuration.settings.report.ReportMessages reportMessages() {
        return NetworkCorePlugin.getInstance().configuration().reportSettings().messages();
    }
}
