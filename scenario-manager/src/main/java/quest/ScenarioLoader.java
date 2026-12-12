package quest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Читает файлы истории и проверяет связи между сценами. */
public final class ScenarioLoader {
    /** Создаёт загрузчик файлов сценария. */
    public ScenarioLoader() {}

    /** Находит подпапки сценариев и сортирует их по имени.
     * @param root каталог сценариев
     * @return пути к подпапкам
     * @throws IOException если каталог нельзя прочитать
     */
    public List<Path> discover(Path root) throws IOException {
        try (Stream<Path> dirs = Files.list(root)) {
            return dirs.filter(Files::isDirectory).sorted().toList();
        } catch (java.io.UncheckedIOException error) {
            throw error.getCause();
        }
    }

    /** Загружает один сценарий из трёх текстовых файлов.
     * @param folder папка отдельного сценария
     * @return проверенный сценарий
     * @throws IOException при ошибке чтения
     * @throws ScenarioException при нарушении формата или структуры графа
     */
    public Scenario load(Path folder) throws IOException, ScenarioException {
        var settings = readPairs(folder.resolve("scenario.txt"));
        if (!settings.keySet().equals(Set.of("title", "start"))) {
            throw new ScenarioException("scenario.txt должен содержать title и start");
        }
        var texts = readPairs(folder.resolve("nodes.txt"));
        var choices = readChoices(folder.resolve("branches.txt"), texts.keySet());
        Map<String, Scene> scenes = new LinkedHashMap<>();
        for (var entry : texts.entrySet()) {
            var actions = choices.getOrDefault(entry.getKey(), List.of());
            scenes.put(entry.getKey(), new Scene(entry.getValue().replace("\\n", "\n"), actions));
        }
        String start = settings.get("start");
        validate(start, scenes);
        return new Scenario(settings.get("title"), start, scenes);
    }

    /**
     * Читает строки вида ключ=текст и отклоняет повторяющиеся ключи.
     * @param file файл данных
     * @return пары в порядке строк
     * @throws IOException если файл не читается
     * @throws ScenarioException при нарушении формата
     */
    private Map<String, String> readPairs(Path file) throws IOException, ScenarioException {
        var result = new LinkedHashMap<String, String>();
        var lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 0; i < lines.size(); i++) {
            String line = clean(lines.get(i), i);
            if (ignored(line)) continue;
            String[] parts = line.split("=", 2);
            if (parts.length != 2 || !identifier(parts[0].strip()) || parts[1].isBlank()) {
                throw badLine(file, i, "ожидается идентификатор=текст");
            }
            if (result.putIfAbsent(parts[0].strip(), parts[1].strip()) != null) {
                throw badLine(file, i, "повторяющийся идентификатор " + parts[0].strip());
            }
        }
        return result;
    }

    /**
     * Читает переходы и проверяет, что обе сцены существуют.
     * @param file файл переходов
     * @param known идентификаторы известных сцен
     * @return варианты выбора по исходным сценам
     * @throws IOException если файл не читается
     * @throws ScenarioException при нарушении формата
     */
    private Map<String, List<Choice>> readChoices(Path file, Set<String> known)
            throws IOException, ScenarioException {
        Map<String, List<Choice>> result = new LinkedHashMap<>();
        var lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 0; i < lines.size(); i++) {
            String line = clean(lines.get(i), i);
            if (ignored(line)) continue;
            String[] fields = line.split("\\|", -1);
            if (fields.length != 3 || fields[1].isBlank()) {
                throw badLine(file, i, "ожидается откуда|действие|куда");
            }
            String from = fields[0].strip();
            String to = fields[2].strip();
            if (!known.contains(from) || !known.contains(to)) {
                throw badLine(file, i, "неизвестная сцена в переходе " + from + " → " + to);
            }
            result.computeIfAbsent(from, key -> new ArrayList<>())
                    .add(new Choice(fields[1].strip(), to));
        }
        return result;
    }

    /**
     * Проверяет начальную сцену, достижимость сцен и наличие путей к финалу.
     * @param start идентификатор начальной сцены
     * @param scenes сцены по идентификатору
     * @throws ScenarioException при нарушении структуры графа
     */
    private void validate(String start, Map<String, Scene> scenes) throws ScenarioException {
        if (!scenes.containsKey(start)) {
            throw new ScenarioException("Начальная сцена отсутствует: " + start);
        }
        Set<String> reachable = reachableFrom(start, scenes);
        if (reachable.size() != scenes.size()) {
            var orphan = scenes.keySet().stream().filter(id -> !reachable.contains(id)).findFirst().orElseThrow();
            throw new ScenarioException("Недостижимая сцена: " + orphan);
        }
        validatePathsToEnd(scenes);
    }

    /**
     * Обходит граф от концовок по обратным переходам.
     * @param scenes сцены по идентификатору
     * @throws ScenarioException если из какой-либо сцены финал недоступен
     */
    private void validatePathsToEnd(Map<String, Scene> scenes) throws ScenarioException {
        var reverse = new LinkedHashMap<String, List<String>>();
        var queue = new ArrayDeque<String>();
        for (var entry : scenes.entrySet()) {
            if (entry.getValue().choices().isEmpty()) queue.add(entry.getKey());
            for (var action : entry.getValue().choices()) {
                reverse.computeIfAbsent(action.target(), key -> new ArrayList<>()).add(entry.getKey());
            }
        }
        Set<String> exits = new HashSet<>();
        while (!queue.isEmpty()) {
            String id = queue.remove();
            if (exits.add(id)) queue.addAll(reverse.getOrDefault(id, List.of()));
        }
        if (exits.size() != scenes.size()) {
            throw new ScenarioException("Из одной или нескольких сцен нет пути к финалу");
        }
    }

    /**
     * Находит все сцены, до которых можно дойти из начальной.
     * @param start начальная сцена
     * @param scenes сцены по идентификатору
     * @return множество достижимых сцен
     */
    private Set<String> reachableFrom(String start, Map<String, Scene> scenes) {
        Set<String> visited = new HashSet<>();
        var queue = new ArrayDeque<String>();
        queue.add(start);
        while (!queue.isEmpty()) {
            String id = queue.remove();
            if (!visited.add(id)) continue;
            for (var action : scenes.get(id).choices()) queue.add(action.target());
        }
        return visited;
    }

    /**
     * Убирает внешние пробелы и маркер UTF-8 из первой строки.
     * @param line строка файла
     * @param index индекс строки
     * @return очищенная строка
     */
    private String clean(String line, int index) {
        return (index == 0 && line.startsWith("\uFEFF") ? line.substring(1) : line).strip();
    }

    /**
     * Проверяет, можно ли пропустить строку.
     * @param line очищенная строка
     * @return следует ли пропустить строку
     */
    private boolean ignored(String line) {
        return line.isEmpty() || line.startsWith("#");
    }

    /**
     * Проверяет, из каких символов состоит идентификатор.
     * @param value проверяемое значение
     * @return соответствует ли значение формату
     */
    private boolean identifier(String value) {
        return value.matches("[A-Za-z0-9_-]+");
    }

    /**
     * Создаёт сообщение об ошибке с именем файла и номером строки.
     * @param file файл данных
     * @param index индекс строки
     * @param detail причина ошибки
     * @return исключение с диагностикой
     */
    private ScenarioException badLine(Path file, int index, String detail) {
        return new ScenarioException(file.getFileName() + ", строка " + (index + 1) + ": " + detail);
    }
}
