package ru.spbstu.wumpus.ui;

import ru.spbstu.wumpus.model.Position;

import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Стратегия отрисовки одной клетки — позволяет одной сетке показывать и знания агента, и истинный мир. */
@FunctionalInterface
public interface CellPainter {

    void paint(Graphics2D g, Position position, Rectangle bounds);

    /** Вызывается один раз перед отрисовкой всей сетки (для подготовки общих вычислений). */
    default void beforePaint() {
    }
}
