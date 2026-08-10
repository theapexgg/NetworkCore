package ir.naiolix.networkcore.core;

import ir.naiolix.networkcore.core.base.Core;
import ir.naiolix.networkcore.core.dependency.CoreDependencyResolver;
import ir.naiolix.networkcore.core.event.CoreStage;
import ir.naiolix.networkcore.core.event.CoreStageEvent;
import ir.naiolix.networkcore.core.registry.CoreRegistration;
import ir.naiolix.networkcore.core.registry.CoreRegistry;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreResultStatus;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;
import ir.naiolix.networkcore.logger.Logger;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CoreManager {

    private final CoreRegistry registry;
    private final CoreDependencyResolver dependencyResolver;
    private final Logger logger;
    private final List<CoreRegistration> loadedOrder;

    public CoreManager(Logger logger) {
        this.registry = new CoreRegistry();
        this.dependencyResolver = new CoreDependencyResolver();
        this.logger = logger;
        this.loadedOrder = new ArrayList<>();
    }

    public void register(CoreRegistration registration) {
        this.registry.register(registration);
    }

    public void load() {
        List<CoreRegistration> ordered = this.dependencyResolver.resolve(this.registry);

        for (CoreRegistration registration : ordered) {
            Core core = registration.core();
            fire(core, CoreStage.LOAD);
            CoreLoadResult result = load(core);

            if (result.status() == CoreResultStatus.FAILED) {
                Throwable cause = result.cause();

                if (cause != null) {
                    this.logger.print(cause);
                }

                throw new IllegalStateException(
                    "Failed to load core " + core.name() + ": " + result.message()
                );
            }

            this.loadedOrder.add(registration);
            fire(core, CoreStage.ENABLE);
        }
    }

    public void reload() {
        for (CoreRegistration registration : this.loadedOrder) {
            Core core = registration.core();
            CoreReloadResult result = reload(core);

            if (result.status() == CoreResultStatus.FAILED) {
                this.logger.error(
                    "Failed to reload core {}: {}",
                    core.name(),
                    result.message()
                );

                if (result.cause() != null) {
                    this.logger.print(result.cause());
                }

                continue;
            }

            fire(core, CoreStage.RELOAD);
        }
    }

    public void shutdown() {
        List<CoreRegistration> reverse = new ArrayList<>(this.loadedOrder);
        Collections.reverse(reverse);

        for (CoreRegistration registration : reverse) {
            Core core = registration.core();
            CoreShutdownResult result = shutdown(core);

            if (result.status() == CoreResultStatus.FAILED) {
                this.logger.error(
                    "Failed to shutdown core {}: {}",
                    core.name(),
                    result.message()
                );

                if (result.cause() != null) {
                    this.logger.print(result.cause());
                }
            }

            fire(core, CoreStage.DISABLE);
        }

        this.loadedOrder.clear();
        this.registry.clear();
    }

    private CoreLoadResult load(Core core) {
        try {
            return core.load();
        } catch (RuntimeException exception) {
            return CoreLoadResult.failed(core.name(), exception.getMessage(), exception);
        }
    }

    private CoreReloadResult reload(Core core) {
        try {
            return core.reload();
        } catch (RuntimeException exception) {
            return CoreReloadResult.failed(core.name(), exception.getMessage(), exception);
        }
    }

    private CoreShutdownResult shutdown(Core core) {
        try {
            return core.shutdown();
        } catch (RuntimeException exception) {
            return CoreShutdownResult.failed(core.name(), exception.getMessage(), exception);
        }
    }

    private void fire(Core core, CoreStage stage) {
        Bukkit.getPluginManager().callEvent(new CoreStageEvent(core.name(), stage));
    }
}
