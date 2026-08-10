package ir.naiolix.networkcore.core.cores.friends;

import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.friends.commands.FriendsCommand;
import ir.naiolix.networkcore.core.cores.friends.message.FriendMessageService;
import ir.naiolix.networkcore.core.cores.friends.repository.FriendRepository;
import ir.naiolix.networkcore.core.cores.friends.service.FriendService;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

import java.util.List;

public final class FriendsCore extends Core {

    private FriendRepository repository;
    private FriendService service;

    public FriendsCore(CoreContext context) {
        super("friends", context);
    }

    @Override
    public CoreLoadResult load() {
        this.repository = new FriendRepository(context().database(), context().executor());
        this.repository.ensureIndexes();
        this.service = new FriendService(this.repository, PlayerCore.getInstance().players());
        FriendMessageService messages = new FriendMessageService(context().configuration());
        context().commands().register(
            new FriendsCommand(context().plugin(), this.service, messages),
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
        this.service = null;
        this.repository = null;
        return CoreShutdownResult.success(name());
    }
}
