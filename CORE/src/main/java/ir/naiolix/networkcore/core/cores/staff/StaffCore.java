package ir.naiolix.networkcore.core.cores.staff;

import ir.naiolix.networkcore.configuration.settings.staff.StaffSettings;
import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.player.PlayerCore;
import ir.naiolix.networkcore.core.cores.staff.commands.AdminChatCommand;
import ir.naiolix.networkcore.core.cores.staff.commands.HelpopCommand;
import ir.naiolix.networkcore.core.cores.staff.commands.StaffChatCommand;
import ir.naiolix.networkcore.core.cores.staff.commands.StaffListCommand;
import ir.naiolix.networkcore.core.cores.staff.message.StaffMessageRenderer;
import ir.naiolix.networkcore.core.cores.staff.policy.StaffChannelPolicy;
import ir.naiolix.networkcore.core.cores.staff.repository.StaffHistoryRepository;
import ir.naiolix.networkcore.core.cores.staff.service.StaffCommunicationApiService;
import ir.naiolix.networkcore.core.cores.staff.service.StaffRosterService;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

public final class StaffCore extends Core {

    private static StaffCore instance;

    private StaffHistoryRepository historyRepository;
    private StaffMessageRenderer renderer;
    private StaffChannelPolicy policy;
    private StaffCommunicationApiService service;
    private StaffRosterService roster;

    public StaffCore(CoreContext context) {
        super("staff", context);
        instance = this;
    }

    public static StaffCore getInstance() {
        StaffCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Staff core has not been initialized.");
        }

        return current;
    }

    public static StaffCore current() {
        return instance;
    }

    @Override
    public CoreLoadResult load() {
        this.historyRepository = new StaffHistoryRepository(
            context().database(),
            context().executor()
        );
        this.historyRepository.ensureIndexes();
        this.renderer = new StaffMessageRenderer(this::settings);
        this.policy = new StaffChannelPolicy(this::settings);
        this.service = new StaffCommunicationApiService(
            context().plugin(),
            NetworkCore.getInstance().service(),
            PlayerCore.getInstance().servers(),
            this.historyRepository,
            context().hooks().luckPerms(),
            context().frequency(),
            this::settings,
            this.renderer,
            this.policy
        );
        this.service.start();
        this.roster = new StaffRosterService(
            context().plugin(),
            context().hooks().luckPerms(),
            this::settings
        );
        this.roster.start();
        registerCommands();

        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.roster != null) {
            this.roster.stop();
            this.roster = null;
        }
        if (this.service != null) {
            this.service.stop();
            this.service = null;
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }


    public boolean available() {
        return this.service != null;
    }

    public StaffCommunicationApiService staff() {
        StaffCommunicationApiService current = this.service;

        if (current == null) {
            throw new IllegalStateException("Staff communication service is not available.");
        }

        return current;
    }

    private void registerCommands() {
        StaffSettings current = settings();
        context().commands().register(
            new StaffChatCommand(context().plugin(), this::settings, this.service),
            current.commands().staffChatAliases(),
            current.commands().staffChatPermission()
        );
        context().commands().register(
            new AdminChatCommand(context().plugin(), this::settings, this.service),
            current.commands().adminChatAliases(),
            current.commands().adminChatPermission()
        );
        context().commands().register(
            new HelpopCommand(context().plugin(), this::settings, this.service),
            current.commands().helpopAliases(),
            current.commands().helpopPermission()
        );
        context().commands().register(
            new StaffListCommand(
                context().plugin(),
                this::settings,
                this.service,
                this.roster
            ),
            current.commands().staffListAliases(),
            current.commands().staffListPermission()
        );
    }

    private StaffSettings settings() {
        return context().configuration().staffSettings();
    }
}
