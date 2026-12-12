package quest;

/** Ошибка формата или логики пользовательского сценария. */
public final class ScenarioException extends Exception {
    /** Создаёт ошибку с указанием причины.
     * @param message причина отклонения сценария
     */
    public ScenarioException(String message) {
        super(message);
    }
}
