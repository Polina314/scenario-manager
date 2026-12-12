package quest;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class QuestEngineTest {
    @ParameterizedTest
    @CsvSource({
        "1,1,power", "1,2,manual", "2,1,rescue",
        "2,2,relay", "3,1,flare", "3,2,map"
    })
    void reachesEachLighthouseEnding(int first, int second, String ending) throws Exception {
        var scenario = new ScenarioLoader().load(Path.of("scenarios/station"));
        var engine = new QuestEngine(scenario);

        assertTrue(engine.choose(first));
        assertTrue(engine.choose(second));
        assertEquals(scenario.scenes().get(ending), engine.current());
        assertTrue(engine.current().choices().isEmpty());
        assertFalse(engine.choose(1));
    }

    @Test
    void invalidChoiceLeavesSceneUnchanged() throws Exception {
        var scenario = new ScenarioLoader().load(Path.of("scenarios/museum"));
        var engine = new QuestEngine(scenario);
        var original = engine.current();

        assertFalse(engine.choose(0));
        assertFalse(engine.choose(-1));
        assertFalse(engine.choose(3));
        assertSame(original, engine.current());
    }
}
