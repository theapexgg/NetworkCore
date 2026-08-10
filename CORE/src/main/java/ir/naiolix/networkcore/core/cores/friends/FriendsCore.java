package ir.naiolix.networkcore.core.cores.friends;

import ir.naiolix.networkcore.api.friends.FriendsService;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.friends.commands.FriendsCommand;
import ir.naiolix.networkcore.core.cores.friends.message.FriendMessageService;
import ir.naiolix.networkcore.core.cores.friends.placeholder.FriendsPlaceholderExpansion;
import ir.naiolix.networkcore.core.cores.friends.repository.FriendRepository;
import ir.naiolix.networkcore.core.cores.friends.service.FriendsServiceImpl;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

import java.util.List;

public final class FriendsCore extends Core {

    private FriendRepository repository;
    private FriendsServiceImpl service;
    private FriendsPlaceholderExpansion placeholders;

    public FriendsCore(CoreContext context) {
        super("friends", context);
    }

    @Override
    public CoreLoadResult load() {
        this.repository = new FriendRepository(context().database(), context().executor());
        this.repository.ensureIndexes();
        this.service = new FriendsServiceImpl(
            this.repository,
            PlayerCore.getInstance().players(),
            NetworkCore.getInstance().service()
        );
        this.service.start();
        FriendMessageService messages = new FriendMessageService(context().configuration());
        context().commands().register(
            new FriendsCommand(context().plugin(), this.service, messages),
            List.of("friend", "f")
        );
        this.placeholders = FriendsPlaceholderExpansion.register(this.service);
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
        if (this.service != null) {
            this.service.stop();
        }
        this.service = null;
        this.repository = null;
        return CoreShutdownResult.success(name());
    }

    public FriendsService friends() {
        return this.service;
    }
}
