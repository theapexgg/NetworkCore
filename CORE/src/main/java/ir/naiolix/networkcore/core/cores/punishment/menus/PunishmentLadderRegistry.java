package ir.naiolix.networkcore.core.cores.punishment.menus;

import ir.naiolix.networkcore.api.punishment.PunishmentRecord;
import ir.naiolix.networkcore.api.punishment.PunishmentType;
import ir.naiolix.networkcore.configuration.settings.punishment.PunishmentSettings;
import ir.naiolix.networkcore.core.cores.punishment.utils.DurationParser;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

public final class PunishmentLadderRegistry {

    private final Supplier<PunishmentSettings> settings;

    public PunishmentLadderRegistry(Supplier<PunishmentSettings> settings) {
        this.settings = settings;
    }

    public List<PunishmentLadder> ladders(PunishmentType type) {
        List<PunishmentLadder> result = new ArrayList<>();
        result.addAll(parse(type, type == PunishmentType.MUTE
            ? this.settings.get().ladders().muteLadders()
            : this.settings.get().ladders().banLadders(), false));
        result.addAll(parse(type, type == PunishmentType.MUTE
            ? this.settings.get().ladders().muteTemplates()
            : this.settings.get().ladders().banTemplates(), true));
        return result;
    }

    public Optional<PunishmentLadder> ladder(PunishmentType type, String category) {
        return ladders(type).stream()
            .filter(ladder -> ladder.category().equalsIgnoreCase(category))
            .findFirst();
    }

    public PunishmentLadderChoice next(
        PunishmentType type,
        String category,
        List<PunishmentRecord> history
    ) {
        PunishmentLadder ladder = ladder(type, category).orElse(null);

        if (ladder == null || ladder.steps().isEmpty()) {
            return new PunishmentLadderChoice(category, 1, 1, "perm", Optional.empty(), true);
        }

        int offenses = offenses(category, history);
        int index = Math.min(offenses, ladder.size() - 1);
        String duration = ladder.steps().get(index);
        return new PunishmentLadderChoice(
            ladder.category(),
            index + 1,
            ladder.size(),
            duration,
            expiresAt(duration),
            ladder.template()
        );
    }

    public Optional<Instant> expiresAt(String duration) {
        if (DurationParser.permanent(duration)) {
            return Optional.empty();
        }

        Duration parsed = DurationParser.parse(duration).orElse(Duration.ZERO);

        if (parsed.isZero()) {
            return Optional.empty();
        }

        return Optional.of(Instant.now().plus(parsed));
    }

    private int offenses(String category, List<PunishmentRecord> history) {
        if (history == null || history.isEmpty()) {
            return 0;
        }

        String prefix = category.trim().toLowerCase(Locale.ROOT);
        int count = 0;

        for (PunishmentRecord record : history) {
            if (!countsTowardLadder(record, prefix)) {
                continue;
            }

            count++;
        }

        return count;
    }

    private boolean countsTowardLadder(PunishmentRecord record, String categoryPrefix) {
        if (record == null || record.reason() == null) {
            return false;
        }

        if (falseRevoke(record)) {
            return false;
        }

        String reason = record.reason().trim().toLowerCase(Locale.ROOT);
        return reason.equals(categoryPrefix) || reason.startsWith(categoryPrefix + " ");
    }

    private boolean falseRevoke(PunishmentRecord record) {
        String revoke = record.revokeReason();
        return revoke != null && revoke.toLowerCase(Locale.ROOT).contains("false");
    }

    private List<PunishmentLadder> parse(
        PunishmentType type,
        List<String> entries,
        boolean template
    ) {
        List<PunishmentLadder> result = new ArrayList<>();

        for (String entry : entries) {
            parseEntry(type, entry, template).ifPresent(result::add);
        }

        return result;
    }

    private Optional<PunishmentLadder> parseEntry(
        PunishmentType type,
        String entry,
        boolean template
    ) {
        if (entry == null || entry.isBlank()) {
            return Optional.empty();
        }

        String[] parts = entry.split("\\|", 2);

        if (parts.length < 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return Optional.empty();
        }

        List<String> steps = new ArrayList<>();

        for (String step : parts[1].split(",")) {
            String trimmed = step.trim();

            if (!trimmed.isEmpty()) {
                steps.add(trimmed);
            }
        }

        if (steps.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new PunishmentLadder(type, parts[0].trim(), List.copyOf(steps), template));
    }
}
