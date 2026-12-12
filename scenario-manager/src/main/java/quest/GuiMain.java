package quest;

/** Точка входа графического режима. */
public final class GuiMain {
    /** Закрывает создание экземпляров класса. */
    private GuiMain() {}

    /**
     * Запускает оконный интерфейс.
     * @param args параметры запуска
     */
    public static void main(String[] args) {
        QuestWindow.main(args);
    }
}
