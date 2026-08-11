package ir.naiolix.networkcore.core.cores.player.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ir.naiolix.networkcore.NetworkCorePlugin;
import ir.naiolix.networkcore.api.player.NetworkAwardedBalance;
import ir.naiolix.networkcore.api.player.NetworkTebexGiftCard;
import ir.naiolix.networkcore.api.player.NetworkPlayerWallet;
import ir.naiolix.networkcore.api.player.PlayerNetworkService;
import ir.naiolix.networkcore.configuration.settings.player.PlayerTebexSettings;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Network-wide Tebex Plugin API gift cards (store credit).
 */
public final class TebexGiftCardService {

    private static final String API_BASE = "https://plugin.tebex.io/gift-cards";

    private final NetworkCorePlugin plugin;
    private final PlayerNetworkService players;
    private final Supplier<PlayerTebexSettings> settings;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public TebexGiftCardService(
        NetworkCorePlugin plugin,
        PlayerNetworkService players,
        Supplier<PlayerTebexSettings> settings
    ) {
        this.plugin = plugin;
        this.players = players;
        this.settings = settings;
    }

    public boolean enabled() {
        return this.settings.get().enabled();
    }

    public boolean configured() {
        return this.settings.get().configured();
    }

    public String storeUrl() {
        return this.settings.get().storeUrl();
    }

