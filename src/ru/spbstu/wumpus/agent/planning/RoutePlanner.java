package ru.spbstu.wumpus.agent.planning;

import ru.spbstu.wumpus.model.Action;
import ru.spbstu.wumpus.model.Direction;
import ru.spbstu.wumpus.model.Position;

import java.util.ArrayList;
import java.util.List;

/** Превращает путь по клеткам в последовательность действий охотника (повороты + шаги вперёд). */
public final class RoutePlanner {

    private RoutePlanner() { }

    public static List<Action> toActions(Position from, Direction facing, List<Position> path) {
        List<Action> actions = new ArrayList<>();
        Position current = from;
        Direction direction = facing;
        for (Position next : path) {
            Direction need = current.directionTo(next);
            if (need == null || current.manhattan(next) != 1) {
                throw new IllegalArgumentException("Путь должен состоять из соседних клеток: " + current + " -> " + next);
            }
            actions.addAll(turns(direction, need));
            actions.add(Action.FORWARD);
            direction = need;
            current = next;
        }
        return actions;
    }

    /** Направление взгляда после прохождения пути. */
    public static Direction facingAfter(Position from, Direction facing, List<Position> path) {
        Direction direction = facing;
        Position current = from;
        for (Position next : path) {
            direction = current.directionTo(next);
            current = next;
        }
        return direction;
    }

    /** Минимальная последовательность поворотов (каждый на 90°). */
    public static List<Action> turns(Direction from, Direction to) {
        if (from == to) {
            return List.of();
        }
        if (from.right() == to) {
            return List.of(Action.TURN_RIGHT);
        }
        if (from.left() == to) {
            return List.of(Action.TURN_LEFT);
        }
        return List.of(Action.TURN_RIGHT, Action.TURN_RIGHT);
    }
}
