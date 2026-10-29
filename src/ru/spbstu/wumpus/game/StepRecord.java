package ru.spbstu.wumpus.game;

import ru.spbstu.wumpus.model.Action;
import ru.spbstu.wumpus.model.Direction;
import ru.spbstu.wumpus.model.GameStatus;
import ru.spbstu.wumpus.model.Percept;
import ru.spbstu.wumpus.model.Position;

import java.util.List;

/** Один шаг игры: измерение → логический вывод → решение → действие. */
public record StepRecord(
        int number,
        Position position,
        Direction direction,
        Percept percept,
        List<String> conclusions,
        String decision,
        Action action,
        GameStatus statusAfter,
        int scoreAfter) {
}
