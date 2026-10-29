package ru.spbstu.wumpus.ui;

import ru.spbstu.wumpus.agent.AgentSettings;
import ru.spbstu.wumpus.game.GameSession;
import ru.spbstu.wumpus.game.StepFormatter;
import ru.spbstu.wumpus.game.StepRecord;
import ru.spbstu.wumpus.world.World;
import ru.spbstu.wumpus.world.WorldConfig;
import ru.spbstu.wumpus.world.WorldGenerator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Random;

/** Главное окно: настройки мира, пошаговый/автоматический прогон, две карты и журнал рассуждений. */
public final class MainFrame extends JFrame {

    private final JSpinner sizeSpinner = new JSpinner(new SpinnerNumberModel(4, WorldConfig.MIN_SIZE, WorldConfig.MAX_SIZE, 1));
    private final JSpinner densitySpinner = new JSpinner(new SpinnerNumberModel(WorldConfig.DEFAULT_PIT_DENSITY, 0.0, 0.5, 0.05));
    private final JTextField seedField = new JTextField(8);
    private final JCheckBox showWorld = new JCheckBox("Показать мир", true);
    private final JSlider riskSlider = new JSlider(0, 100, 0);
    private final JLabel riskLabel = new JLabel();
    private final JButton randomSeedButton = new JButton("Случайный seed");
    private final JButton newGameButton = new JButton("Новая игра");
    private final JButton bookButton = new JButton("Пример из книги");
    private final JButton stepButton = new JButton("Шаг");
    private final JButton autoButton = new JButton("Авто ▶");
    private final JSlider speedSlider = new JSlider(50, 1500, 500);

    private final GridPanel knowledgePanel = new GridPanel("Представление агента (база знаний)");
    private final GridPanel worldPanel = new GridPanel("Истинный мир (агент его не видит)");
    private final JTextArea log = new JTextArea();
    private final JLabel statusLabel = new JLabel(" ");
    private final Timer timer;

    private GameSession session;

    public MainFrame() {
        super("Мир Вампуса — агент, основанный на знаниях");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        timer = new Timer(speedSlider.getValue(), e -> doStep());
        speedSlider.addChangeListener(e -> timer.setDelay(speedSlider.getValue()));

        newGameButton.addActionListener(e -> startRandomGame());
        randomSeedButton.setToolTipText("Сгенерировать случайный seed и начать игру с ним");
        randomSeedButton.addActionListener(e -> {
            seedField.setText(String.valueOf(new Random().nextLong()));
            startRandomGame();
        });
        seedField.setToolTipText("Пусто — каждый раз новый мир; число — один и тот же мир");
        bookButton.addActionListener(e -> startGame(WorldGenerator.bookExample(), "мир с рис. 7.2 (Рассел, Норвиг)",
                WorldConfig.DEFAULT_PIT_DENSITY));
        stepButton.addActionListener(e -> doStep());
        autoButton.addActionListener(e -> toggleAuto());
        showWorld.addActionListener(e -> worldPanel.setPlaceholder(showWorld.isSelected() ? null : "Мир скрыт"));
        riskSlider.setToolTipText("0% — только доказанно безопасные клетки; 100% — максимальный риск. "
                + "В доказанные P! / W! агент не входит никогда. Действует сразу.");
        riskSlider.setMajorTickSpacing(25);
        riskSlider.setPaintTicks(true);
        riskSlider.addChangeListener(e -> applyRisk());
        updateRiskLabel();

        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel maps = new JPanel(new GridLayout(1, 2, 8, 0));
        maps.add(knowledgePanel);
        maps.add(worldPanel);

        JPanel center = new JPanel(new BorderLayout());
        center.add(maps, BorderLayout.CENTER);
        center.add(legend(), BorderLayout.SOUTH);

        JScrollPane logScroll = new JScrollPane(log);
        logScroll.setBorder(BorderFactory.createTitledBorder("Журнал: измерения, выводы, решения"));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, center, logScroll);
        split.setResizeWeight(0.65);

        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        add(toolbar(), BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        setSize(1100, 900);
        setLocationRelativeTo(null);
        startRandomGame();
    }

