package ir.naiolix.networkcore.core.cores.chat.listener;

import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class ChatListener implements Listener {

    private final ChatService chatService;

    public ChatListener(ChatService chatService) {
        this.chatService = chatService;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!this.chatService.ownsPublicChat()) {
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
