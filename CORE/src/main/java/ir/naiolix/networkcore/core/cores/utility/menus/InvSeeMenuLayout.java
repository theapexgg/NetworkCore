package ir.naiolix.networkcore.core.cores.utility.menus;

import java.util.HashMap;
import java.util.Map;

public final class InvSeeMenuLayout {

    public static final int SIZE = 54;
    public static final int HEADER_SLOT = 4;
    public static final int BOOTS_SLOT = 10;
    public static final int LEGGINGS_SLOT = 11;
    public static final int CHESTPLATE_SLOT = 12;
    public static final int HELMET_SLOT = 13;
    public static final Map<Integer, Integer> STORAGE_SLOTS = storageSlots();

    private InvSeeMenuLayout() {
    }

    public static boolean editable(int slot) {
        return armorIndex(slot) >= 0 || STORAGE_SLOTS.containsKey(slot);
    }

    public static int armorIndex(int slot) {
        return switch (slot) {
            case BOOTS_SLOT -> 0;
            case LEGGINGS_SLOT -> 1;
            case CHESTPLATE_SLOT -> 2;
            case HELMET_SLOT -> 3;
            default -> -1;
        };
    }

    private static Map<Integer, Integer> storageSlots() {
        Map<Integer, Integer> slots = new HashMap<>();
        int inventoryIndex = 9;

        for (int slot = 18; slot <= 44; slot++) {
            slots.put(slot, inventoryIndex);
            inventoryIndex++;
        }

        for (int slot = 45; slot <= 53; slot++) {
            slots.put(slot, slot - 45);
        }

        return Map.copyOf(slots);
    }
}
