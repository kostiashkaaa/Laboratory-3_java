package ru.spbstu.wumpus.agent;

import ru.spbstu.wumpus.agent.knowledge.KnowledgeBase;
import ru.spbstu.wumpus.agent.knowledge.RiskEstimator;
import ru.spbstu.wumpus.agent.knowledge.Truth;
import ru.spbstu.wumpus.agent.planning.PathFinder;
import ru.spbstu.wumpus.agent.planning.RoutePlanner;
import ru.spbstu.wumpus.model.Action;
import ru.spbstu.wumpus.model.Direction;
import ru.spbstu.wumpus.model.Percept;
import ru.spbstu.wumpus.model.Position;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Агент, основанный на знаниях (Knowledge-Based Agent).
 *
 * <p>Цикл: TELL(восприятие) → вывод в {@link KnowledgeBase} → ASK(что безопасно) → план → действие.
 * Агент знает правила, размер поля и свои координаты, но не знает конфигурацию среды.
 *
 * <p>Стратегия:
 * <ol>
 *   <li>Блеск — взять золото.</li>
 *   <li>Есть золото — вернуться по безопасным клеткам в [1,1] и выбраться.</li>
 *   <li>Идти в ближайшую безопасную непосещённую клетку (A* только по безопасным клеткам).</li>
 *   <li>Если таких нет, Вампус доказан (W!) и его смерть откроет новые клетки — встать на одну линию и выстрелить.</li>
 *   <li>Если разрешён риск — шагнуть в недоказанную клетку с наименьшей вероятностью гибели
 *       (не выше порога). В доказанные P! / W! агент не входит никогда.</li>
 *   <li>Иначе — вернуться без золота.</li>
 * </ol>
 */
public final class KnowledgeBasedAgent implements Agent {

    private final int size;
    private final KnowledgeBase kb;
    private AgentSettings settings;

    private Position position = Position.START;
    private Direction direction = Direction.EAST;
    private boolean hasArrow = true;
    private boolean hasGold;

    private final Deque<Action> plan = new ArrayDeque<>();
    private String planGoal = "";
    private Position positionBeforeMove;

    private List<String> lastConclusions = List.of();
    private String lastDecision = "";

    public KnowledgeBasedAgent(int size) {
        this(size, AgentSettings.cautious());
    }

    public KnowledgeBasedAgent(int size, AgentSettings settings) {
        this.size = size;
        this.settings = settings;
        this.kb = new KnowledgeBase(size);
    }

    @Override
    public Action nextAction(Percept percept) {
        if (percept.bump() && positionBeforeMove != null) {
            position = positionBeforeMove; // упёрлись в стену — шаг не состоялся
            plan.clear();
        }
        positionBeforeMove = null;

        lastConclusions = kb.tell(position, percept);
        Action action = decide(percept);
        apply(action);
        return action;
    }

    private Action decide(Percept percept) {
        if (percept.glitter() && !hasGold) {
            plan.clear();
            lastDecision = "Блеск в " + position + " — золото здесь, поднимаю";
            return Action.GRAB;
        }
        if (!plan.isEmpty()) {
            lastDecision = planGoal;
            return plan.poll();
        }
        if (hasGold) {
            return returnHome("Золото у меня — возвращаюсь к выходу " + Position.START);
        }

        Optional<List<Position>> explore = pathToNearestSafeUnvisited();
        if (explore.isPresent()) {
            List<Position> path = explore.get();
            return startPlan(RoutePlanner.toActions(position, direction, path),
                    "Иду в безопасную неисследованную клетку " + path.get(path.size() - 1)
                            + " (A*, путь " + path.size() + " кл.)");
        }

        Optional<Action> shot = planShot();
        if (shot.isPresent()) {
            return shot.get();
        }
        if (settings.allowRisk()) {
            Optional<Action> risky = planRiskyStep();
            if (risky.isPresent()) {
                return risky.get();
            }
        }
        return returnHome("Безопасных неисследованных клеток нет — возвращаюсь без золота");
    }

    private Action returnHome(String reason) {
        if (position.equals(Position.START)) {
            lastDecision = reason + ". Я в " + Position.START + " — выбираюсь";
            return Action.CLIMB;
        }
        List<Position> path = PathFinder.findPath(position, Position.START, size, kb::isSafe)
                .orElseThrow(() -> new IllegalStateException("Нет безопасного пути домой — нарушена логика базы знаний"));
        List<Action> actions = new ArrayList<>(RoutePlanner.toActions(position, direction, path));
        actions.add(Action.CLIMB);
        return startPlan(actions, reason);
    }

    private Optional<List<Position>> pathToNearestSafeUnvisited() {
        List<Position> best = null;
        for (Position target : kb.allCells()) {
            if (kb.isVisited(target) || !kb.isSafe(target)) {
                continue;
            }
            if (best != null && position.manhattan(target) >= best.size()) {
                continue; // короче манхэттенского расстояния путь быть не может
            }
            Optional<List<Position>> path = PathFinder.findPath(position, target, size, kb::isSafe);
            if (path.isPresent() && (best == null || path.get().size() < best.size())) {
                best = path.get();
            }
        }
        return Optional.ofNullable(best);
    }

