package ir.naiolix.networkcore.core.cores.report;

import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.cores.network.NetworkCore;
import ir.naiolix.networkcore.core.cores.report.commands.ReportBanCommand;
import ir.naiolix.networkcore.core.cores.report.commands.ReportCommand;
import ir.naiolix.networkcore.core.cores.report.commands.ReportsCommand;
import ir.naiolix.networkcore.core.cores.report.commands.UnreportBanCommand;
import ir.naiolix.networkcore.core.cores.report.menus.ReportMenuService;
import ir.naiolix.networkcore.core.cores.report.message.ReportMessageService;
import ir.naiolix.networkcore.core.cores.report.repository.ReportBanRepository;
import ir.naiolix.networkcore.core.cores.report.repository.ReportRepository;
import ir.naiolix.networkcore.core.cores.report.service.ReportServiceImpl;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

import java.util.List;

public final class ReportCore extends Core {

    private static ReportCore instance;

    private ReportRepository repository;
    private ReportBanRepository banRepository;
    private ReportMessageService messages;
    private ReportServiceImpl service;
    private ReportMenuService menus;

    public ReportCore(CoreContext context) {
        super("report", context);
        instance = this;
    }

    public static ReportCore getInstance() {
        ReportCore current = instance;

        if (current == null) {
            throw new IllegalStateException("Report core has not been initialized.");
        }

        return current;
    }

    @Override
    public CoreLoadResult load() {
        this.repository = new ReportRepository(context().database(), context().executor());
        this.repository.ensureIndexes();
        this.banRepository = new ReportBanRepository(context().database(), context().executor());
        this.banRepository.ensureIndexes();
        this.messages = new ReportMessageService();
        this.service = new ReportServiceImpl(
            this.repository,
            this.banRepository,
            NetworkCore.getInstance().service(),
            this.messages,
            () -> context().configuration().reportSettings()
        );
        this.service.start();
        this.menus = new ReportMenuService(
            context().plugin(),
            this.service,
            this.messages,
            context().frequency(),
            () -> context().configuration().reportSettings()
        );
        this.menus.register();
        context().commands().register(
            new ReportCommand(this.service, this.messages, context().frequency()),
            context().configuration().reportSettings().commands().reportAliases(),
            context().configuration().reportSettings().commands().reportPermission()
        );
        context().commands().register(
            new ReportsCommand(this.menus, this.messages),
            context().configuration().reportSettings().commands().reportsAliases(),
            context().configuration().reportSettings().commands().reportsPermission()
        );
        context().commands().register(
            new ReportBanCommand(this.service, this.messages, false),
            context().configuration().reportSettings().commands().reportBanAliases(),
            context().configuration().reportSettings().commands().reportBanPermission()
        );
        context().commands().register(
            new UnreportBanCommand(this.service, this.messages),
            context().configuration().reportSettings().commands().unreportBanAliases(),
            context().configuration().reportSettings().commands().unreportBanPermission()
        );
        return CoreLoadResult.success(name());
    }

    @Override
    public CoreReloadResult reload() {
        return CoreReloadResult.success(name());
    }

    @Override
    public CoreShutdownResult shutdown() {
        if (this.service != null) {
            this.service.stop();
            this.service = null;
        }

        instance = null;
        return CoreShutdownResult.success(name());
    }

    public ReportServiceImpl reports() {
        ReportServiceImpl current = this.service;

        if (current == null) {
            throw new IllegalStateException("Report service is not available.");
        }

        return current;
    }
}
