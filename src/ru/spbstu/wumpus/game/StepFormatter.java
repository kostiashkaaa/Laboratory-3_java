package ru.spbstu.wumpus.game;

import ru.spbstu.wumpus.agent.knowledge.KnowledgeBase;
import ru.spbstu.wumpus.model.Direction;
import ru.spbstu.wumpus.model.Position;
import ru.spbstu.wumpus.world.World;

/** Текстовое представление шагов и карт — общее для консоли и журнала в GUI. */
public final class StepFormatter {

    private static final int CELL_WIDTH = 11;

    private StepFormatter() { }

    public static String format(StepRecord r) {
        StringBuilder sb = new StringBuilder();
        sb.append("Step ").append(r.number()).append(" — агент в ").append(r.position())
                .append(", смотрит ").append(r.direction().arrow()).append('\n');
        sb.append("  Измерение (Stench, Breeze, Glitter, Bump, Scream): ").append(r.percept()).append('\n');
        sb.append("  Логический вывод:\n");
        for (String c : r.conclusions()) {
            sb.append("    • ").append(c).append('\n');
        }
        sb.append("  Решение: ").append(r.decision()).append('\n');
        sb.append("  Действие: ").append(r.action().title())
                .append("   | очки: ").append(r.scoreAfter());
        if (r.statusAfter().isFinished()) {
            sb.append("\n  ИТОГ: ").append(r.statusAfter().title());
        }
        return sb.append('\n').toString();
    }

    /** Представление агента: что он знает о каждой клетке (A — агент). */
    public static String knowledgeMap(KnowledgeBase kb, Position agent, Direction direction) {
        int n = kb.size();
        StringBuilder sb = new StringBuilder();
        String border = border(n);
        sb.append(border);
        for (int y = n - 1; y >= 0; y--) {
            sb.append('|');
            for (int x = 0; x < n; x++) {
                Position p = new Position(x, y);
                String text = String.join(" ", kb.marks(p));
                if (p.equals(agent)) {
                    text = "A" + direction.arrow() + (text.isEmpty() ? "" : " " + text);
                }
                sb.append(pad(text)).append('|');
            }
            sb.append(' ').append(y + 1).append('\n').append(border);
        }
        return sb.append(axis(n)).toString();
    }

    /** Истинная карта мира (для отладки и сравнения с представлением агента). */
    public static String worldMap(World world) {
        int n = world.size();
        StringBuilder sb = new StringBuilder();
        String border = border(n);
        sb.append(border);
        for (int y = n - 1; y >= 0; y--) {
            sb.append('|');
            for (int x = 0; x < n; x++) {
                Position p = new Position(x, y);
                StringBuilder t = new StringBuilder();
                if (p.equals(world.hunterPosition())) {
                    t.append('H').append(world.hunterDirection().arrow()).append(' ');
                }
                if (world.hasPit(p)) {
                    t.append("PIT ");
                }
                if (p.equals(world.wumpus())) {
                    t.append(world.isWumpusAlive() ? "W " : "W† ");
                }
                if (p.equals(world.gold())) {
                    t.append("GOLD");
                }
                sb.append(pad(t.toString().trim())).append('|');
            }
            sb.append(' ').append(y + 1).append('\n').append(border);
        }
        return sb.append(axis(n)).toString();
    }

    private static String border(int n) {
        return "+" + ("-".repeat(CELL_WIDTH) + "+").repeat(n) + '\n';
    }

    private static String axis(int n) {
        StringBuilder sb = new StringBuilder(" ");
        for (int x = 1; x <= n; x++) {
            sb.append(pad(String.valueOf(x))).append(' ');
        }
        return sb.append('\n').toString();
    }

    private static String pad(String text) {
        if (text.length() >= CELL_WIDTH) {
            return text.substring(0, CELL_WIDTH);
        }
        int left = (CELL_WIDTH - text.length()) / 2;
        return " ".repeat(left) + text + " ".repeat(CELL_WIDTH - text.length() - left);
    }
}
