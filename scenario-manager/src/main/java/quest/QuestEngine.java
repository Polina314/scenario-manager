package quest;

/** Хранит текущую сцену и выполняет переходы. */
public final class QuestEngine {
    /** Сценарий текущего прохождения. */
    private final Scenario scenario;
    /** Идентификатор текущей сцены. */
    private String currentId;

    /** Начинает прохождение с начальной сцены.
     * @param scenario проверенный сценарий
     */
    public QuestEngine(Scenario scenario) {
        this.scenario = scenario;
        currentId = scenario.start();
    }

    /** Находит сцену по текущему идентификатору.
     * @return текст сцены и её действия
     */
    public Scene current() {
        return scenario.scenes().get(currentId);
    }

    /** Переходит к сцене выбранного действия.
     * @param number номер действия, начиная с единицы
     * @return true, если переход выполнен
     */
    public boolean choose(int number) {
        var choices = current().choices();
        if (number < 1 || number > choices.size()) return false;
        currentId = choices.get(number - 1).target();
        return true;
    }
}
