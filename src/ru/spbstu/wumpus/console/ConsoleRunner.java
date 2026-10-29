package ru.spbstu.wumpus.console;

import ru.spbstu.wumpus.agent.AgentSettings;
import ru.spbstu.wumpus.game.GameSession;
import ru.spbstu.wumpus.game.StepFormatter;
import ru.spbstu.wumpus.game.StepRecord;
import ru.spbstu.wumpus.world.World;

import java.io.PrintStream;

/** Текстовый режим: печатает представление агента на каждом шаге, как на слайдах. */
public final class ConsoleRunner {

    private final PrintStream out;

    public ConsoleRunner(PrintStream out) {
        this.out = out;
    }

    public void run(World world, AgentSettings settings) {
        GameSession session = new GameSession(world, settings);
        out.println("=== Мир Вампуса " + world.size() + "×" + world.size()
                + ", ям: " + world.pits().size()
                + ", допустимый риск: " + Math.round(settings.maxRisk() * 100) + "% ===");
        out.println("Истинная карта (агент её не видит):");
        out.println(StepFormatter.worldMap(world));

        while (!session.isFinished()) {
            StepRecord record = session.step();
            out.println(StepFormatter.format(record));
            out.println("Представление агента:");
            out.println(StepFormatter.knowledgeMap(session.agent().knowledgeBase(),
                    session.agent().position(), session.agent().direction()));
        }
        out.println("=== " + session.status().title() + ". Очки: " + world.score()
                + ", действий: " + world.actionCount() + " ===");
    }
}
