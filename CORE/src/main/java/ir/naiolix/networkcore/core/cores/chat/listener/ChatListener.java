package ir.naiolix.networkcore.core.cores.chat.listener;

import ir.naiolix.networkcore.core.cores.chat.model.ChatGateResult;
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!this.chatService.moderationEnabled()) {
            return;
        }

        // ApexCore-Teams formats public chat (clan tags, [item] / [inv]). Only gate here.
        if (this.chatService.ownsPublicChat()) {
            event.setCancelled(true);
            this.chatService.chat(event.getPlayer(), event.getMessage());
            return;
        }

        ChatGateResult gate = this.chatService.gatePublicChat(event.getPlayer(), event.getMessage());
        if (!gate.allowed()) {
            event.setCancelled(true);
            return;
        }

        event.setMessage(gate.message());
        this.chatService.rememberChat(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.chatService.clearPlayer(event.getPlayer());
    }
}
