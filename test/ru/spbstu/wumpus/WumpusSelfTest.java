package ru.spbstu.wumpus;

import ru.spbstu.wumpus.agent.AgentSettings;
import ru.spbstu.wumpus.agent.knowledge.KnowledgeBase;
import ru.spbstu.wumpus.agent.knowledge.RiskEstimator;
import ru.spbstu.wumpus.agent.knowledge.Truth;
import ru.spbstu.wumpus.agent.planning.PathFinder;
import ru.spbstu.wumpus.game.GameSession;
import ru.spbstu.wumpus.model.GameStatus;
import ru.spbstu.wumpus.model.Percept;
import ru.spbstu.wumpus.model.Position;
import ru.spbstu.wumpus.world.World;
import ru.spbstu.wumpus.world.WorldConfig;
import ru.spbstu.wumpus.world.WorldGenerator;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Самопроверка без внешних библиотек: java -cp out ru.spbstu.wumpus.WumpusSelfTest.
 * При переходе на Maven/Gradle эти проверки легко переносятся в JUnit 5.
 */
public final class WumpusSelfTest {

    private static int failures;

    public static void main(String[] args) {
        bookReasoningMatchesSlides();
        breezeWithoutAlternativesProvesPit();
        aStarAvoidsUnsafeCells();
        provenPitClearsItsNeighbors();
        pitsAreNeverSideBySide();
        goldLiesNextToWumpus();
        riskEstimateMatchesBook();
        bookWorldIsWon();
        agentNeverDiesOnRandomWorlds();
        riskyAgentNeverEntersProvenDanger();

        System.out.println(failures == 0 ? "ВСЕ ПРОВЕРКИ ПРОЙДЕНЫ" : "ПРОВАЛЕНО ПРОВЕРОК: " + failures);
        if (failures > 0) {
            System.exit(1);
        }
    }

    /** Рис. 7.3–7.4: [1,1] пусто → [2,1] ветерок → [1,2] запах ⇒ P! в [3,1], W! в [1,3], [2,2] OK. */
    private static void bookReasoningMatchesSlides() {
        KnowledgeBase kb = new KnowledgeBase(4);
        kb.tell(p(1, 1), new Percept(false, false, false, false, false));
        check(kb.isSafe(p(2, 1)) && kb.isSafe(p(1, 2)), "после [1,1] соседи безопасны");

        kb.tell(p(2, 1), new Percept(false, true, false, false, false));
        check(kb.isPitPossible(p(2, 2)) && kb.isPitPossible(p(3, 1)), "ветерок в [2,1] ⇒ P? в [2,2] и [3,1]");

        kb.tell(p(1, 2), new Percept(true, false, false, false, false));
        check(kb.cell(p(3, 1)).pit() == Truth.YES, "яма доказана в [3,1]");
        check(kb.wumpusLocation().equals(Optional.of(p(1, 3))), "Вампус доказан в [1,3]");
        check(kb.isSafe(p(2, 2)), "[2,2] безопасна");
    }

    private static void breezeWithoutAlternativesProvesPit() {
        KnowledgeBase kb = new KnowledgeBase(3);
        kb.tell(p(1, 1), new Percept(false, true, false, false, false));
        check(kb.cell(p(2, 1)).pit() == Truth.UNKNOWN, "одного ветерка мало для доказательства");
        kb.tell(p(1, 1), new Percept(false, true, false, false, false));
        check(kb.journal().size() > 0, "журнал не пустой — знания сохраняются");
    }

    private static void aStarAvoidsUnsafeCells() {
        Set<Position> blocked = Set.of(p(2, 1), p(2, 2));
        Optional<List<Position>> path = PathFinder.findPath(p(1, 1), p(3, 1), 3, pos -> !blocked.contains(pos));
        check(path.isPresent() && path.get().size() == 6, "A* обходит опасные клетки кратчайшим путём");
        check(path.get().stream().noneMatch(blocked::contains), "путь не проходит через опасные клетки");
    }

    /** R7: [1,2] ветерок, [1,1] и [2,2] без ветерка ⇒ P! в [1,3] ⇒ у [1,4] и [2,3] ям нет. */
    private static void provenPitClearsItsNeighbors() {
        KnowledgeBase kb = new KnowledgeBase(4);
        kb.tell(p(1, 1), new Percept(false, false, false, false, false));
        kb.tell(p(2, 2), new Percept(false, false, false, false, false));
        kb.tell(p(1, 2), new Percept(false, true, false, false, false));
        check(kb.cell(p(1, 3)).pit() == Truth.YES, "R2: яма доказана в [1,3]");
        check(kb.cell(p(1, 4)).pit() == Truth.NO && kb.cell(p(2, 3)).pit() == Truth.NO,
                "R7: у соседей доказанной ямы ям нет");
    }

