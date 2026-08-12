package ir.naiolix.networkcore.core.cores.chat;

import ir.naiolix.networkcore.configuration.settings.chat.ChatSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.chat.commands.ChatLockCommand;
import ir.naiolix.networkcore.core.cores.chat.commands.ChatSpyCommand;
import ir.naiolix.networkcore.core.cores.chat.commands.ClearChatCommand;
import ir.naiolix.networkcore.core.cores.chat.commands.SlowChatCommand;
import ir.naiolix.networkcore.core.cores.chat.listener.ChatListener;
import ir.naiolix.networkcore.core.cores.chat.message.ChatMessageService;
import ir.naiolix.networkcore.core.cores.chat.service.ChatFormatService;
import ir.naiolix.networkcore.core.cores.chat.service.ChatService;
import ir.naiolix.networkcore.core.cores.chat.service.ChatStateService;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.PunishmentCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import org.bukkit.event.HandlerList;

public final class ChatCore extends Core {

    private static ChatCore instance;

    private ChatMessageService messages;
    private ChatStateService state;
    private ChatFormatService formatter;
    private ChatService chatService;
    private ChatListener listener;

    public ChatCore(CoreContext context) {
        super("chat", context);
        instance = this;
    }

    public static ChatCore getInstance() {
        ChatCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Chat core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        this.messages = new ChatMessageService(context().configuration());
        this.state = new ChatStateService(settings().policy().defaultSlowChat());
        this.formatter = new ChatFormatService(this::settings, this.messages);
        this.chatService = new ChatService(
            context().plugin(),
            NetworkCore.getInstance().service(),
            PlayerCore.getInstance().players(),
            context().hooks().luckPerms(),
            PunishmentCore.getInstance().muteQuery(),
            context().frequency(),
            this::settings,
            this.messages,
            this.state,
            this.formatter
        );
        this.listener = new ChatListener(this::settings, this.chatService);
        context().plugin().getServer().getPluginManager().registerEvents(
            this.listener,
            context().plugin()
        );
        this.chatService.start();
        registerCommands();

        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.listener != null) {
            HandlerList.unregisterAll(this.listener);
            this.listener = null;
        }

        if (this.chatService != null) {
            this.chatService.stop();
            this.chatService = null;
        }

        if (this.state != null) {
            this.state.clearAll();
            this.state = null;
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    private void registerCommands() {
        ChatSettings current = settings();
        context().commands().register(
            new ClearChatCommand(this::settings, this.messages, this.chatService),
            current.commands().clearChat().aliases(),
            current.commands().clearChat().permission()
        );
        context().commands().register(
            new ChatLockCommand(this::settings, this.messages, this.chatService),
            current.commands().chatLock().aliases(),
            current.commands().chatLock().permission()
        );
        context().commands().register(
            new SlowChatCommand(this::settings, this.messages, this.chatService),
            current.commands().slowChat().aliases(),
            current.commands().slowChat().permission()
        );
        context().commands().register(
            new ChatSpyCommand(this::settings, this.messages, this.chatService),
            current.commands().chatSpy().aliases(),
            current.commands().chatSpy().permission()
        );
    }

    private ChatSettings settings() {
        return context().configuration().chatSettings();
    }
}
