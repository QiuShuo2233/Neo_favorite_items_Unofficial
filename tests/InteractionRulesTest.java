import mycraft.yuyears.neofavoriteitems.domain.InteractionRules;

public final class InteractionRulesTest {
    private static int checks;

    private static void check(boolean ok) {
        checks++;
        if (!ok) throw new AssertionError("Rule case " + checks);
    }

    public static void main(String[] args) {
        for (int action = 0; action < 28; action++) {
            int bit = 1 << action;
            for (int flags = 0; flags < 32; flags++) {
                boolean global = (flags & 1) != 0;
                boolean yes = (flags & 2) != 0;
                boolean no = (flags & 4) != 0;
                boolean enabled = (flags & 8) != 0;
                boolean remote = (flags & 16) != 0;
                int defaults = (global ? bit : 0) | 0x70000000;
                boolean expected = !no && (yes || global);
                check(InteractionRules.allows(bit, defaults, yes ? bit : 0, no ? bit : 0) == expected);
                boolean denied = remote && enabled || (no || !yes && !global && (enabled || remote));
                check(InteractionRules.decide(bit, defaults, yes ? bit : 0, no ? bit : 0,
                    enabled, remote).denied() == denied);
            }
        }
        for (int i = 0; i < 9; i++)
            for (int j = 9; j < 36; j++)
                for (int lock = 0; lock < 41; lock++)
                    check(InteractionRules.pairTouches(1L << lock, i, j) == (lock == i || lock == j));
        check(InteractionRules.pairTouches(0, -1, 9));
        check(InteractionRules.pairTouches(0, 9, 12));
        check(InteractionRules.pairTouches(0, 0, 36));
        System.out.println("PASS pure Java checks " + checks);
    }
}
