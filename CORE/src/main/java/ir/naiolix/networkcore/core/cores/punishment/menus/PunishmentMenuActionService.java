package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentCreateRequest;
import ir.naiolix.networkcore.api.punishment.PunishmentResult;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.punishment.commands.CommandTarget;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.DurationFormatter;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.function.Supplier;

public final class PunishmentMenuActionService {

    private final NetworkCorePlugin plugin;
    private final Supplier<PunishmentSettings> settings;
    private final PunishmentMessageService messages;
    private final PunishmentServiceImpl punishmentService;
    private final PunishmentReasonRegistry reasonRegistry;

    public PunishmentMenuActionService(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl punishmentService,
        PunishmentReasonRegistry reasonRegistry
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.punishmentService = punishmentService;
        this.reasonRegistry = reasonRegistry;
    }

    public void createFromReason(
        Player player,
        CommandTarget target,
        PunishmentReason reason
    ) {
        PunishmentCreateRequest request = new PunishmentCreateRequest(
            reason.type(),
            target.type(),
            target.uniqueId(),
            target.name(),
            target.key(),
            player.getUniqueId(),
            player.getName(),
            reason.reason(),
            null,
            NetworkCore.getInstance().service().localServer().nodeId(),
            this.reasonRegistry.expiresAt(reason).orElse(null)
        );
        this.punishmentService.create(request).whenComplete((result, throwable) ->
            Bukkit.getScheduler().runTask(this.plugin, () -> finishCreate(
                player,
                target,
                reason.type(),
                request,
                result,
                throwable
            ))
        );
    }

    private void finishCreate(
        Player player,
        CommandTarget target,
        PunishmentType type,
        PunishmentCreateRequest request,
        PunishmentResult result,
        Throwable throwable
    ) {
        player.closeInventory();

        if (throwable != null || result == null || result != PunishmentResult.CREATED) {
            sendCreateFailure(player, type, result);
            return;
        }

        this.messages.send(player, successMessage(type), Map.of(
            "player",
            target.name(),
            "target",
            target.input(),
            "reason",
            request.reason(),
            "duration",
            DurationFormatter.describe(request.expiresAt())
        ));
    }

    private void sendCreateFailure(Player player, PunishmentType type, PunishmentResult result) {
        if (result == PunishmentResult.ALREADY_ACTIVE) {
            this.messages.send(player, settings().messages().alreadyActive(), Map.of(
                "type",
                type.name().toLowerCase()
            ));
            return;
        }

        this.messages.send(player, settings().messages().error());
    }

    private String successMessage(PunishmentType type) {
        return switch (type) {
            case BAN -> settings().messages().banCreated();
            case MUTE -> settings().messages().muteCreated();
            case WARN -> settings().messages().warnCreated();
            case KICK -> settings().messages().kickCreated();
            case BLACKLIST -> settings().messages().blacklistCreated();
        };
    }

    private PunishmentSettings settings() {
        return this.settings.get();
    }
}
