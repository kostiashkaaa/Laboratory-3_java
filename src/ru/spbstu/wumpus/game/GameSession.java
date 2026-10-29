package ru.spbstu.wumpus.game;

import ru.spbstu.wumpus.agent.AgentSettings;
import ru.spbstu.wumpus.agent.KnowledgeBasedAgent;
import ru.spbstu.wumpus.model.Action;
import ru.spbstu.wumpus.model.Direction;
import ru.spbstu.wumpus.model.GameStatus;
import ru.spbstu.wumpus.model.Percept;
import ru.spbstu.wumpus.model.Position;
import ru.spbstu.wumpus.world.World;

import java.util.ArrayList;
import java.util.List;

/** Связывает среду и агента: передаёт восприятие агенту, а его действие — среде. */
public final class GameSession {

    private final World world;
    private final KnowledgeBasedAgent agent;
    private final List<StepRecord> history = new ArrayList<>();
    private final int stepLimit;
    private Percept percept;

    public GameSession(World world) {
        this(world, AgentSettings.cautious());
    }

    public GameSession(World world, AgentSettings settings) {
        this.world = world;
        this.agent = new KnowledgeBasedAgent(world.size(), settings);
        this.stepLimit = world.size() * world.size() * 20;
        this.percept = world.perceive();
    }

    public boolean isFinished() {
        return status().isFinished();
    }

    public GameStatus status() {
        if (!world.status().isFinished() && history.size() >= stepLimit) {
            return GameStatus.STEP_LIMIT;
        }
        return world.status();
    }

    public StepRecord step() {
        if (isFinished()) {
            throw new IllegalStateException("Игра завершена: " + status().title());
        }
        Position position = agent.position();
        Direction direction = agent.direction();
        Percept observed = percept;

        Action action = agent.nextAction(observed);
        percept = world.execute(action);

        StepRecord record = new StepRecord(history.size() + 1, position, direction, observed,
                agent.lastConclusions(), agent.lastDecision(), action, status(), world.score());
        history.add(record);
        return record;
    }

    public void runToEnd() {
        while (!isFinished()) {
            step();
        }
    }

    public World world() {
        return world;
    }

    public KnowledgeBasedAgent agent() {
        return agent;
    }

    public List<StepRecord> history() {
        return List.copyOf(history);
    }

    /** Восприятие, которое агент получит на следующем шаге. */
    public Percept currentPercept() {
        return percept;
    }
}
