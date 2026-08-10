package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.utils.DurationParser;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class PunishmentReasonRegistry {

    private final Supplier<PunishmentSettings> settings;

    public PunishmentReasonRegistry(Supplier<PunishmentSettings> settings) {
        this.settings = settings;
    }

    public List<PunishmentReason> reasons() {
        List<PunishmentReason> result = new ArrayList<>();

        for (String entry : this.settings.get().reasons().entries()) {
            parse(entry).ifPresent(result::add);
        }

        return result;
    }

    public Optional<Instant> expiresAt(PunishmentReason reason) {
        if (reason.type() == PunishmentType.WARN || reason.type() == PunishmentType.KICK) {
            return Optional.empty();
        }

        if (DurationParser.permanent(reason.duration())) {
            return Optional.empty();
        }

        Duration duration = DurationParser.parse(reason.duration()).orElse(Duration.ZERO);

        if (duration.isZero()) {
            return Optional.empty();
        }

        return Optional.of(Instant.now().plus(duration));
    }

    private Optional<PunishmentReason> parse(String entry) {
        String[] parts = entry.split("\\|", 4);

        if (parts.length < 4) {
            return Optional.empty();
        }

        try {
            return Optional.of(new PunishmentReason(
                PunishmentType.valueOf(parts[0].trim().toUpperCase()),
                parts[1].trim(),
                parts[2].trim(),
                parts[3].trim()
            ));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }
}
