package ir.naiolix.networkcore.core.cores.travel.menu;

import ir.naiolix.networkcore.util.compat.LegacyText;

import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.configuration.settings.travel.TravelSettings;
import ir.naiolix.networkcore.core.cores.travel.model.HomeRecord;
import ir.naiolix.networkcore.core.cores.travel.model.TravelDestination;
import ir.naiolix.networkcore.core.cores.travel.model.TravelMenuType;
import ir.naiolix.networkcore.core.cores.travel.model.WarpRecord;
import ir.naiolix.networkcore.core.cores.travel.service.TravelService;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class TravelMenuService implements Listener {

    private final NetworkCorePlugin plugin;
    private final Supplier<TravelSettings> settings;
    private final TravelService travel;
    private final TravelMenuItems items;
    private final MiniMessage miniMessage;
    private final Map<UUID, TravelMenuSession> sessions;

    public TravelMenuService(
        NetworkCorePlugin plugin,
        Supplier<TravelSettings> settings,
        TravelService travel
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.travel = travel;
        this.items = new TravelMenuItems(settings);
        this.miniMessage = MiniMessage.miniMessage();
        this.sessions = new ConcurrentHashMap<>();
    }

    public void register() {
        Bukkit.getPluginManager().registerEvents(this, this.plugin);
    }

    public void openHomes(Player player) {
        open(player, TravelMenuType.HOMES);
    }

    public void openWarps(Player player) {
        open(player, TravelMenuType.WARPS);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof TravelMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        TravelMenuSession session = this.sessions.get(player.getUniqueId());

        if (session == null || !holder.viewerId().equals(player.getUniqueId())) {
            return;
        }

        handleClick(player, session, event.getRawSlot());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof TravelMenuHolder holder) {
            this.sessions.remove(holder.viewerId());
        }
    }

    private void open(Player player, TravelMenuType type) {
        TravelMenuSession session = new TravelMenuSession(type);
        TravelMenuHolder holder = new TravelMenuHolder(player.getUniqueId(), type);
        Inventory inventory = Bukkit.createInventory(
            holder,
            TravelMenuLayout.SIZE,
            LegacyText.inventoryTitle(type == TravelMenuType.HOMES
                ? "<dark_gray>Homes</dark_gray>"
                : "<dark_gray>Warps</dark_gray>")
        );
        holder.inventory(inventory);
        this.sessions.put(player.getUniqueId(), session);
        player.openInventory(inventory);
        load(player, session);
    }

    private void handleClick(Player player, TravelMenuSession session, int slot) {
        if (slot == TravelMenuLayout.PREVIOUS_SLOT) {
            session.previousPage();
            load(player, session);
            return;
        }

        if (slot == TravelMenuLayout.NEXT_SLOT) {
            session.nextPage(session.destinations().size(), TravelMenuLayout.PAGE_SIZE);
            load(player, session);
            return;
        }

        int index = Arrays.stream(TravelMenuLayout.CONTENT_SLOTS)
            .boxed()
            .toList()
            .indexOf(slot);

        if (index < 0 || index >= session.destinations().size()) {
            return;
        }

        TravelDestination destination = session.destinations().get(index);
        player.closeInventory();
        this.travel.teleport(player, destination);
    }

    private void load(Player player, TravelMenuSession session) {
        if (session.type() == TravelMenuType.HOMES) {
            this.travel.homes(player).whenComplete((records, throwable) -> runRender(
                player,
                session,
                records == null ? List.of() : records.stream()
                    .map(record -> new TravelDestination(record.name(), record.location()))
                    .toList(),
                throwable
            ));
            return;
        }

        this.travel.warps().whenComplete((records, throwable) -> runRender(
            player,
            session,
            records == null ? List.of() : records.stream()
                .map(record -> new TravelDestination(record.name(), record.location()))
                .toList(),
            throwable
        ));
    }

    private void runRender(
        Player player,
        TravelMenuSession session,
        List<TravelDestination> destinations,
        Throwable throwable
    ) {
        Bukkit.getScheduler().runTask(this.plugin, () -> {
            if (throwable != null || !player.isOnline()) {
                return;
            }

            int from = Math.min(destinations.size(), session.page() * TravelMenuLayout.PAGE_SIZE);
            int to = Math.min(destinations.size(), from + TravelMenuLayout.PAGE_SIZE);
            session.destinations(destinations.subList(from, to));
            render(player, session);
        });
    }

    private void render(Player player, TravelMenuSession session) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        inventory.clear();
        this.items.renderFrame(inventory);
        inventory.setItem(TravelMenuLayout.HEADER_SLOT, this.items.header(
            session.type(),
            session.page()
        ));

        if (session.page() > 0) {
            inventory.setItem(TravelMenuLayout.PREVIOUS_SLOT, this.items.previous(session.page()));
        }

        if (session.destinations().size() >= TravelMenuLayout.PAGE_SIZE) {
            inventory.setItem(TravelMenuLayout.NEXT_SLOT, this.items.next(session.page()));
        }

        if (session.destinations().isEmpty()) {
            inventory.setItem(TravelMenuLayout.EMPTY_SLOT, this.items.empty(session.type()));
            return;
        }

        for (int index = 0; index < session.destinations().size(); index++) {
            inventory.setItem(
                TravelMenuLayout.CONTENT_SLOTS[index],
                this.items.destination(session.destinations().get(index), session.type())
            );
        }
    }
}
