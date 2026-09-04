package ir.naiolix.networkcore.core.cores.friends;

import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.friends.commands.FriendsCommand;
import ir.naiolix.networkcore.core.cores.friends.message.FriendMessageService;
import ir.naiolix.networkcore.core.cores.friends.placeholder.FriendsPlaceholderExpansion;
import ir.naiolix.networkcore.core.cores.friends.repository.FriendRepository;
import ir.naiolix.networkcore.core.cores.friends.service.FriendNotificationService;
import ir.naiolix.networkcore.core.cores.friends.service.FriendService;
import ir.naiolix.networkcore.core.cores.friends.service.FriendsServiceImpl;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

import java.util.List;

public final class FriendsCore extends Core {

    private FriendRepository repository;
    private FriendService service;
    private FriendsServiceImpl api;
    private FriendNotificationService notifications;
    private FriendsPlaceholderExpansion placeholders;

    public FriendsCore(CoreContext context) {
        super("friends", context);
    }

    @Override
    public CoreLoadResult load() {
        this.repository = new FriendRepository(context().database(), context().executor());
        this.repository.ensureIndexes();
        this.service = new FriendService(this.repository, PlayerCore.getInstance().players());
        this.api = new FriendsServiceImpl(
            this.repository,
            PlayerCore.getInstance().players(),
            NetworkCore.getInstance().service()
        );
        this.api.start();
        this.placeholders = FriendsPlaceholderExpansion.register(this.api);
        if (this.placeholders != null) {
            this.api.onUpdate(this.placeholders::invalidate);
        }
        FriendMessageService messages = new FriendMessageService();
        this.notifications = new FriendNotificationService(
            context().plugin(),
            NetworkCore.getInstance().service(),
            messages
        );
        this.notifications.start();
        context().commands().register(
            new FriendsCommand(
                context().plugin(),
                this.service,
                this.api,
                messages,
                this.notifications
            ),
            List.of("friend", "f")
        );
        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.placeholders != null) {
            this.placeholders.unregisterQuietly();
            this.placeholders = null;
        }
        if (this.notifications != null) {
            this.notifications.stop();
            this.notifications = null;
        }
        if (this.api != null) {
            this.api.stop();
            this.api = null;
        }

        this.service = null;
        this.repository = null;
        return CoreShutdownResult.success(name());
    }
}
