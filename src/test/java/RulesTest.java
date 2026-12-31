import org.junit.Test;
import static org.junit.Assert.*;
import mycraft.yuyears.neofavoriteitems.domain.InteractionRules;

public class RulesTest {
    @Test public void legacyRuleMatrix() {
        InteractionRulesTest.main(new String[0]);
    }
    @Test public void remoteRestrictionHasPriority() {
        assertEquals(InteractionRules.Decision.SERVER_RESTRICTION,
            InteractionRules.decide(1,1,1,0,true,true));
    }
    @Test public void localDenyWins() {
        assertEquals(InteractionRules.Decision.SLOT_RESTRICTION,
            InteractionRules.decide(8,8,8,8,true,false));
    }
}
