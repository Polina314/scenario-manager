package quest;

import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Меню и прохождение историй в консоли. */
public final class Main {
    /** Каталог сценариев относительно рабочей папки. */
    private static final Path SCENARIOS = Path.of("scenarios");
    /** Журнал событий консольного прохождения. */
    private static final Logger LOGGER = LogManager.getLogger(Main.class);
    /** Список историй загружается через этот каталог. */
    private final ScenarioCatalog catalog = new ScenarioCatalog();

    /** Создаёт экземпляр консольного интерфейса. */
    private Main() {}

    /** Запускает консольный режим.
     * @param args аргументы командной строки, не используются
     */
    public static void main(String[] args) {
        try (var input = new Scanner(System.in)) {
            new Main().run(input);
        }
    }

    /** Показывает меню и повторно загружает сценарии после прохождения.
     * @param input ввод из консоли
     */
    private void run(Scanner input) {
        System.out.println("Менеджер сценариев");
        while (true) {
            var available = catalog.load(SCENARIOS, System.out::println);
            if (available.isEmpty()) return;
            System.out.println("\nДоступные сценарии");
            var titles = available.stream().map(Scenario::title).toList();
            printItems(titles);
            Integer selected = readNumber(input, titles.size(), "Выбор сценария (0 — выход): ");
            if (selected == null || selected == 0) return;
            play(input, available.get(selected - 1));
        }
    }

    /** Показывает сцены выбранной истории и принимает номера действий.
     * @param input ввод из консоли
     * @param scenario проверенный сценарий
     */
    private void play(Scanner input, Scenario scenario) {
        LOGGER.info("Начат сценарий: {}", scenario.title());
        var engine = new QuestEngine(scenario);
        while (true) {
            var scene = engine.current();
            System.out.println("\n" + scene.text());
            if (scene.choices().isEmpty()) {
                LOGGER.info("Достигнут финал: {}", scenario.title());
                System.out.println("Конец сценария");
                return;
            }
            var labels = scene.choices().stream().map(Choice::label).toList();
            printItems(labels);
            Integer choice = readNumber(input, labels.size(), "Действие (0 — в меню): ");
            if (choice == null || choice == 0) return;
            engine.choose(choice);
        }
    }

    /** Печатает пронумерованные пункты меню.
     * @param items подписи пунктов
     */
    private void printItems(List<String> items) {
        for (int i = 0; i < items.size(); i++) {
            System.out.println((i + 1) + ". " + items.get(i));
        }
    }

    /** Запрашивает число повторно при ошибочном вводе.
     * @param input ввод из консоли
     * @param max наибольший допустимый номер
     * @param prompt текст приглашения к вводу
     * @return допустимый выбор или null в конце ввода
     */
    private Integer readNumber(Scanner input, int max, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!input.hasNextLine()) {
                System.out.println();
                return null;
            }
            Integer number = parseNumber(input.nextLine());
            if (number != null && number >= 0 && number <= max) return number;
            System.out.println("Введите целое число от 0 до " + max + ".");
        }
    }

    /** Преобразует строку в целое число.
     * @param text пользовательский ввод
     * @return целое число или null при неверном формате
     */
    private Integer parseNumber(String text) {
        try {
            return Integer.parseInt(text.strip());
        } catch (NumberFormatException error) {
            return null;
        }
    }
}