    private JPanel toolbar() {
        JPanel world = new JPanel(new FlowLayout(FlowLayout.LEFT));
        world.add(new JLabel("N:"));
        world.add(sizeSpinner);
        world.add(new JLabel("Доля ям:"));
        world.add(densitySpinner);
        world.add(new JLabel("Seed:"));
        world.add(seedField);
        world.add(randomSeedButton);
        world.add(newGameButton);
        world.add(bookButton);
        world.add(showWorld);

        JPanel run = new JPanel(new FlowLayout(FlowLayout.LEFT));
        run.add(stepButton);
        run.add(autoButton);
        run.add(new JLabel("Задержка, мс:"));
        run.add(speedSlider);
        run.add(new JLabel("   Допустимый риск:"));
        run.add(riskSlider);
        run.add(riskLabel);

        JPanel bar = new JPanel(new GridLayout(2, 1));
        bar.add(world);
        bar.add(run);
        return bar;
    }

    private JLabel legend() {
        return new JLabel("<html>&nbsp;A — агент, V — посещена, OK — безопасна, B — ветерок, S — запах, G — блеск<br>"
                + "&nbsp;P? / P! — возможная / доказанная яма, W? / W! — возможный / доказанный Вампус, W† — убит, "
                + "NN% — вероятность гибели в клетке</html>");
    }

    private void startRandomGame() {
        long seed;
        try {
            String text = seedField.getText().trim();
            seed = text.isEmpty() ? new Random().nextLong() : Long.parseLong(text);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Seed должен быть целым числом", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        WorldConfig config = new WorldConfig((Integer) sizeSpinner.getValue(), (Double) densitySpinner.getValue(), seed);
        World world = WorldGenerator.generate(config);
        startGame(world, "N=" + config.size() + ", ям=" + world.pits().size() + ", seed=" + seed, config.pitDensity());
    }

    private AgentSettings agentSettings(double pitPrior) {
        return new AgentSettings(riskSlider.getValue() / 100.0, pitPrior);
    }

    /** Ползунок риска действует сразу, в том числе посреди игры. */
    private void applyRisk() {
        updateRiskLabel();
        if (session != null) {
            session.agent().setSettings(session.agent().settings().withMaxRisk(riskSlider.getValue() / 100.0));
            knowledgePanel.repaint();
        }
    }

    private void updateRiskLabel() {
        int value = riskSlider.getValue();
        riskLabel.setText(value + "%" + (value == 0 ? " (только безопасные)" : ""));
    }

    private void startGame(World world, String description, double pitPrior) {
        stopAuto();
        session = new GameSession(world, agentSettings(pitPrior));
        knowledgePanel.setModel(world.size(), new KnowledgeCellPainter(session.agent()));
        worldPanel.setModel(world.size(), new WorldCellPainter(world));
        log.setText("Новая игра: " + description + ", допустимый риск " + riskSlider.getValue() + "%\n\n");
        updateControls();
    }

    private void doStep() {
        if (session == null || session.isFinished()) {
            stopAuto();
            return;
        }
        StepRecord record = session.step();
        log.append(StepFormatter.format(record) + "\n");
        log.setCaretPosition(log.getDocument().getLength());
        if (session.isFinished()) {
            stopAuto();
        }
        updateControls();
    }

    private void toggleAuto() {
        if (timer.isRunning()) {
            stopAuto();
        } else if (session != null && !session.isFinished()) {
            timer.start();
            autoButton.setText("Пауза ⏸");
        }
    }

    private void stopAuto() {
        timer.stop();
        autoButton.setText("Авто ▶");
    }

    private void updateControls() {
        boolean finished = session.isFinished();
        stepButton.setEnabled(!finished);
        autoButton.setEnabled(!finished);
        World w = session.world();
        statusLabel.setText(session.status().title()
                + "   |   Очки: " + w.score()
                + "   |   Действий: " + w.actionCount()
                + "   |   Стрела: " + (session.agent().hasArrow() ? "есть" : "нет")
                + "   |   Золото: " + (session.agent().hasGold() ? "у агента" : "нет")
                + "   |   Следующее восприятие: " + session.currentPercept());
        knowledgePanel.repaint();
        worldPanel.repaint();
    }
}
