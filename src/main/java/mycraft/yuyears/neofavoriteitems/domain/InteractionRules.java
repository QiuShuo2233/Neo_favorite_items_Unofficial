package mycraft.yuyears.neofavoriteitems.domain;

/** Policy bits are stable across saves and packets. This class has no game dependencies. */
public final class InteractionRules {
    private InteractionRules() {}

    public enum Decision {
        ALLOW, SERVER_RESTRICTION, SLOT_RESTRICTION, DEFAULT_RESTRICTION;

        public boolean denied() {
            return this != ALLOW;
        }
    }

    public static boolean allows(int bit, int defaults, int yes, int no) {
        return (no & bit) == 0 && ((defaults | yes) & bit) != 0;
    }

    public static Decision decide(int bit, int defaults, int yes, int no,
                                  boolean enabled, boolean remote) {
        if (remote && enabled) return Decision.SERVER_RESTRICTION;
        if ((no & bit) != 0) return Decision.SLOT_RESTRICTION;
        if (((yes | defaults) & bit) != 0)
            return Decision.ALLOW;
        return Decision.DEFAULT_RESTRICTION;
    }

    public static boolean pairTouches(long locked, int first, int second) {
        if (first < 0 || first >= 9 || second < 9 || second >= 36) return true;
        return (locked & ((1L << first) | (1L << second))) != 0;
    }
}
