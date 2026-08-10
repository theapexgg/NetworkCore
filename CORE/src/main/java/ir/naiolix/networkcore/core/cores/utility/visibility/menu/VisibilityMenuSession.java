package ir.naiolix.networkcore.core.cores.utility.visibility.menu;

import java.util.UUID;

public final class VisibilityMenuSession {

    private final VisibilityMenuType type;
    private final UUID targetId;
    private final String targetName;
    private int page;

    public VisibilityMenuSession(VisibilityMenuType type) {
        this(type, null, "");
    }

    public VisibilityMenuSession(VisibilityMenuType type, UUID targetId, String targetName) {
        this.type = type;
        this.targetId = targetId;
        this.targetName = targetName == null ? "" : targetName;
    }

    public VisibilityMenuType type() {
        return this.type;
    }

    public UUID targetId() {
        return this.targetId;
    }

    public String targetName() {
        return this.targetName;
    }

    public int page() {
        return this.page;
    }

    public void previousPage() {
        if (this.page > 0) {
            this.page--;
        }
    }

    public void nextPage(int totalItems, int pageSize) {
        int maxPage = Math.max(0, (int) Math.ceil(totalItems / (double) pageSize) - 1);

        if (this.page < maxPage) {
            this.page++;
        }
    }
}