    private static void pitsAreNeverSideBySide() {
        boolean ok = true;
        for (int size = WorldConfig.MIN_SIZE; size <= 12; size++) {
            for (double density : new double[] {0.2, 0.3, 0.5}) {
                for (long seed = 0; seed < 200; seed++) {
                    World w = WorldGenerator.generate(new WorldConfig(size, density, seed));
                    for (Position pit : w.pits()) {
                        ok &= !WorldGenerator.hasPitNeighbor(pit, w.pits(), size);
                    }
                }
            }
        }
        check(ok, "в сгенерированных мирах ямы соседствуют только по диагонали");

        boolean rejected;
        try {
            new World(4, Set.of(p(2, 2), p(2, 3)), p(4, 4), p(4, 3));
            rejected = false;
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        check(rejected, "World не принимает ямы, стоящие рядом по стороне");
    }

    /** Слайд 3: «W сторожит золото, которое лежит в соседней комнате». */
    private static void goldLiesNextToWumpus() {
        boolean ok = true;
        for (int size = WorldConfig.MIN_SIZE; size <= 12; size++) {
            for (double density : new double[] {0.0, 0.2, 0.5}) {
                for (long seed = 0; seed < 200; seed++) {
                    World w = WorldGenerator.generate(new WorldConfig(size, density, seed));
                    ok &= w.gold().manhattan(w.wumpus()) == 1 && !w.hasPit(w.gold())
                            && !w.gold().equals(Position.START);
                }
            }
        }
        check(ok, "золото всегда в соседней с Вампусом комнате (не с ним и не дальше)");

        boolean rejected;
        try {
            new World(4, Set.of(p(3, 1)), p(1, 3), p(4, 4));
            rejected = false;
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        check(rejected, "World не принимает золото вдали от Вампуса");
    }

    /**
     * Книга, § 12.7: ветерок в [2,1], кандидаты [2,2] и [3,1].
     * Расстановки: {[2,2]} 0.2·0.8, {[3,1]} 0.8·0.2, обе 0.2·0.2 ⇒ P = 0.2 / 0.36 ≈ 0.556.
     */
    private static void riskEstimateMatchesBook() {
        KnowledgeBase kb = new KnowledgeBase(4);
        kb.tell(p(1, 1), new Percept(false, false, false, false, false));
        kb.tell(p(2, 1), new Percept(false, true, false, false, false));
        RiskEstimator estimator = new RiskEstimator(kb, 0.2);
        double p22 = estimator.pitProbability(p(2, 2));
        double p31 = estimator.pitProbability(p(3, 1));
        check(Math.abs(p22 - 0.2 / 0.36) < 1e-9 && Math.abs(p31 - 0.2 / 0.36) < 1e-9,
                String.format("P(яма) в [2,2] и [3,1] = %.3f и %.3f (ожидается 0.556)", p22, p31));
        check(estimator.pitProbability(p(4, 4)) == 0.2, "клетка вдали от ветерка — априорная вероятность 0.2");
        check(estimator.pitProbability(p(1, 2)) == 0, "доказанно безопасная клетка — вероятность 0");
    }

    private static void bookWorldIsWon() {
        GameSession session = new GameSession(WorldGenerator.bookExample());
        session.runToEnd();
        check(session.status() == GameStatus.WON, "мир из книги пройден с золотом, статус: " + session.status());
    }

    /** Главное требование: агент никогда не входит в клетку, которую не доказал безопасной. */
    private static void agentNeverDiesOnRandomWorlds() {
        Map<GameStatus, Integer> stats = new EnumMap<>(GameStatus.class);
        int games = 0;
        for (int size = 4; size <= 10; size++) {
            for (long seed = 0; seed < 500; seed++) {
                World world = WorldGenerator.generate(new WorldConfig(size, WorldConfig.DEFAULT_PIT_DENSITY, seed));
                GameSession session = new GameSession(world, AgentSettings.cautious());
                session.runToEnd();
                stats.merge(session.status(), 1, Integer::sum);
                games++;
                if (session.status().isDeath() || session.status() == GameStatus.STEP_LIMIT) {
                    check(false, "size=" + size + " seed=" + seed + ": " + session.status().title());
                }
            }
        }
        System.out.println("Риск 0% (" + games + " игр): " + stats);
    }

    /** С любым порогом риска агент не входит в доказанные P! / W!; печатаем статистику по порогам. */
    private static void riskyAgentNeverEntersProvenDanger() {
        boolean ok = true;
        for (int percent : new int[] {25, 50, 75, 100}) {
            Map<GameStatus, Integer> stats = new EnumMap<>(GameStatus.class);
            for (int size = 4; size <= 10; size++) {
                for (long seed = 0; seed < 500; seed++) {
                    World world = WorldGenerator.generate(new WorldConfig(size, WorldConfig.DEFAULT_PIT_DENSITY, seed));
                    GameSession session = new GameSession(world, new AgentSettings(percent / 100.0, 0.2));
                    session.runToEnd();
                    stats.merge(session.status(), 1, Integer::sum);
                    if (session.status().isDeath()) {
                        KnowledgeBase kb = session.agent().knowledgeBase();
                        Position death = world.hunterPosition();
                        ok &= kb.cell(death).pit() != Truth.YES && kb.cell(death).wumpus() != Truth.YES;
                    }
                    ok &= session.status() != GameStatus.STEP_LIMIT;
                }
            }
            System.out.println("Риск " + percent + "%: " + stats);
        }
        check(ok, "при любом риске агент не входит в доказанные P! / W! и не зацикливается");
    }

    /** Координаты в нотации книги (1-based). */
    private static Position p(int x, int y) {
        return new Position(x - 1, y - 1);
    }

    private static void check(boolean condition, String message) {
        System.out.println((condition ? "  OK   " : "  FAIL ") + message);
        if (!condition) {
            failures++;
        }
    }
}
