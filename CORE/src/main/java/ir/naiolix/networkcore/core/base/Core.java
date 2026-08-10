package ir.naiolix.networkcore.core.base;

import ir.naiolix.networkcore.core.context.CoreContext;
import ir.naiolix.networkcore.core.result.CoreLoadResult;
import ir.naiolix.networkcore.core.result.CoreReloadResult;
import ir.naiolix.networkcore.core.result.CoreShutdownResult;

public abstract class Core {

    private final String name;
    private final CoreContext context;

    protected Core(String name, CoreContext context) {
        this.name = name;
        this.context = context;
    }

    public final String name() {
        return this.name;
    }

    protected final CoreContext context() {
        return this.context;
    }

    public abstract CoreLoadResult load();

    public abstract CoreReloadResult reload();

    public abstract CoreShutdownResult shutdown();
}
