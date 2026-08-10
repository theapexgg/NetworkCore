package ir.naiolix.networkcore.core.cores.grant.menus;

import java.util.Arrays;

public final class GrantMenuLayout {

    public static final int SIZE = 27;
    public static final int INFO_SLOT = 4;
    public static final int PREVIOUS_SLOT = 18;
    public static final int BACK_SLOT = 22;
    public static final int NEXT_SLOT = 26;
    public static final int EMPTY_SLOT = 13;
    public static final int PAGE_SIZE = 7;

    private static final int[] ONE = {13};
    private static final int[] TWO = {12, 14};
    private static final int[] THREE = {11, 13, 15};
    private static final int[] FOUR = {10, 12, 14, 16};
    private static final int[] FIVE = {10, 11, 13, 15, 16};
    private static final int[] SEVEN = {10, 11, 12, 13, 14, 15, 16};

    private GrantMenuLayout() {
    }

    public static int[] contentSlots(int visibleEntries) {
        return switch (Math.max(0, visibleEntries)) {
            case 0 -> new int[0];
            case 1 -> Arrays.copyOf(ONE, ONE.length);
            case 2 -> Arrays.copyOf(TWO, TWO.length);
            case 3 -> Arrays.copyOf(THREE, THREE.length);
            case 4 -> Arrays.copyOf(FOUR, FOUR.length);
            case 5, 6 -> Arrays.copyOf(FIVE, FIVE.length);
            default -> Arrays.copyOf(SEVEN, SEVEN.length);
        };
    }
}
