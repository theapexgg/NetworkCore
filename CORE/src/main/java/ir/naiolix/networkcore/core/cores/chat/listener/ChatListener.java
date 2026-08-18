package ir.naiolix.networkcore.core.cores.chat.listener;

import org.bukkit.event.player.AsyncPlayerChatEvent;
import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.function.Supplier;

public final class ChatListener implements Listener {

    private final Supplier<ChatSettings> settings;
    private final ChatService chatService;

    public ChatListener(Supplier<ChatSettings> settings, ChatService chatService) {
        this.settings = settings;
        this.chatService = chatService;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!this.settings.get().policy().enabled()) {
            return;
        }

        event.setCancelled(true);
        String message = event.getMessage();
        this.chatService.chat(event.getPlayer(), message);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.chatService.clearPlayer(event.getPlayer());
    }
}