    public CompletableFuture<NetworkTebexGiftCard> createAsync(
        UUID targetId,
        String targetName,
        double amount,
        String note,
        String createdBy
    ) {
        CompletableFuture<NetworkTebexGiftCard> future = new CompletableFuture<>();
        if (!enabled()) {
            future.completeExceptionally(new IllegalStateException("Tebex gift cards are disabled."));
            return future;
        }
        if (!configured()) {
            future.completeExceptionally(new IllegalStateException(
                "Tebex secret is not configured (player.yml TEBEX.SECRET)."
            ));
            return future;
        }
        if (amount <= 0D) {
            future.completeExceptionally(new IllegalArgumentException("Amount must be greater than 0."));
            return future;
        }

        String safeNote = note == null || note.isBlank()
            ? ("Apex gift card for " + targetName)
            : note.trim();
        String actor = createdBy == null || createdBy.isBlank() ? "system" : createdBy;

        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("amount", amount);
                body.addProperty("note", safeNote);
                String response = http("POST", API_BASE, body.toString());
                JsonObject root = JsonParser.parseString(response).getAsJsonObject();
                if (!root.has("data")) {
                    throw new IllegalStateException("Unexpected Tebex response.");
                }
                NetworkTebexGiftCard card = parseCard(
                    root.getAsJsonObject("data"),
                    actor,
                    System.currentTimeMillis()
                );
                if (card == null || card.code().isBlank()) {
                    throw new IllegalStateException("Tebex returned no gift card code.");
                }

                this.players.addTebexGiftCard(targetId, targetName, card).toCompletableFuture().join();
                this.players.addAwardedBalance(
                    targetId,
                    targetName,
                    new NetworkAwardedBalance(
                        "Store Credit $" + formatAmount(card.amount()),
                        card.amount(),
                        card.createdAt(),
                        "tebex-giftcard"
                    )
                ).toCompletableFuture().join();

                Bukkit.getScheduler().runTask(this.plugin, () -> {
                    Player online = Bukkit.getPlayer(targetId);
                    if (online != null && online.isOnline()) {
                        online.sendMessage(this.miniMessage.deserialize(
                            "<gold><bold>STORE CREDIT</bold></gold> <dark_gray>»</dark_gray> "
                                + "<gray>You received </gray><green>$"
                                + formatAmount(card.amount())
                                + "</green><gray> store credit!</gray>"
                        ));
                        online.sendMessage(this.miniMessage.deserialize(
                            "<gray>View your code with </gray><white>/giftcard</white>"
                        ));
                        if (this.settings.get().giveItem()) {
                            givePaperItem(online, card);
                        }
                    }
                    future.complete(card);
                });
            } catch (Exception exception) {
                this.plugin.getLogger().warning("[Tebex] Create gift card failed: " + exception.getMessage());
                Bukkit.getScheduler().runTask(this.plugin, () ->
                    future.completeExceptionally(exception)
                );
            }
        });
        return future;
    }

    public CompletableFuture<NetworkTebexGiftCard> voidAsync(UUID targetId, NetworkTebexGiftCard card) {
        CompletableFuture<NetworkTebexGiftCard> future = new CompletableFuture<>();
        if (card == null) {
            future.completeExceptionally(new IllegalArgumentException("Gift card not found."));
            return future;
        }
        if (!configured()) {
            future.completeExceptionally(new IllegalStateException("Tebex secret is not configured."));
            return future;
        }

        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
            try {
                http("DELETE", API_BASE + "/" + card.id(), null);
                this.players.voidTebexGiftCard(targetId, card.id()).toCompletableFuture().join();
                NetworkTebexGiftCard voided = new NetworkTebexGiftCard(
                    card.id(),
                    card.code(),
                    card.amount(),
                    card.remaining(),
                    card.currency(),
                    card.note(),
                    card.createdAt(),
                    card.createdBy(),
                    true
                );
                Bukkit.getScheduler().runTask(this.plugin, () -> future.complete(voided));
            } catch (Exception exception) {
                this.plugin.getLogger().warning("[Tebex] Void gift card failed: " + exception.getMessage());
                Bukkit.getScheduler().runTask(this.plugin, () ->
                    future.completeExceptionally(exception)
                );
            }
        });
        return future;
    }

    public void refreshRemainingAsync(UUID targetId, NetworkTebexGiftCard card, Runnable done) {
        if (card == null || !configured() || card.voided()) {
            if (done != null) {
                done.run();
            }
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
            try {
                String response = http("GET", API_BASE + "/" + card.id(), null);
                JsonObject root = JsonParser.parseString(response).getAsJsonObject();
                if (root.has("data")) {
                    JsonObject data = root.getAsJsonObject("data");
                    if (data.has("balance") && data.getAsJsonObject("balance").has("remaining")) {
                        double rem = data.getAsJsonObject("balance").get("remaining").getAsDouble();
                        boolean voided = data.has("void") && data.get("void").getAsBoolean();
                        this.players.updateTebexGiftCard(targetId, card.id(), rem, voided)
                            .toCompletableFuture()
                            .join();
                    }
                }
            } catch (Exception exception) {
                this.plugin.getLogger().fine(
                    "[Tebex] Refresh failed for card " + card.id() + ": " + exception.getMessage()
                );
            }
            if (done != null) {
                Bukkit.getScheduler().runTask(this.plugin, done);
            }
        });
    }

    public void sendPlayerCards(
        Player viewer,
        List<NetworkTebexGiftCard> cards,
        boolean revealCodes
    ) {
        if (cards == null || cards.isEmpty()) {
            viewer.sendMessage(this.miniMessage.deserialize(
                "<gold><bold>STORE CREDIT</bold></gold> <dark_gray>»</dark_gray> "
                    + "<gray>You have no gift cards.</gray>"
            ));
            return;
        }

        viewer.sendMessage(this.miniMessage.deserialize("<dark_gray><strikethrough>--------------------------------</strikethrough></dark_gray>"));
        viewer.sendMessage(this.miniMessage.deserialize(
            "<gold><bold>STORE CREDIT</bold></gold> <dark_gray>»</dark_gray> <white>"
                + cards.size() + "</white><gray> card(s)</gray>"
        ));
        viewer.sendMessage(this.miniMessage.deserialize(
            "<gray>Redeem at </gray><white>" + storeUrl() + "</white>"
        ));
        int index = 1;
        for (NetworkTebexGiftCard card : cards) {
            String status = card.voided() ? "<red>VOID</red>" : "<green>ACTIVE</green>";
            viewer.sendMessage(this.miniMessage.deserialize(
                "<yellow>#" + index + "</yellow> <dark_gray>»</dark_gray> <white>$"
                    + formatAmount(card.amount())
                    + "</white> <gray>(remaining </gray><green>$"
                    + formatAmount(card.remaining())
                    + "</green><gray>) </gray>" + status
            ));
            if (revealCodes && !card.voided()) {
                viewer.sendMessage(this.miniMessage.deserialize(
                    "   <gray>Code: </gray><white>" + card.code() + "</white>"
                ));
            }
            if (card.note() != null && !card.note().isBlank()) {
                viewer.sendMessage(this.miniMessage.deserialize(
                    "   <dark_gray>" + card.note() + "</dark_gray>"
                ));
            }
            index++;
        }
        viewer.sendMessage(this.miniMessage.deserialize("<dark_gray><strikethrough>--------------------------------</strikethrough></dark_gray>"));
    }

    public NetworkTebexGiftCard findCard(NetworkPlayerWallet wallet, String selector) {
        if (wallet == null || selector == null) {
            return null;
        }
        List<NetworkTebexGiftCard> cards = wallet.tebexGiftCards();
        if (cards.isEmpty()) {
            return null;
        }
        try {
            int index = Integer.parseInt(selector);
            if (index >= 1 && index <= cards.size()) {
                return cards.get(index - 1);
            }
        } catch (NumberFormatException ignored) {
        }
        try {
            int id = Integer.parseInt(selector);
            for (NetworkTebexGiftCard card : cards) {
                if (card.id() == id) {
                    return card;
                }
            }
        } catch (NumberFormatException ignored) {
        }
        for (NetworkTebexGiftCard card : cards) {
            if (card.code().equalsIgnoreCase(selector)) {
                return card;
            }
        }
        return null;
    }

    public void givePaperItem(Player player, NetworkTebexGiftCard card) {
        if (player == null || card == null) {
            return;
        }
        ItemStack item = buildPaperItem(card);
        for (ItemStack drop : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
    }

    public ItemStack buildPaperItem(NetworkTebexGiftCard card) {
        ItemStack token = new ItemStack(Material.PAPER);
        ItemMeta meta = token.getItemMeta();
        meta.setDisplayName("§6§lStore Credit ($" + formatAmount(card.amount()) + ")");
        String date = new SimpleDateFormat("MMM dd, yyyy", Locale.US)
            .format(new Date(card.createdAt()));
        meta.setLore(List.of(
            "",
            "§7Code: §f" + card.code(),
            "§7Value: §a$" + formatAmount(card.amount()),
            "§7Issued: §e" + date,
            "",
            "§eRedeem at " + storeUrl(),
            "§8Also viewable via /giftcard"
        ));
        token.setItemMeta(meta);
        return token;
    }

    public static String formatAmount(double amount) {
        if (Math.abs(amount - Math.rint(amount)) < 0.001D) {
            return String.valueOf((int) Math.rint(amount));
        }
        return String.format(Locale.US, "%.2f", amount);
    }

    private NetworkTebexGiftCard parseCard(JsonObject data, String createdBy, long createdAt) {
        if (data == null) {
            return null;
        }
        int id = data.has("id") ? data.get("id").getAsInt() : 0;
        String code = data.has("code") ? data.get("code").getAsString() : "";
        double starting = 0D;
        double remaining = 0D;
        String currency = "USD";
        if (data.has("balance") && data.get("balance").isJsonObject()) {
            JsonObject balance = data.getAsJsonObject("balance");
            if (balance.has("starting")) {
                starting = balance.get("starting").getAsDouble();
            }
            if (balance.has("remaining")) {
                remaining = balance.get("remaining").getAsDouble();
            }
            if (balance.has("currency")) {
                currency = balance.get("currency").getAsString();
            }
        }
        String note = data.has("note") ? data.get("note").getAsString() : "";
        boolean voided = data.has("void") && data.get("void").getAsBoolean();
        return new NetworkTebexGiftCard(
            id,
            code,
            starting,
            remaining,
            currency,
            note,
            createdAt,
            createdBy,
            voided
        );
    }

    private String http(String method, String urlStr, String jsonBody) throws Exception {
        URL url = URI.create(urlStr).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod(method);
        connection.setRequestProperty("X-Tebex-Secret", this.settings.get().secret().trim());
        connection.setRequestProperty("User-Agent", "NetworkCore/1.0");
        connection.setRequestProperty("Accept", "application/json");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        if (jsonBody != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream stream = connection.getOutputStream()) {
                stream.write(bytes);
            }
        }

        int code = connection.getResponseCode();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream(),
            StandardCharsets.UTF_8
        ))) {
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("HTTP " + code + ": " + body);
            }
            return body.toString();
        } finally {
            connection.disconnect();
        }
    }
}
