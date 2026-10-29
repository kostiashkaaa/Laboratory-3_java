package ru.spbstu.wumpus.agent;

/**
 * Настройки поведения агента.
 *
 * @param maxRisk  допустимая вероятность гибели при шаге в недоказанную клетку (P?, W?, неизвестную), 0..1.
 *                 0 — только доказанно безопасные клетки; 1 — максимальный риск.
 *                 В доказанные P! / W! агент не входит никогда.
 * @param pitPrior априорная вероятность ямы в клетке — агент знает правила, в том числе долю ям
 */
public record AgentSettings(double maxRisk, double pitPrior) {

    /** Доля ям по книге: в каждой клетке, кроме стартовой, яма с вероятностью 0.2. */
    public static final double DEFAULT_PIT_PRIOR = 0.2;

    public AgentSettings {
        if (maxRisk < 0 || maxRisk > 1) {
            throw new IllegalArgumentException("Допустимый риск должен быть от 0 до 1");
        }
    }

    /** Осторожный агент: ходит только по доказанно безопасным клеткам. */
    public static AgentSettings cautious() {
        return new AgentSettings(0, DEFAULT_PIT_PRIOR);
    }

    public boolean allowRisk() {
        return maxRisk > 0;
    }

    public AgentSettings withMaxRisk(double value) {
        return new AgentSettings(value, pitPrior);
    }
}
