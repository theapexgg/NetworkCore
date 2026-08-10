package ir.naiolix.networkcore.core.cores.travel.menu;

import ir.naiolix.networkcore.core.cores.travel.model.TravelDestination;
import ir.naiolix.networkcore.core.cores.travel.model.TravelMenuType;

import java.util.List;

public final class TravelMenuSession {

    private final TravelMenuType type;
    private int page;
    private List<TravelDestination> destinations;

    public TravelMenuSession(TravelMenuType type) {
        this.type = type;
        this.destinations = List.of();
    }

    public TravelMenuType type() {
        return this.type;
    }

    public int page() {
        return this.page;
    }

    public void previousPage() {
        this.page = Math.max(0, this.page - 1);
    }

    public void nextPage(int visibleCount, int pageSize) {
        if (visibleCount >= pageSize) {
            this.page++;
        }
    }

    public List<TravelDestination> destinations() {
        return this.destinations;
    }

    public void destinations(List<TravelDestination> destinations) {
        this.destinations = destinations == null ? List.of() : List.copyOf(destinations);
    }
}
