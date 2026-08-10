package ir.naiolix.networkcore.core.cores.punishment.commands;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.punishment.PunishmentCreateRequest;
import ir.naiolix.networkcore.api.punishment.PunishmentResult;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.utility.visibility.VisibilityNames;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.punishment.message.PunishmentMessageService;
import ir.naiolix.networkcore.core.cores.punishment.service.DurationFormatter;
import ir.naiolix.networkcore.core.cores.punishment.service.PunishmentServiceImpl;
import ir.naiolix.networkcore.core.cores.punishment.utils.DurationParser;
import ir.naiolix.networkcore.libraries.command.Failed;
import ir.naiolix.networkcore.libraries.command.suggestion.Suggests;
import ir.naiolix.networkcore.libraries.command.suggestion.SuggestsBuilder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public abstract class AbstractCreatePunishmentCommand extends BasePunishmentCommand {

    private static final String DEFAULT_REASON = "No Reason";

    private final NetworkCorePlugin plugin;
    private final PunishmentServiceImpl service;
    private final CommandTargetResolver targetResolver;
    private final PunishmentType type;
    private final boolean durationRequired;
    private final boolean durationAllowed;
    private final boolean allowIpTarget;

    protected AbstractCreatePunishmentCommand(
        NetworkCorePlugin plugin,
        Supplier<PunishmentSettings> settings,
        PunishmentMessageService messages,
        PunishmentServiceImpl service,
        CommandTargetResolver targetResolver,
        PunishmentType type,
        boolean durationRequired,
        boolean durationAllowed,
        boolean allowIpTarget
    ) {
        super(settings, messages);
        this.plugin = plugin;
        this.service = service;
        this.targetResolver = targetResolver;
        this.type = type;
        this.durationRequired = durationRequired;
        this.durationAllowed = durationAllowed;
        this.allowIpTarget = allowIpTarget;
    }

    @Override
    public Suggests getSuggests(CommandSender sender, List<String> arguments) {
        SuggestsBuilder builder = SuggestsBuilder.builder();

        Set<String> names = new LinkedHashSet<>();
        names.addAll(VisibilityNames.suggestNetwork(
            sender,
            PlayerCore.getInstance().players().onlinePlayers(),
            false
        ));
        names.addAll(VisibilityNames.suggestLocal(sender, false));
        names.forEach(name -> builder.addSuggest(1, name));

        if (this.durationAllowed) {
            builder.addSuggest(2, "30m");
            builder.addSuggest(2, "1h");
            builder.addSuggest(2, "1d");
            builder.addSuggest(2, "7d");
            builder.addSuggest(2, "permanent");
        }

        return builder.build();
    }

    @Override
    public void execute(CommandSender sender, List<String> arguments) {
        if (!validArguments(arguments)) {
            failed(sender, arguments, Failed.INVALID_ARGUMENT);
            return;
        }

        CreateInput input = parseInput(arguments);

        if (input == null) {
            messageService().send(sender, settings().messages().invalidDuration());
            return;
        }

        if (!validReason(input.reason())) {
            messageService().send(sender, settings().messages().invalidReason());
            return;
        }

        this.targetResolver.resolve(input.target(), this.allowIpTarget)
            .whenComplete((target, throwable) -> {
                if (throwable != null || target.isEmpty()) {
                    sendSync(sender, settings().messages().playerNotFound());
                    return;
                }

                create(sender, input, target.get());
            });
    }

    protected abstract String helpMessage();

    private void create(CommandSender sender, CreateInput input, CommandTarget target) {
        PunishmentCreateRequest request = new PunishmentCreateRequest(
            this.type,
            target.type(),
            target.uniqueId(),
            target.name(),
            target.key(),
            issuerId(sender),
            issuerName(sender),
            input.reason(),
            null,
            NetworkCore.getInstance().service().localServer().nodeId(),
            input.expiresAt()
        );
        this.service.create(request).whenComplete((result, throwable) -> this.plugin
            .getServer()
            .getScheduler()
            .runTask(this.plugin, () -> sendResult(sender, target, request, result, throwable)));
    }

    private void sendResult(
        CommandSender sender,
        CommandTarget target,
        PunishmentCreateRequest request,
        PunishmentResult result,
        Throwable throwable
    ) {
        if (throwable != null || result == null) {
            messageService().send(sender, settings().messages().error());
            return;
        }

        if (result == PunishmentResult.CREATED) {
            messageService().send(sender, successMessage(), Map.of(
                "player", target.name(),
                "target", target.input(),
                "reason", request.reason(),
                "duration", DurationFormatter.describe(request.expiresAt())
            ));
            return;
        }

        if (result == PunishmentResult.ALREADY_ACTIVE) {
            messageService().send(sender, settings().messages().alreadyActive(), Map.of(
                "type", this.type.name().toLowerCase(Locale.ROOT)
            ));
            return;
        }

        messageService().send(sender, settings().messages().error());
    }

    private String successMessage() {
        return switch (this.type) {
            case BAN -> settings().messages().banCreated();
            case MUTE -> settings().messages().muteCreated();
            case WARN -> settings().messages().warnCreated();
            case KICK -> settings().messages().kickCreated();
            case BLACKLIST -> settings().messages().blacklistCreated();
        };
    }

    private boolean validArguments(List<String> arguments) {
        if (arguments.isEmpty()) {
            return false;
        }

        if (this.durationRequired) {
            return arguments.size() >= 2;
        }

        return true;
    }

    private CreateInput parseInput(List<String> arguments) {
        String target = arguments.getFirst();

        if (!this.durationAllowed) {
            String reason = reasonFrom(arguments, 1);
            return new CreateInput(target, reason, null);
        }

        if (arguments.size() == 1) {
            return new CreateInput(target, DEFAULT_REASON, defaultExpiry());
        }

        String durationInput = arguments.get(1);
        DurationParseResult duration = parseDuration(durationInput);

        if (duration.invalidRequired()) {
            return java.util.Optional.<CreateInput>empty().orElse(null);
        }

        if (duration.valid()) {
            String reason = reasonFrom(arguments, 2);
            return new CreateInput(target, reason, duration.expiresAt());
        }

        if (this.durationRequired) {
            return java.util.Optional.<CreateInput>empty().orElse(null);
        }

        String reason = reasonFrom(arguments, 1);
        return new CreateInput(target, reason, defaultExpiry());
    }

    private DurationParseResult parseDuration(String input) {
        if (DurationParser.permanent(input)) {
            return this.durationRequired
                ? DurationParseResult.requiredInvalid()
                : DurationParseResult.valid(null);
        }

        Duration duration = DurationParser.parse(input).orElse(null);

        if (duration == null || duration.isZero()) {
            return DurationParseResult.notDuration();
        }

        return DurationParseResult.valid(Instant.now().plus(duration));
    }

    private Instant defaultExpiry() {
        Duration duration = this.type == PunishmentType.MUTE
            ? settings().policy().defaultMuteDuration()
            : settings().policy().defaultBanDuration();

        if (duration == null || duration.isZero() || duration.isNegative()) {
            return java.util.Optional.<Instant>empty().orElse(null);
        }

        return Instant.now().plus(duration);
    }

    private String reasonFrom(List<String> arguments, int startIndex) {
        if (arguments.size() <= startIndex) {
            return DEFAULT_REASON;
        }

        String reason = String.join(" ", arguments.subList(startIndex, arguments.size()))
            .trim();

        if (reason.isBlank()) {
            return DEFAULT_REASON;
        }

        return reason;
    }

    private boolean validReason(String reason) {
        int length = reason == null ? 0 : reason.trim().length();
        return length >= settings().policy().reasonMinLength()
            && length <= settings().policy().reasonMaxLength();
    }

    private String issuerName(CommandSender sender) {
        if (sender instanceof Player player) {
            return VisibilityNames.visibleName(player.getUniqueId(), player.getName());
        }

        return sender.getName();
    }

    private UUID issuerId(CommandSender sender) {
        if (sender instanceof Player player) {
            return player.getUniqueId();
        }

        return java.util.Optional.<UUID>empty().orElse(null);
    }

    private void sendSync(CommandSender sender, String message) {
        this.plugin.getServer().getScheduler().runTask(
            this.plugin,
            () -> messageService().send(sender, message)
        );
    }

    @Override
    public void help(CommandSender sender) {
        messageService().send(sender, helpMessage());
    }

    private record CreateInput(String target, String reason, Instant expiresAt) {
    }

    private record DurationParseResult(boolean valid, boolean invalidRequired, Instant expiresAt) {

        private static DurationParseResult valid(Instant expiresAt) {
            return new DurationParseResult(true, false, expiresAt);
        }

        private static DurationParseResult notDuration() {
            return new DurationParseResult(false, false, null);
        }

        private static DurationParseResult requiredInvalid() {
            return new DurationParseResult(false, true, null);
        }
    }
}
