package ir.naiolix.networkcore.core.cores.grant.menus;

import ir.naiolix.networkcore.configuration.settings.grant.GrantSettings;
import ir.naiolix.networkcore.core.cores.punishment.utils.DurationParser;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import net.luckperms.api.model.group.Group;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class GrantRankRegistry {

    private final Supplier<GrantSettings> settings;
    private final LuckPermsHook luckPerms;

    public GrantRankRegistry(Supplier<GrantSettings> settings, LuckPermsHook luckPerms) {
        this.settings = settings;
        this.luckPerms = luckPerms;
    }

    public List<GrantRankOption> ranks() {
        Map<String, ConfigRank> configured = configuredRanks();
        Collection<Group> loadedGroups = this.luckPerms.api().getGroupManager().getLoadedGroups();

        return loadedGroups.stream()
            .map(group -> option(group, configured))
            .sorted(Comparator.comparing(rank -> rank.displayName().toLowerCase(Locale.ROOT)))
            .toList();
    }

    public Optional<GrantRankOption> find(String input) {
        String normalized = input.toLowerCase(Locale.ROOT);
        return ranks()
            .stream()
            .filter(rank -> matches(rank, normalized))
            .findFirst();
    }

    private GrantRankOption option(Group group, Map<String, ConfigRank> configured) {
        String groupName = group.getName();
        ConfigRank rank = configured.get(groupName.toLowerCase(Locale.ROOT));
        String display = rank == null ? prettify(groupName) : rank.displayName();
        List<Duration> durations = rank == null ? defaultDurations() : rank.durations();
        String reason = rank == null ? settings().policy().defaultReason() : rank.defaultReason();
        String permission = rank == null ? permission(groupName) : rank.permission();

        return new GrantRankOption(groupName, display, durations, reason, permission);
    }

    private Map<String, ConfigRank> configuredRanks() {
        Map<String, ConfigRank> ranks = new LinkedHashMap<>();

        for (String entry : settings().policy().rankEntries()) {
            parse(entry).ifPresent(rank -> {
                String key = rank.groupName().toLowerCase(Locale.ROOT);
                ranks.put(key, rank);
            });
        }

        return ranks;
    }

    private Optional<ConfigRank> parse(String entry) {
        String[] parts = entry.split("\\|", 5);

        if (parts.length < 2) {
            return Optional.empty();
        }

        String group = parts[0].trim();
        String display = parts[1].trim();
        String durationPart = parts.length >= 3 ? parts[2].trim() : "permanent";
        String reason = parts.length >= 4 ? parts[3].trim() : settings().policy().defaultReason();
        String permission = parts.length >= 5 ? parts[4].trim() : permission(group);
        List<Duration> durations = parseDurations(durationPart);

        if (group.isBlank() || durations.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new ConfigRank(group, display, durations, reason, permission));
    }

    private List<Duration> parseDurations(String input) {
        List<Duration> durations = new ArrayList<>();

        for (String part : input.split(",")) {
            String cleaned = part.trim();

            if (cleaned.isBlank()) {
                continue;
            }

            DurationParser.parse(cleaned).ifPresent(durations::add);
        }

        if (durations.isEmpty()) {
            for (String template : settings().policy().durationTemplates()) {
                DurationParser.parse(template).ifPresent(durations::add);
            }
        }

        if (durations.isEmpty()) {
            durations.add(settings().policy().defaultDuration());
        }

        return durations;
    }

    private List<Duration> defaultDurations() {
        List<Duration> durations = new ArrayList<>();

        for (String template : settings().policy().durationTemplates()) {
            DurationParser.parse(template).ifPresent(durations::add);
        }

        if (durations.isEmpty()) {
            durations.add(settings().policy().defaultDuration());
        }

        return durations;
    }

    private String permission(String groupName) {
        String format = settings().policy().rankPermissionFormat();

        if (format == null || format.isBlank()) {
            return "";
        }

        return format.replace("{rank}", groupName.toLowerCase(Locale.ROOT));
    }

    private String prettify(String groupName) {
        if (groupName.isBlank()) {
            return groupName;
        }

        String[] parts = groupName.replace('_', '-').split("-");
        List<String> formatted = new ArrayList<>();

        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }

            String first = part.substring(0, 1).toUpperCase(Locale.ROOT);
            String rest = part.length() == 1 ? "" : part.substring(1).toLowerCase(Locale.ROOT);
            formatted.add(first + rest);
        }

        return formatted.isEmpty() ? groupName : String.join(" ", formatted);
    }

    private boolean matches(GrantRankOption option, String input) {
        return option.groupName().equalsIgnoreCase(input)
            || option.displayName().toLowerCase(Locale.ROOT).equals(input);
    }

    private GrantSettings settings() {
        return this.settings.get();
    }

    private record ConfigRank(
        String groupName,
        String displayName,
        List<Duration> durations,
        String defaultReason,
        String permission
    ) {
    }
}
