package ir.naiolix.networkcore.core.cores.utility.visibility.disguise;

import ir.naiolix.networkcore.common.concurrent.TaskExecutor;
import ir.naiolix.networkcore.hook.hooks.LuckPermsHook;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DisguiseRankProvider {

    private final LuckPermsHook luckPerms;
    private final TaskExecutor executor;
    private final Map<String, DisguiseRankMeta> ranks;

    public DisguiseRankProvider(LuckPermsHook luckPerms, TaskExecutor executor) {
        this.luckPerms = luckPerms;
        this.executor = executor;
        this.ranks = new ConcurrentHashMap<>();
        this.ranks.put("default", DisguiseRankMeta.fallback("default"));
    }

    public void warmUp() {
        this.executor.run(this::refresh);
    }

    public void refresh() {
        try {
            this.luckPerms.api().getGroupManager().loadAllGroups().join();
            Map<String, DisguiseRankMeta> loaded = new LinkedHashMap<>();
            QueryOptions options = queryOptions();

            for (Group group : this.luckPerms.api().getGroupManager().getLoadedGroups()) {
                meta(group, options).ifPresent(meta -> {
                    loaded.put(meta.name().toLowerCase(Locale.ROOT), meta);
                });
            }

            loaded.putIfAbsent("default", DisguiseRankMeta.fallback("default"));
            this.ranks.clear();
            this.ranks.putAll(loaded);
        } catch (RuntimeException exception) {
            this.ranks.putIfAbsent("default", DisguiseRankMeta.fallback("default"));
        }
    }

    public List<DisguiseRankMeta> ranks(UUID targetId) {
        Set<String> names = new LinkedHashSet<>(this.ranks.keySet());

        if (targetId != null) {
            loadUserGroups(targetId).forEach(name -> names.add(name.toLowerCase(Locale.ROOT)));
        }

        return names.stream()
            .map(this::rank)
            .sorted(Comparator.comparingInt(DisguiseRankMeta::weight).reversed()
                .thenComparing(DisguiseRankMeta::name, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public DisguiseRankMeta rank(String rankName) {
        String key = normalize(rankName);
        return this.ranks.getOrDefault(key, DisguiseRankMeta.fallback(key));
    }

    public String bestGroup(UUID playerId) {
        if (playerId == null) {
            return "default";
        }

        try {
            User user = this.luckPerms.api().getUserManager().getUser(playerId);

            if (user == null) {
                return "default";
            }

            String best = user.getPrimaryGroup() == null || user.getPrimaryGroup().isBlank()
                ? "default"
                : user.getPrimaryGroup();
            int bestWeight = rank(best).weight();
            QueryOptions options = queryOptions();

            for (Group group : user.getInheritedGroups(options)) {
                if (group == null || group.getName() == null || group.getName().isBlank()) {
                    continue;
                }

                int weight = rank(group.getName()).weight();

                if (weight > bestWeight) {
                    best = group.getName();
                    bestWeight = weight;
                }
            }

            return best == null || best.isBlank() ? "default" : best;
        } catch (RuntimeException exception) {
            return "default";
        }
    }

    private List<String> loadUserGroups(UUID playerId) {
        List<String> groups = new ArrayList<>();

        try {
            User user = this.luckPerms.api().getUserManager().getUser(playerId);

            if (user == null) {
                return groups;
            }

            if (user.getPrimaryGroup() != null && !user.getPrimaryGroup().isBlank()) {
                groups.add(user.getPrimaryGroup());
            }

            QueryOptions options = queryOptions();

            for (Group group : user.getInheritedGroups(options)) {
                if (group != null && group.getName() != null && !group.getName().isBlank()) {
                    groups.add(group.getName());
                }
            }
        } catch (RuntimeException ignored) {
        }

        return groups;
    }

    private Optional<DisguiseRankMeta> meta(Group group, QueryOptions options) {
        if (group == null || group.getName() == null || group.getName().isBlank()) {
            return Optional.empty();
        }

        String prefix = "";
        String suffix = "";

        try {
            var data = group.getCachedData().getMetaData(options);
            prefix = data.getPrefix() == null ? "" : data.getPrefix();
            suffix = data.getSuffix() == null ? "" : data.getSuffix();
        } catch (RuntimeException ignored) {
        }

        return Optional.of(new DisguiseRankMeta(
            group.getName(),
            group.getWeight().orElse(0),
            prefix,
            suffix
        ));
    }

    private QueryOptions queryOptions() {
        try {
            return this.luckPerms.api().getContextManager().getStaticQueryOptions();
        } catch (RuntimeException exception) {
            return QueryOptions.nonContextual();
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "default" : value.toLowerCase(Locale.ROOT);
    }
}
