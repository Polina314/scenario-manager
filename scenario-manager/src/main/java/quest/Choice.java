package quest;

/** Подпись действия и идентификатор сцены назначения.
 * @param label отображаемый текст
 * @param target идентификатор назначения
 */
public record Choice(String label, String target) {}
