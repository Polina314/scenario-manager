package quest;

import java.nio.file.Path;
import java.util.ArrayList;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Окно со списком историй и кнопками выбора. */
public final class QuestWindow extends Application {
    /** Журнал оконного режима. */
    private static final Logger LOGGER = LogManager.getLogger(QuestWindow.class);
    /** Список историй загружается через этот каталог. */
    private final ScenarioCatalog catalog = new ScenarioCatalog();
    /** Область для меню и текста сцены. */
    private final VBox content = new VBox(12);

    /** Создаёт интерфейс для запуска через JavaFX. */
    public QuestWindow() {}

    /**
     * Передаёт запуск среде JavaFX.
     * @param args параметры запуска
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Настраивает окно и показывает меню.
     * @param stage основное окно JavaFX
     */
    @Override
    public void start(Stage stage) {
        content.setPadding(new Insets(20));
        var scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        stage.setTitle("Менеджер сценариев");
        stage.setScene(new javafx.scene.Scene(scroll, 680, 460));
        showMenu();
        stage.show();
    }

    /** Заново читает список историй и показывает ошибки загрузки. */
    private void showMenu() {
        var warnings = new ArrayList<String>();
        var scenarios = catalog.load(Path.of("scenarios"), warnings::add);
        content.getChildren().setAll(text("Доступные сценарии"));
        for (var warning : warnings) content.getChildren().add(text(warning));
        for (var scenario : scenarios) {
            content.getChildren().add(button(scenario.title(), () -> startScenario(scenario)));
        }
        content.getChildren().add(button("Обновить список", this::showMenu));
    }

    /**
     * Начинает историю и показывает первую сцену.
     * @param scenario выбранная история
     */
    private void startScenario(Scenario scenario) {
        LOGGER.info("Начат сценарий: {}", scenario.title());
        showScene(scenario.title(), new QuestEngine(scenario));
    }

    /**
     * Показывает текст сцены и кнопки её действий.
     * @param title название сценария
     * @param engine текущее прохождение
     */
    private void showScene(String title, QuestEngine engine) {
        var scene = engine.current();
        content.getChildren().setAll(text(title), text(scene.text()));
        var choices = scene.choices();
        if (choices.isEmpty()) {
            LOGGER.info("Достигнут финал: {}", title);
            content.getChildren().add(text("Конец сценария"));
        }
        for (int index = 0; index < choices.size(); index++) {
            int number = index + 1;
            content.getChildren().add(button(choices.get(index).label(), () -> {
                if (engine.choose(number)) showScene(title, engine);
            }));
        }
        content.getChildren().add(button("В меню", this::showMenu));
    }

    /**
     * Создаёт подпись и разрешает перенос текста.
     * @param value отображаемый текст
     * @return подпись
     */
    private Label text(String value) {
        var label = new Label(value);
        label.setWrapText(true);
        return label;
    }

    /**
     * Создаёт кнопку и назначает действие при нажатии.
     * @param label название действия
     * @param action обработчик нажатия
     * @return кнопка
     */
    private Button button(String label, Runnable action) {
        var button = new Button(label);
        button.setWrapText(true);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> action.run());
        return button;
    }
}
