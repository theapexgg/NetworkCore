package ir.naiolix.networkcore.hook;

public interface Hook {

    HookType type();

    boolean load();

    void reload();

    void shutdown();
}
