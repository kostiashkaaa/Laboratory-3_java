package ru.spbstu.wumpus.model;

/** Направление взгляда охотника. Порядок важен: поворот направо = следующий элемент. */
public enum Direction {
    NORTH(0, 1, "↑"),
    EAST(1, 0, "→"),
    SOUTH(0, -1, "↓"),
    WEST(-1, 0, "←");

    private final int dx;
    private final int dy;
    private final String arrow;

    Direction(int dx, int dy, String arrow) {
        this.dx = dx;
        this.dy = dy;
        this.arrow = arrow;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    public String arrow() {
        return arrow;
    }

    public Direction left() {
        return values()[(ordinal() + 3) % 4];
    }

    public Direction right() {
        return values()[(ordinal() + 1) % 4];
    }
}
