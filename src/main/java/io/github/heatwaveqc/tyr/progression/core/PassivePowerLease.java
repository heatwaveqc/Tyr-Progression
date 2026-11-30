package io.github.heatwaveqc.tyr.progression.core;

/** Client snapshot freshness is fail-closed after a bounded lifetime. */
public final class PassivePowerLease {
    public static final int MAX_AGE_TICKS = 40;
    public static final int REFRESH_TICKS = 20;
    public static final int NIGHT_VISION_MAX_AGE_TICKS = 300;
    public static final int NIGHT_VISION_REFRESH_TICKS = 90;
    public static final String NIGHT_VISION_ID = "minecraft:night_vision";
    private PassivePowerLease() {}
    public static boolean valid(int receivedAt, int currentTick) {
        return valid(receivedAt,currentTick,false);
    }
    public static boolean valid(int receivedAt,int currentTick,boolean nightVision) {
        int maxAge=nightVision?NIGHT_VISION_MAX_AGE_TICKS:MAX_AGE_TICKS;
        return receivedAt >= 0 && currentTick >= receivedAt
                && currentTick - receivedAt <= maxAge;
    }
    public static int refreshTicks(boolean nightVision,boolean otherPowers) {
        return nightVision&&!otherPowers?NIGHT_VISION_REFRESH_TICKS:REFRESH_TICKS;
    }
}