    /** Стреляем только когда Вампус доказан и его смерть откроет новые безопасные клетки. */
    private Optional<Action> planShot() {
        Optional<Position> wumpus = kb.wumpusLocation();
        if (!hasArrow || kb.isWumpusDead() || wumpus.isEmpty() || !killWouldOpenNewCells()) {
            return Optional.empty();
        }
        Position target = wumpus.get();
        List<Position> bestPath = null;
        Direction shootDirection = null;
        for (Position from : kb.allCells()) {
            Direction toWumpus = from.directionTo(target);
            if (toWumpus == null || !kb.isSafe(from)) {
                continue;
            }
            Optional<List<Position>> path = PathFinder.findPath(position, from, size, kb::isSafe);
            if (path.isPresent() && (bestPath == null || path.get().size() < bestPath.size())) {
                bestPath = path.get();
                shootDirection = toWumpus;
            }
        }
        if (bestPath == null) {
            return Optional.empty();
        }
        List<Action> actions = new ArrayList<>(RoutePlanner.toActions(position, direction, bestPath));
        actions.addAll(RoutePlanner.turns(RoutePlanner.facingAfter(position, direction, bestPath), shootDirection));
        actions.add(Action.SHOOT);
        return Optional.of(startPlan(actions, "Вампус доказан в " + target + " — выхожу на линию огня и стреляю"));
    }

    /**
     * Безопасных клеток нет: оцениваем вероятность гибели в каждой недоказанной клетке на границе
     * исследованного и идём в наименее опасную, если риск не выше порога.
     */
    private Optional<Action> planRiskyStep() {
        RiskEstimator estimator = new RiskEstimator(kb, settings.pitPrior());
        Position best = null;
        List<Position> bestPath = null;
        double bestRisk = Double.MAX_VALUE;
        for (Position target : kb.allCells()) {
            if (kb.isVisited(target) || isProvenDanger(target) || !touchesVisited(target)) {
                continue;
            }
            double risk = estimator.risk(target);
            if (risk > bestRisk + 1e-9) {
                continue;
            }
            Optional<List<Position>> path = PathFinder.findPath(position, target, size,
                    p -> kb.isSafe(p) || p.equals(target));
            if (path.isEmpty()) {
                continue;
            }
            if (risk < bestRisk - 1e-9 || path.get().size() < bestPath.size()) {
                best = target;
                bestPath = path.get();
                bestRisk = risk;
            }
        }
        if (best == null || bestRisk > settings.maxRisk()) {
            return Optional.empty();
        }
        String reason = String.format("Безопасных клеток нет — рискую: %s, P(яма)=%.0f%%, P(Вампус)=%.0f%%, "
                        + "риск гибели %.0f%% (порог %.0f%%)", best,
                estimator.pitProbability(best) * 100, estimator.wumpusProbability(best) * 100,
                bestRisk * 100, settings.maxRisk() * 100);
        return Optional.of(startPlan(RoutePlanner.toActions(position, direction, bestPath), reason));
    }

    private boolean isProvenDanger(Position p) {
        return kb.cell(p).pit() == Truth.YES || (kb.cell(p).wumpus() == Truth.YES && !kb.isWumpusDead());
    }

    private boolean touchesVisited(Position p) {
        return p.neighbors(size).stream().anyMatch(kb::isVisited);
    }

    private boolean killWouldOpenNewCells() {
        for (Position p : kb.allCells()) {
            if (!kb.isVisited(p) && !kb.isSafe(p) && kb.cell(p).pit() == Truth.NO) {
                return true;
            }
        }
        return false;
    }

    private Action startPlan(List<Action> actions, String goal) {
        plan.clear();
        plan.addAll(actions);
        planGoal = goal;
        lastDecision = goal;
        return plan.poll();
    }

    /** Агент сам отслеживает свои координаты (одометрия). */
    private void apply(Action action) {
        switch (action) {
            case FORWARD -> {
                Position next = position.step(direction);
                if (next.inBounds(size)) {
                    positionBeforeMove = position;
                    position = next;
                }
            }
            case TURN_LEFT -> direction = direction.left();
            case TURN_RIGHT -> direction = direction.right();
            case SHOOT -> hasArrow = false;
            case GRAB -> hasGold = true;
            case CLIMB -> { }
        }
    }

    public AgentSettings settings() {
        return settings;
    }

    /** Настройки можно менять прямо во время игры (например, ползунок риска в GUI). */
    public void setSettings(AgentSettings settings) {
        this.settings = settings;
    }

    public KnowledgeBase knowledgeBase() {
        return kb;
    }

    public Position position() {
        return position;
    }

    public Direction direction() {
        return direction;
    }

    public boolean hasArrow() {
        return hasArrow;
    }

    public boolean hasGold() {
        return hasGold;
    }

    /** Выводы базы знаний на последнем шаге. */
    public List<String> lastConclusions() {
        return lastConclusions;
    }

    /** Обоснование последнего решения агента. */
    public String lastDecision() {
        return lastDecision;
    }
}
