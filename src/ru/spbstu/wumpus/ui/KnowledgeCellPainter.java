package ru.spbstu.wumpus.ui;

import ru.spbstu.wumpus.agent.KnowledgeBasedAgent;
import ru.spbstu.wumpus.agent.knowledge.KnowledgeBase;
import ru.spbstu.wumpus.agent.knowledge.RiskEstimator;
import ru.spbstu.wumpus.agent.knowledge.Truth;
import ru.spbstu.wumpus.model.Position;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** Представление агента: только то, что записано в его базе знаний. */
public final class KnowledgeCellPainter implements CellPainter {

    static final Color UNKNOWN = Color.WHITE;
    static final Color SAFE = new Color(0xD5F5E3);
    static final Color VISITED = new Color(0xBFC9CA);
    static final Color POSSIBLE_DANGER = new Color(0xFCF3CF);
    static final Color PIT = new Color(0x2C3E50);
    static final Color WUMPUS = new Color(0xF5B7B1);
    static final Color AGENT = new Color(0xC0392B);

    private final KnowledgeBasedAgent agent;
    private RiskEstimator risk;

    public KnowledgeCellPainter(KnowledgeBasedAgent agent) {
        this.agent = agent;
    }

    @Override
    public void beforePaint() {
        risk = new RiskEstimator(agent.knowledgeBase(), agent.settings().pitPrior());
    }

    @Override
    public void paint(Graphics2D g, Position p, Rectangle r) {
        KnowledgeBase kb = agent.knowledgeBase();
        Color background = UNKNOWN;
        Color text = Color.BLACK;
        if (kb.cell(p).pit() == Truth.YES) {
            background = PIT;
            text = Color.WHITE;
        } else if (kb.cell(p).wumpus() == Truth.YES && !kb.isWumpusDead()) {
            background = WUMPUS;
        } else if (kb.isVisited(p)) {
            background = VISITED;
        } else if (kb.isSafe(p)) {
            background = SAFE;
        } else if (kb.isPitPossible(p) || kb.isWumpusPossible(p)) {
            background = POSSIBLE_DANGER;
        }
        g.setColor(background);
        g.fill(r);

        List<String> lines = new ArrayList<>();
        if (p.equals(agent.position())) {
            lines.add("A " + agent.direction().arrow());
        }
        List<String> marks = kb.marks(p);
        for (int i = 0; i < marks.size(); i += 3) {
            lines.add(String.join(" ", marks.subList(i, Math.min(i + 3, marks.size()))));
        }
        if (risk != null && isRiskCandidate(kb, p)) {
            lines.add(Math.round(risk.risk(p) * 100) + "%");
        }
        Font base = g.getFont();
        g.setFont(base.deriveFont(Font.BOLD));
        GridPanel.drawLines(g, r, lines, p.equals(agent.position()) ? AGENT : text);
        g.setFont(base);
    }

    /** Недоказанная клетка рядом с посещённой — туда агент может шагнуть с риском. */
    private static boolean isRiskCandidate(KnowledgeBase kb, Position p) {
        if (kb.isVisited(p) || kb.isSafe(p) || kb.cell(p).pit() == Truth.YES
                || (kb.cell(p).wumpus() == Truth.YES && !kb.isWumpusDead())) {
            return false;
        }
        return p.neighbors(kb.size()).stream().anyMatch(kb::isVisited);
    }
}
