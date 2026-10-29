package ru.spbstu.wumpus.agent.knowledge;

/**
 * Всё, что агент знает об одной комнате.
 * Наблюдения (breeze/stench/glitter) — это факты из датчиков; pit/wumpus — выведенные знания.
 * Изменять состояние может только {@link KnowledgeBase}.
 */
public final class CellKnowledge {

    boolean visited;
    /** null — в клетке ещё не измеряли. */
    Boolean breeze;
    Boolean stench;
    Boolean glitter;
    Truth pit = Truth.UNKNOWN;
    Truth wumpus = Truth.UNKNOWN;

    public boolean visited() {
        return visited;
    }

    public Boolean breeze() {
        return breeze;
    }

    public Boolean stench() {
        return stench;
    }

    public Boolean glitter() {
        return glitter;
    }

    public Truth pit() {
        return pit;
    }

    public Truth wumpus() {
        return wumpus;
    }
}
