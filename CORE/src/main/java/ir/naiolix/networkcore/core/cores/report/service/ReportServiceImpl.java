package ir.naiolix.networkcore.core.cores.report.service;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.api.network.NetworkChannel;
import ir.naiolix.networkcore.api.network.NetworkMessage;
import ir.naiolix.networkcore.api.network.NetworkMessageType;
import ir.naiolix.networkcore.api.network.NetworkService;
import ir.naiolix.networkcore.api.network.NetworkSubscription;
import ir.naiolix.networkcore.api.report.ReportRecord;
import ir.naiolix.networkcore.api.report.ReportService;
import ir.naiolix.networkcore.api.report.ReportStatus;
import ir.naiolix.networkcore.common.payload.PayloadCodec;
import ir.naiolix.networkcore.common.payload.PayloadEnvelope;
import ir.naiolix.networkcore.common.payload.PayloadKind;
import ir.naiolix.networkcore.common.payload.ReportUpdatePayload;
import ir.naiolix.networkcore.core.cores.report.message.ReportMessageService;
import ir.naiolix.networkcore.configuration.settings.report.ReportSettings;
import ir.naiolix.networkcore.core.cores.report.repository.ReportBanRepository;
import ir.naiolix.networkcore.core.cores.report.repository.ReportRepository;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

public final class ReportServiceImpl implements ReportService {

    private final ReportRepository repository;
    private final ReportBanRepository bans;
    private final NetworkService network;
    private final ReportMessageService messages;
    private final Supplier<ReportSettings> settings;
    private NetworkSubscription subscription;

    public ReportServiceImpl(
        ReportRepository repository,
        ReportBanRepository bans,
        NetworkService network,
        ReportMessageService messages,
        Supplier<ReportSettings> settings
    ) {
        this.repository = repository;
        this.bans = bans;
        this.network = network;
        this.messages = messages;
        this.settings = settings;
    }

    public void start() {
        this.subscription = this.network.subscribe(NetworkChannel.REPORT, this::handleReport);
    }

    public void stop() {
        NetworkSubscription current = this.subscription;
        this.subscription = null;

        if (current != null) {
            current.close();
        }
    }

    @Override
    public CompletionStage<ReportRecord> create(
        UUID reporterId,
        String reporterName,
        UUID targetId,
        String targetName,
        String sourceServer,
        String reason
    ) {
        return this.repository.create(
            reporterId,
            reporterName,
            targetId,
            targetName,
            sourceServer,
            normalizeReason(reason)
        ).whenComplete((record, throwable) -> {
            if (throwable == null && record != null) {
                publishReport(record);
            }
        });
    }

    @Override
    public CompletionStage<List<ReportRecord>> openReports(int limit, int skip) {
        return this.repository.openReports(limit, skip);
    }

    public CompletionStage<List<ReportRecord>> reportsByStatus(
        List<ReportStatus> statuses,
        int limit,
        int skip
    ) {
        return this.repository.reportsByStatus(statuses, limit, skip);
    }

    public CompletionStage<Optional<String>> reportBanReason(UUID targetId) {
        return this.bans.activeReason(targetId);
    }

    public CompletionStage<Boolean> reportBan(
        UUID targetId,
        String targetName,
        UUID issuerId,
        String issuerName,
        String reason
    ) {
        return this.bans.ban(targetId, targetName, issuerId, issuerName, normalizeReason(reason));
    }

    public CompletionStage<Boolean> unreportBan(UUID targetId, UUID issuerId, String reason) {
        return this.bans.revoke(targetId, issuerId, normalizeReason(reason));
    }

    @Override
    public CompletionStage<Boolean> updateStatus(
        UUID reportId,
        ReportStatus status,
        UUID handlerId,
        String handlerName
    ) {
        return this.repository.updateStatus(reportId, status, handlerId, handlerName);
    }

    private void publishReport(ReportRecord record) {
        ReportUpdatePayload payload = new ReportUpdatePayload(
            PayloadKind.REPORT_UPDATE,
            record.id().toString(),
            record.reporterId().toString(),
            record.reporterName(),
            record.targetId().toString(),
            record.targetName(),
            record.sourceServer(),
            record.reason(),
            record.status().name(),
            System.currentTimeMillis()
        );
        this.network.publish(
            NetworkChannel.REPORT,
            NetworkMessageType.EVENT,
            "*",
            PayloadCodec.encode(payload)
        );
    }

    private void handleReport(NetworkMessage message) {
        PayloadEnvelope envelope = PayloadCodec.envelope(message.payload()).orElse(null);

        if (envelope == null || envelope.kind() != PayloadKind.REPORT_UPDATE) {
            return;
        }

        PayloadCodec.decode(message.payload(), ReportUpdatePayload.class)
            .ifPresent(this::deliverReport);
    }

    private void deliverReport(ReportUpdatePayload payload) {
        Bukkit.getScheduler().runTask(
            ir.naiolix.networkcore.NetworkCorePlugin.getInstance(),
            () -> sendToStaff(payload)
        );
    }

    private void sendToStaff(ReportUpdatePayload payload) {
        if (!this.settings.get().policy().notifyStaff()) {
            return;
        }

        Component component = this.messages.component(
            "<gray>[</gray><gold><bold>REPORT</bold></gold>"
                + "<gray>]</gray> <gray>[" + this.messages.safe(payload.sourceServer())
                + "]</gray> <white>" + this.messages.safe(payload.reporterName())
                + "</white> <gray>reported</gray> <yellow>"
                + this.messages.safe(payload.targetName()) + "</yellow> <gray>|</gray> "
                + "<white>" + this.messages.safe(payload.reason()) + "</white>"
        );

        LegacyText.send(Bukkit.getConsoleSender(), component);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("networkcore.reports.receive") || player.isOp()) {
                LegacyText.send(player, component);
            }
        }
    }

    private String normalizeReason(String reason) {
        String value = reason == null ? "" : reason.trim();
        return value.isBlank() ? "No Reason" : value;
    }
}
