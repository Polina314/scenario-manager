package quest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Общий список историй для консоли и окна. */
final class ScenarioCatalog {
    /** Журнал загрузки историй. */
    private static final Logger LOGGER = LogManager.getLogger(ScenarioCatalog.class);
    /** Загрузчик файлов отдельной истории. */
    private final ScenarioLoader loader = new ScenarioLoader();

    /** Создаёт каталог сценариев. */
    ScenarioCatalog() {}

    /**
     * Загружает истории из подпапок и сообщает интерфейсу об ошибках.
     * @param root каталог сценариев
     * @param report куда передать сообщение об ошибке
     * @return корректные сценарии в порядке имён подпапок
     */
    List<Scenario> load(Path root, Consumer<String> report) {
        if (!Files.isDirectory(root)) {
            warn(report, "Каталог scenarios не найден. Запустите JAR из папки, содержащей scenarios.");
            return List.of();
        }

        List<Scenario> result = new ArrayList<>();
        try {
            for (Path folder : loader.discover(root)) {
                try {
                    result.add(loader.load(folder));
                } catch (IOException | ScenarioException | SecurityException error) {
                    String detail = error instanceof java.nio.file.NoSuchFileException missing
                            ? "отсутствует файл " + Path.of(missing.getFile()).getFileName()
                            : error.getMessage();
                    warn(report, "Пропущен сценарий " + folder.getFileName() + ": " + detail);
                }
            }
        } catch (IOException | SecurityException error) {
            warn(report, "Не удалось прочитать каталог scenarios: " + error.getMessage());
            return List.of();
        }

        if (result.isEmpty()) warn(report, "В каталоге scenarios нет корректных сценариев.");
        LOGGER.info("Загружено сценариев: {}", result.size());
        return List.copyOf(result);
    }

    /**
     * Записывает предупреждение в журнал и передаёт его интерфейсу.
     * @param report получатель сообщений
     * @param message текст предупреждения
     */
    private void warn(Consumer<String> report, String message) {
        LOGGER.warn("{}", message);
        report.accept(message);
    }
}
