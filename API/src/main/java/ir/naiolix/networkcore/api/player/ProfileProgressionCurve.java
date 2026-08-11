package ir.naiolix.networkcore.api.player;

/**
 * Profile XP → level curve (ported from ApexCore PlayerData).
 * Source of truth for denormalized {@code profileLevel} fields on network players.
 */
public final class ProfileProgressionCurve {

    private volatile int xpPerLevelEarly = 600;
    private volatile int xpPerLevelMid = 600;
    private volatile int xpPerLevelLate = 12000;
    private volatile int xpPerLevelLateGrowthEvery = 10;
    private volatile int xpPerLevelLateGrowthAmount = 2000;
    private volatile int xpPerLevelCenturyBonus = 5000;
    private volatile double scaleAt100Plus = 0.25D;
    private volatile boolean passiveDisabledAt100Plus = true;

    public void configure(
        int early,
        int mid,
        int late,
        int lateGrowthEvery,
        int lateGrowthAmount,
        int centuryBonus
    ) {
        this.xpPerLevelEarly = Math.max(100, early);
        this.xpPerLevelMid = Math.max(this.xpPerLevelEarly, mid);
        this.xpPerLevelLate = Math.max(this.xpPerLevelMid, late);
        this.xpPerLevelLateGrowthEvery = Math.max(1, lateGrowthEvery);
        this.xpPerLevelLateGrowthAmount = Math.max(0, lateGrowthAmount);
        this.xpPerLevelCenturyBonus = Math.max(0, centuryBonus);
    }

    public void configureGrantPolicy(double scaleAt100Plus, boolean passiveDisabledAt100Plus) {
        this.scaleAt100Plus = Math.max(0.0D, Math.min(1.0D, scaleAt100Plus));
        this.passiveDisabledAt100Plus = passiveDisabledAt100Plus;
    }

    public ProfileProgression resolve(int totalXp) {
        int xp = Math.max(0, totalXp);
        int earlyBand = 49 * this.xpPerLevelEarly;
        int midBand = 50 * this.xpPerLevelMid;

        if (xp < earlyBand) {
            int level = 1 + (xp / this.xpPerLevelEarly);
            int into = xp % this.xpPerLevelEarly;
            return new ProfileProgression(totalXp, level, into, this.xpPerLevelEarly);
        }

        xp -= earlyBand;
        if (xp < midBand) {
            int level = 50 + (xp / this.xpPerLevelMid);
            int into = xp % this.xpPerLevelMid;
            return new ProfileProgression(totalXp, level, into, this.xpPerLevelMid);
        }

        xp -= midBand;
        int level = 100;
        while (true) {
            int req = xpRequiredForLevel(level);
            if (xp < req) {
                return new ProfileProgression(Math.max(0, totalXp), level, xp, req);
            }
            xp -= req;
            level++;
        }
    }

    public int scaleGrant(int currentXp, int amount) {
        if (amount <= 0) {
            return 0;
        }
        ProfileProgression progress = resolve(currentXp);
        if (progress.profileLevel() < 100) {
            return amount;
        }
        if (this.scaleAt100Plus <= 0.0D) {
            return 0;
        }
        return Math.max(1, (int) Math.round(amount * this.scaleAt100Plus));
    }

    public boolean shouldGrantPassive(int currentXp) {
        if (!this.passiveDisabledAt100Plus) {
            return true;
        }
        return resolve(currentXp).profileLevel() < 100;
    }

    private int xpRequiredForLevel(int currentLevel) {
        if (currentLevel < 50) {
            return this.xpPerLevelEarly;
        }
        if (currentLevel < 100) {
            return this.xpPerLevelMid;
        }
        int growthSteps = (currentLevel - 100) / this.xpPerLevelLateGrowthEvery;
        int centurySteps = Math.max(0, (currentLevel - 100) / 100);
        return this.xpPerLevelLate
            + (growthSteps * this.xpPerLevelLateGrowthAmount)
            + (centurySteps * this.xpPerLevelCenturyBonus);
    }
}
