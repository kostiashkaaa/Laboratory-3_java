package ru.spbstu.wumpus.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Координаты комнаты. Внутри программы 0-based, (0,0) — левый нижний угол (стартовая клетка).
 * В toString() выводится в нотации книги Рассела–Норвига: [x,y], начиная с 1.
 */
public record Position(int x, int y) {

    public static final Position START = new Position(0, 0);

    public Position step(Direction direction) {
        return new Position(x + direction.dx(), y + direction.dy());
    }

    public boolean inBounds(int size) {
        return x >= 0 && y >= 0 && x < size && y < size;
    }

    /** Соседи по стороне (не по диагонали) в пределах поля. */
    public List<Position> neighbors(int size) {
        List<Position> result = new ArrayList<>(4);
        for (Direction d : Direction.values()) {
            Position p = step(d);
            if (p.inBounds(size)) {
                result.add(p);
            }
        }
        return result;
    }

    public int manhattan(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    /** Направление на клетку other, если она на одной прямой с этой; иначе null. */
    public Direction directionTo(Position other) {
        if (equals(other)) {
            return null;
        }
        if (x == other.x) {
            return other.y > y ? Direction.NORTH : Direction.SOUTH;
        }
        if (y == other.y) {
            return other.x > x ? Direction.EAST : Direction.WEST;
        }
        return null;
    }

    @Override
    public String toString() {
        return "[" + (x + 1) + "," + (y + 1) + "]";
    }
}
