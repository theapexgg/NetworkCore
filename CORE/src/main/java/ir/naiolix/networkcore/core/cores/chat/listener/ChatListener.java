package ir.naiolix.networkcore.core.cores.chat.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.function.Supplier;

public final class ChatListener implements Listener {

    private final Supplier<ChatSettings> settings;
    private final ChatService chatService;
    private final PlainTextComponentSerializer plainText;

    public ChatListener(Supplier<ChatSettings> settings, ChatService chatService) {
        this.settings = settings;
        this.chatService = chatService;
        this.plainText = PlainTextComponentSerializer.plainText();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!this.settings.get().policy().enabled()) {
            return;
        }

        event.setCancelled(true);
        String message = this.plainText.serialize(event.message());
        this.chatService.chat(event.getPlayer(), message);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.chatService.clearPlayer(event.getPlayer());
    }
}
