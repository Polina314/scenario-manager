package quest;

import java.util.List;

/** Текст сцены и список действий в порядке показа.
 * @param text текст сцены
 * @param choices допустимые действия
 */
public record Scene(String text, List<Choice> choices) {
    /** Сохраняет неизменяемую копию списка действий.
     * @param text текст сцены
     * @param choices доступные действия
     */
    public Scene {
        choices = List.copyOf(choices);
    }
}
