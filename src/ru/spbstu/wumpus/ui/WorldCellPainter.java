package ru.spbstu.wumpus.ui;

import ru.spbstu.wumpus.model.Position;
import ru.spbstu.wumpus.world.World;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** Истинное состояние пещеры — видит только пользователь, не агент. */
public final class WorldCellPainter implements CellPainter {

    private final World world;

    public WorldCellPainter(World world) {
        this.world = world;
    }

    @Override
    public void paint(Graphics2D g, Position p, Rectangle r) {
        boolean pit = world.hasPit(p);
        g.setColor(pit ? KnowledgeCellPainter.PIT : new Color(0xFDFEFE));
        g.fill(r);

        List<String> lines = new ArrayList<>();
        if (p.equals(world.hunterPosition())) {
            lines.add("H " + world.hunterDirection().arrow());
        }
        if (pit) {
            lines.add("ЯМА");
        }
        if (p.equals(world.wumpus())) {
            lines.add(world.isWumpusAlive() ? "WUMPUS" : "W † (мёртв)");
        }
        if (p.equals(world.gold())) {
            lines.add("ЗОЛОТО");
        }
        List<String> hints = new ArrayList<>();
        if (!pit && isNear(p, world.wumpus())) {
            hints.add("запах");
        }
        if (!pit && hasPitNeighbor(p)) {
            hints.add("ветерок");
        }
        if (!hints.isEmpty()) {
            lines.add(String.join(", ", hints));
        }

        Font base = g.getFont();
        g.setFont(base.deriveFont(Font.BOLD));
        Color color = pit ? Color.WHITE : p.equals(world.hunterPosition()) ? KnowledgeCellPainter.AGENT : Color.BLACK;
        GridPanel.drawLines(g, r, lines, color);
        g.setFont(base);
    }

    private static boolean isNear(Position p, Position target) {
        return target != null && p.manhattan(target) <= 1;
    }

    private boolean hasPitNeighbor(Position p) {
        for (Position n : p.neighbors(world.size())) {
            if (world.hasPit(n)) {
                return true;
            }
        }
        return false;
    }
}
