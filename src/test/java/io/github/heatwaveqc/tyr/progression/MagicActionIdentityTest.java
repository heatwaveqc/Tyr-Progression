package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
class MagicActionIdentityTest {
    @Test void immutableOriginAndDeduplicatedTags(){
        var school=new Action("school","irons_spellbooks:holy");
        var actions=new ArrayList<Action>();actions.add(school);actions.add(school);
        var identity=new MagicActionIdentity("irons_spellbooks",actions,Evidence.PAID_EFFECT_RETURN);
        actions.clear();
        assertEquals(2,identity.actions().size());
        assertEquals(Set.of("tyr_progression:magic/holy"),identity.affinities(Map.of(
            school,Set.of("tyr_progression:magic/holy"),
            new Action("provider","botania:magic"),Set.of("tyr_progression:magic/nature"))));
        assertThrows(UnsupportedOperationException.class,()->identity.actions().clear());
        assertThrows(IllegalArgumentException.class,()->MagicActionIdentity.of("bad:provider",Evidence.PAID_CAST));
    }
    @Test void evidenceKindsRemainDistinct(){
        var paid=MagicActionIdentity.of("hexcasting",Evidence.PAID_CAST);
        assertNotEquals(paid.evidence(),Evidence.PAID_EFFECT_RETURN);
        assertNotEquals(paid.evidence(),Evidence.RITUAL_SETTLED);
    }
}
