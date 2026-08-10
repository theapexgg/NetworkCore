package ir.naiolix.networkcore.core.cores.messaging;

import ir.naiolix.networkcore.configuration.settings.messaging.MessagingSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.messaging.cache.ReplyCache;
import ir.naiolix.networkcore.core.cores.messaging.commands.IgnoreCommand;
import ir.naiolix.networkcore.core.cores.messaging.commands.IgnoreListCommand;
import ir.naiolix.networkcore.core.cores.messaging.commands.MsgCommand;
import ir.naiolix.networkcore.core.cores.messaging.commands.ReplyCommand;
import ir.naiolix.networkcore.core.cores.messaging.message.MessagingMessageService;
import ir.naiolix.networkcore.core.cores.messaging.repository.IgnoreRepository;
import ir.naiolix.networkcore.core.cores.messaging.service.PrivateMessageService;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.punishment.PunishmentCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

public final class MessagingCore extends Core {

    private static MessagingCore instance;

    private IgnoreRepository ignoreRepository;
    private ReplyCache replyCache;
    private MessagingMessageService messages;
    private PrivateMessageService privateMessages;

    public MessagingCore(CoreContext context) {
        super("messaging", context);
        instance = this;
    }

    public static MessagingCore getInstance() {
        MessagingCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Messaging core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        this.ignoreRepository = new IgnoreRepository(context().database(), context().executor());
        this.ignoreRepository.ensureIndexes();
        this.replyCache = new ReplyCache();
        this.messages = new MessagingMessageService(context().configuration());
        this.privateMessages = new PrivateMessageService(
            context().plugin(),
            NetworkCore.getInstance().service(),
            PlayerCore.getInstance().players(),
            this.ignoreRepository,
            this.replyCache,
            PunishmentCore.getInstance().muteQuery(),
            context().frequency(),
            this::settings,
            this.messages
        );
        this.privateMessages.start();
        registerCommands();

        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.privateMessages != null) {
            this.privateMessages.stop();
            this.privateMessages = null;
        }

        if (this.replyCache != null) {
            this.replyCache.clear();
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    public PrivateMessageService messaging() {
        PrivateMessageService current = this.privateMessages;

        if (current == null) {
            throw new IllegalStateException("Messaging service is not available.");
        }

        return current;
    }

    private void registerCommands() {
        MessagingSettings current = settings();
        context().commands().register(
            new MsgCommand(context().plugin(), this::settings, this.messages, this.privateMessages),
            current.commands().msgAliases(),
            current.commands().msgPermission()
        );
        context().commands().register(
            new ReplyCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.privateMessages
            ),
            current.commands().replyAliases(),
            current.commands().replyPermission()
        );
        context().commands().register(
            new IgnoreCommand(
                context().plugin(),
                this::settings,
                this.messages,
                PlayerCore.getInstance().players(),
                this.privateMessages
            ),
            current.commands().ignoreAliases(),
            current.commands().ignorePermission()
        );
        context().commands().register(
            new IgnoreListCommand(
                context().plugin(),
                this::settings,
                this.messages,
                this.privateMessages
            ),
            current.commands().ignoreListAliases(),
            current.commands().ignoreListPermission()
        );
    }

    private MessagingSettings settings() {
        return context().configuration().messagingSettings();
    }
}
