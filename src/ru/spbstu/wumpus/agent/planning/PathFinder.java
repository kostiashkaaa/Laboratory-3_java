package ru.spbstu.wumpus.agent.planning;

import ru.spbstu.wumpus.model.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Поиск пути A* по клеткам, которые разрешает предикат passable
 * (агент передаёт сюда «база знаний считает клетку безопасной»).
 * Эвристика — манхэттенское расстояние (допустимая для сетки с ходами по 4 направлениям).
 */
public final class PathFinder {

    private PathFinder() { }

    /**
     * @return путь без стартовой клетки, включая цель; пустой список, если start == goal;
     *         Optional.empty(), если пути по проходимым клеткам нет
     */
    public static Optional<List<Position>> findPath(Position start, Position goal, int size,
                                                    Predicate<Position> passable) {
        if (start.equals(goal)) {
            return Optional.of(List.of());
        }
        if (!passable.test(goal)) {
            return Optional.empty();
        }
        PriorityQueue<Node> open = new PriorityQueue<>(
                Comparator.comparingInt(Node::f).thenComparingInt(Node::h));
        Map<Position, Integer> bestG = new HashMap<>();
        Map<Position, Position> parent = new HashMap<>();

        open.add(new Node(start, 0, start.manhattan(goal)));
        bestG.put(start, 0);

        while (!open.isEmpty()) {
            Node current = open.poll();
            if (current.g() > bestG.getOrDefault(current.pos(), Integer.MAX_VALUE)) {
                continue; // устаревшая запись в очереди
            }
            if (current.pos().equals(goal)) {
                return Optional.of(reconstruct(parent, start, goal));
            }
            for (Position next : current.pos().neighbors(size)) {
                if (!passable.test(next)) {
                    continue;
                }
                int g = current.g() + 1;
                if (g < bestG.getOrDefault(next, Integer.MAX_VALUE)) {
                    bestG.put(next, g);
                    parent.put(next, current.pos());
                    open.add(new Node(next, g, next.manhattan(goal)));
                }
            }
        }
        return Optional.empty();
    }

    private static List<Position> reconstruct(Map<Position, Position> parent, Position start, Position goal) {
        List<Position> path = new ArrayList<>();
        for (Position p = goal; !p.equals(start); p = parent.get(p)) {
            path.add(p);
        }
        Collections.reverse(path);
        return path;
    }

    private record Node(Position pos, int g, int h) {
        int f() {
            return g + h;
        }
    }
}
