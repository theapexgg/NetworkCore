package ir.naiolix.networkcore.core.cores.travel.service;

import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.travel.message.TravelMessageService;
import ir.naiolix.networkcore.core.cores.travel.model.HomeRecord;
import ir.naiolix.networkcore.core.cores.travel.model.StoredLocation;
import ir.naiolix.networkcore.core.cores.travel.model.TravelDestination;
import ir.naiolix.networkcore.core.cores.travel.model.WarpRecord;
import ir.naiolix.networkcore.core.cores.travel.repository.HomeRepository;
import ir.naiolix.networkcore.core.cores.travel.repository.SpawnRepository;
import ir.naiolix.networkcore.core.cores.travel.repository.WarpRepository;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class TravelService {

    private final Supplier<TravelSettings> settings;
    private final HomeRepository homes;
    private final WarpRepository warps;
    private final SpawnRepository spawn;
    private final TeleportService teleports;
    private final TravelMessageService messages;

    public TravelService(
        Supplier<TravelSettings> settings,
        HomeRepository homes,
        WarpRepository warps,
        SpawnRepository spawn,
        TeleportService teleports,
        TravelMessageService messages
    ) {
        this.settings = settings;
        this.homes = homes;
        this.warps = warps;
        this.spawn = spawn;
        this.teleports = teleports;
        this.messages = messages;
    }

    public CompletableFuture<List<HomeRecord>> homes(Player player) {
        return this.homes.list(player.getUniqueId());
    }

    public CompletableFuture<List<WarpRecord>> warps() {
        return this.warps.list();
    }

    public void setHome(Player player, String name) {
        this.homes.count(player.getUniqueId()).thenCompose(count -> {
            if (!canBypassLimit(player) && count >= settings().policy().defaultHomeLimit()) {
                return CompletableFuture.<HomeRecord>completedFuture(null);
            }

            return this.homes.save(
                player.getUniqueId(),
                player.getName(),
                cleanName(name, "home"),
                StoredLocation.from(localServer(), player.getLocation())
            );
        }).whenComplete((record, throwable) -> runSync(player, () -> {
            if (throwable != null) {
                this.messages.send(player, settings().messages().error());
                return;
            }

            if (record == null) {
                this.messages.send(player, settings().messages().homeLimit());
                return;
            }

            this.messages.send(player, settings().messages().homeSet(), Map.of(
                "name", record.name()
            ));
        }));
    }

    public void deleteHome(Player player, String name) {
        String cleaned = cleanName(name, "home");
        this.homes.delete(player.getUniqueId(), cleaned).whenComplete((deleted, throwable) -> {
            runSync(player, () -> {
                if (throwable != null) {
                    this.messages.send(player, settings().messages().error());
                    return;
                }

                this.messages.send(player, deleted
                    ? settings().messages().homeDeleted()
                    : settings().messages().homeNotFound(), Map.of("name", cleaned));
            });
        });
    }

    public void home(Player player, String name) {
        String cleaned = cleanName(name, "home");
        this.homes.find(player.getUniqueId(), cleaned).whenComplete((record, throwable) -> {
            runSync(player, () -> {
                if (throwable != null) {
                    this.messages.send(player, settings().messages().error());
                    return;
                }

                if (record.isEmpty()) {
                    this.messages.send(player, settings().messages().homeNotFound());
                    return;
                }

                HomeRecord home = record.get();
                teleport(player, new TravelDestination(home.name(), home.location()));
            });
        });
    }

    public void setWarp(Player player, String name) {
        String cleaned = cleanName(name, "warp");
        this.warps.save(
            cleaned,
            player.getUniqueId(),
            player.getName(),
            StoredLocation.from(localServer(), player.getLocation())
        ).whenComplete((record, throwable) -> runSync(player, () -> {
            if (throwable != null) {
                this.messages.send(player, settings().messages().error());
                return;
            }

            this.messages.send(player, settings().messages().warpSet(), Map.of(
                "name", record.name()
            ));
        }));
    }

    public void deleteWarp(Player player, String name) {
        String cleaned = cleanName(name, "warp");
        this.warps.delete(cleaned).whenComplete((deleted, throwable) -> runSync(player, () -> {
            if (throwable != null) {
                this.messages.send(player, settings().messages().error());
                return;
            }

            this.messages.send(player, deleted
                ? settings().messages().warpDeleted()
                : settings().messages().warpNotFound(), Map.of("name", cleaned));
        }));
    }

    public void warp(Player player, String name) {
        String cleaned = cleanName(name, "warp");
        this.warps.find(cleaned).whenComplete((record, throwable) -> runSync(player, () -> {
            if (throwable != null) {
                this.messages.send(player, settings().messages().error());
                return;
            }

            if (record.isEmpty()) {
                this.messages.send(player, settings().messages().warpNotFound());
                return;
            }

            WarpRecord warp = record.get();
            teleport(player, new TravelDestination(warp.name(), warp.location()));
        }));
    }

    public void setSpawn(Player player) {
        this.spawn.save(StoredLocation.from(localServer(), player.getLocation()))
            .whenComplete((ignored, throwable) -> runSync(player, () -> {
                if (throwable != null) {
                    this.messages.send(player, settings().messages().error());
                    return;
                }

                this.messages.send(player, settings().messages().spawnSet());
            }));
    }

    public void spawn(Player player) {
        this.spawn.find().whenComplete((location, throwable) -> runSync(player, () -> {
            if (throwable != null) {
                this.messages.send(player, settings().messages().error());
                return;
            }

            if (location.isEmpty()) {
                // Hub is often 1.8.8 (apexHub) where Travel /setspawn cannot run.
                // Fall back to configured hub server; apexHub places them on its pad on join.
                String hubServer = PlayerCore.getInstance().hubServer();
                if (sameServer(hubServer)) {
                    this.messages.send(player, settings().messages().spawnNotSet());
                    return;
                }

                transferToServer(player, hubServer);
                return;
            }

            StoredLocation stored = location.get();
            if (!sameServer(stored.server())) {
                transferToServer(player, stored.server());
                return;
            }

            teleport(player, new TravelDestination("Spawn", stored));
        }));
    }

    public void teleport(Player player, TravelDestination destination) {
        StoredLocation location = destination.location();

        if (!sameServer(location.server())) {
            this.messages.send(player, settings().messages().differentServer(), Map.of(
                "server", location.server()
            ));
            return;
        }

        this.teleports.teleport(player, destination);
    }

    /**
     * Network spawn often lives on hub. Game-server {@code /spawn} must transfer there
     * (hub join then lands on apexHub's configured spawn) instead of only printing the server name.
     */
    private void transferToServer(Player player, String storedServer) {
        Optional<String> resolved = PlayerCore.getInstance().servers().resolveInput(storedServer);

        if (resolved.isEmpty()) {
            this.messages.send(player, settings().messages().differentServer(), Map.of(
                "server", storedServer
            ));
            return;
        }

        String serverId = resolved.get();
        if (PlayerCore.getInstance().transfers().isCurrentServer(serverId)) {
            this.messages.send(player, settings().messages().error());
            return;
        }

        PlayerCore.getInstance().transfers().request(player, serverId, false);
        this.messages.send(player, "<gray>Sending you to spawn on <yellow>{server}</yellow><gray>...", Map.of(
            "server", PlayerCore.getInstance().servers().displayName(serverId)
        ));
    }

    private boolean sameServer(String storedServer) {
        if (storedServer == null || storedServer.isBlank()) {
            return true;
        }

        if (storedServer.equalsIgnoreCase(localServer())) {
            return true;
        }

        Optional<String> resolvedStored = PlayerCore.getInstance().servers().resolveInput(storedServer);
        Optional<String> resolvedLocal = PlayerCore.getInstance().servers().resolveInput(localServer());

        return resolvedStored.isPresent()
            && resolvedLocal.isPresent()
            && resolvedStored.get().equalsIgnoreCase(resolvedLocal.get());
    }

    private String cleanName(String value, String fallback) {
        String clean = value == null ? "" : value.trim();
        return clean.isBlank() ? fallback : clean;
    }

    private boolean canBypassLimit(Player player) {
        String permission = settings().policy().homeLimitBypassPermission();
        return permission.isBlank() || player.hasPermission(permission) || player.isOp();
    }

    private void runSync(Player player, Runnable runnable) {
        org.bukkit.Bukkit.getScheduler().runTask(
            ir.naiolix.networkcore.NetworkCorePlugin.getInstance(),
            () -> {
                if (player.isOnline()) {
                    runnable.run();
                }
            }
        );
    }

    private String localServer() {
        return Optional.ofNullable(NetworkCore.getInstance().service().localServer().displayName())
            .filter(value -> !value.isBlank())
            .orElse(NetworkCore.getInstance().service().localServer().nodeId());
    }

    private TravelSettings settings() {
        return this.settings.get();
    }
}
