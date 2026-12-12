package quest;

import java.util.Map;

/** Название истории, начальная сцена и сцены по идентификаторам.
 * @param title название сценария
 * @param start начальная сцена
 * @param scenes сцены по идентификатору
 */
public record Scenario(String title, String start, Map<String, Scene> scenes) {
    /** Сохраняет неизменяемую копию карты сцен.
     * @param title отображаемое название
     * @param start идентификатор начальной сцены
     * @param scenes сцены по идентификатору
     */
    public Scenario {
        scenes = Map.copyOf(scenes);
    }
}
