package quest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioLoaderTest {
    @TempDir
    Path root;
    private final ScenarioLoader loader = new ScenarioLoader();

    @Test
    void discoversNewScenarioAndReadsUtf8WithBom() throws Exception {
        var folder = writeScenario("custom", "a=Начало\nb=Финал\n", "a|Продолжить|b\n");
        Files.writeString(folder.resolve("scenario.txt"), "\uFEFFtitle=Новая история\nstart=a\n");

        assertEquals(1, loader.discover(root).size());
        var scenario = loader.load(folder);
        assertEquals("Новая история", scenario.title());
        assertEquals("Продолжить", scenario.scenes().get("a").choices().getFirst().label());
    }

    @Test
    void rejectsUnknownTarget() throws Exception {
        var folder = writeScenario("broken", "a=Начало", "a|Дальше|missing");
        var error = assertThrows(ScenarioException.class, () -> loader.load(folder));

        assertTrue(error.getMessage().contains("branches.txt, строка 1"));
        assertTrue(error.getMessage().contains("неизвестная сцена"));
    }

    @Test
    void rejectsUnreachableScene() throws Exception {
        var folder = writeScenario("orphan", "a=Начало\nb=Сирота", "");
        var error = assertThrows(ScenarioException.class, () -> loader.load(folder));

        assertTrue(error.getMessage().contains("Недостижимая сцена: b"));
    }

    @Test
    void rejectsCycleWithoutEnding() throws Exception {
        var folder = writeScenario("cycle", "a=Начало\nb=Комната", "a|Дальше|b\nb|Назад|a");
        var error = assertThrows(ScenarioException.class, () -> loader.load(folder));

        assertTrue(error.getMessage().contains("нет пути к финалу"));
    }

    @Test
    void acceptsCycleWithAnExit() throws Exception {
        var folder = writeScenario("cycle", "a=Начало\nb=Комната\nc=Финал",
                "a|Дальше|b\nb|Назад|a\nb|Выход|c");
        var engine = new QuestEngine(loader.load(folder));

        assertTrue(engine.choose(1));
        assertTrue(engine.choose(1));
        assertTrue(engine.choose(1));
        assertTrue(engine.choose(2));
        assertEquals("Финал", engine.current().text());
    }

    @Test
    void catalogSkipsMissingFileAndKeepsOtherScenarios() throws Exception {
        var broken = Files.createDirectory(root.resolve("broken"));
        assertThrows(IOException.class, () -> loader.load(broken));
        writeScenario("valid", "a=Финал", "");
        var warnings = new ArrayList<String>();

        var available = new ScenarioCatalog().load(root, warnings::add);

        assertEquals(1, available.size());
        assertEquals("valid", available.getFirst().title());
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("scenario.txt"));
    }

    private Path writeScenario(String name, String nodes, String branches) throws IOException {
        var folder = Files.createDirectory(root.resolve(name));
        Files.writeString(folder.resolve("scenario.txt"), "title=" + name + "\nstart=a\n");
        Files.writeString(folder.resolve("nodes.txt"), nodes);
        Files.writeString(folder.resolve("branches.txt"), branches);
        return folder;
    }
}
