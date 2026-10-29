package ru.spbstu.wumpus.agent;

import ru.spbstu.wumpus.model.Action;
import ru.spbstu.wumpus.model.Percept;

/** Агент: получает восприятие, возвращает действие. Среду напрямую не видит. */
public interface Agent {

    Action nextAction(Percept percept);
}
