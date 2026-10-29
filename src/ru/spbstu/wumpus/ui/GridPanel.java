package ru.spbstu.wumpus.ui;

import ru.spbstu.wumpus.model.Position;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;

/** Сетка N×N; [1,1] — левый нижний угол, как в книге. */
public final class GridPanel extends JPanel {

    private static final int MARGIN = 24;

    private int size = 4;
    private CellPainter painter;
    private String placeholder;

    public GridPanel(String title) {
        setBorder(BorderFactory.createTitledBorder(title));
        setPreferredSize(new Dimension(460, 460));
        setBackground(Color.WHITE);
    }

    public void setModel(int size, CellPainter painter) {
        this.size = size;
        this.painter = painter;
        repaint();
    }

    /** Текст вместо сетки (например, «мир скрыт»). null — показывать сетку. */
    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Rectangle area = new Rectangle(getInsets().left + MARGIN, getInsets().top + 4,
                getWidth() - getInsets().left - getInsets().right - MARGIN - 8,
                getHeight() - getInsets().top - getInsets().bottom - MARGIN - 4);
        if (placeholder != null || painter == null) {
            g.setColor(Color.GRAY);
            drawLines(g, area, List.of(placeholder == null ? "" : placeholder), Color.GRAY);
            g.dispose();
            return;
        }

        int cell = Math.max(10, Math.min(area.width, area.height) / size);
        int originX = area.x;
        int originY = area.y;
        g.setFont(getFont().deriveFont(Font.PLAIN, Math.max(9f, cell / 7f)));
        painter.beforePaint();

        for (int row = 0; row < size; row++) {
            int y = size - 1 - row;
            for (int x = 0; x < size; x++) {
                Rectangle r = new Rectangle(originX + x * cell, originY + row * cell, cell, cell);
                Graphics2D cg = (Graphics2D) g.create();
                cg.clip(r);
                painter.paint(cg, new Position(x, y), r);
                cg.dispose();
                g.setColor(new Color(0x34495E));
                g.setStroke(new BasicStroke(2f));
                g.drawRect(r.x, r.y, r.width, r.height);
            }
        }
        g.setColor(Color.DARK_GRAY);
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < size; i++) {
            String label = String.valueOf(i + 1);
            g.drawString(label, originX + i * cell + cell / 2 - fm.stringWidth(label) / 2,
                    originY + size * cell + fm.getAscent() + 2);
            g.drawString(label, originX - fm.stringWidth(label) - 6,
                    originY + (size - 1 - i) * cell + cell / 2 + fm.getAscent() / 2);
        }
        g.dispose();
    }

    /** Рисует строки текста по центру прямоугольника. */
    public static void drawLines(Graphics2D g, Rectangle r, List<String> lines, Color color) {
        if (lines.isEmpty()) {
            return;
        }
        FontMetrics fm = g.getFontMetrics();
        int lineHeight = fm.getHeight();
        int y = r.y + (r.height - lineHeight * lines.size()) / 2 + fm.getAscent();
        g.setColor(color);
        for (String line : lines) {
            g.drawString(line, r.x + (r.width - fm.stringWidth(line)) / 2, y);
            y += lineHeight;
        }
    }
}
