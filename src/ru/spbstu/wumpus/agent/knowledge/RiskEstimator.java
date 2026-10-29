package ru.spbstu.wumpus.agent.knowledge;

import ru.spbstu.wumpus.model.Position;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Вероятностная оценка опасности клеток, которые база знаний не может ни доказать, ни опровергнуть
 * (Рассел, Норвиг, § 12.7 «Мир Вампуса»).
 *
 * <p>Яма: перебираются все расстановки ям на «границе» (неизвестные клетки рядом с ветерком), совместимые
 * с наблюдениями — у каждой клетки с ветерком есть яма-сосед, ямы не стоят рядом по стороне. Каждая расстановка
 * весит p^k·(1−p)^(m−k), где p — доля ям. P(яма в X) = вес расстановок с ямой в X / общий вес.
 * Клетки вне границы наблюдениями не затронуты — для них P = p.
 *
 * <p>Вампус: он один и равновероятно стоит в любой клетке, которую база знаний ещё не исключила.
 */
public final class RiskEstimator {

    /** Ограничение перебора; при превышении используется грубая оценка. */
    private static final int MAX_NODES = 500_000;

    private final KnowledgeBase kb;
    private final double pitPrior;
    private Map<Position, Double> fringePit;

    public RiskEstimator(KnowledgeBase kb, double pitPrior) {
        this.kb = kb;
        this.pitPrior = pitPrior;
    }

    /** Вероятность гибели при входе в клетку. */
    public double risk(Position p) {
        return 1 - (1 - pitProbability(p)) * (1 - wumpusProbability(p));
    }

    public double pitProbability(Position p) {
        Truth pit = kb.cell(p).pit();
        if (pit != Truth.UNKNOWN) {
            return pit == Truth.YES ? 1 : 0;
        }
        if (fringePit == null) {
            fringePit = enumerateFringe();
        }
        return fringePit.getOrDefault(p, pitPrior);
    }

    public double wumpusProbability(Position p) {
        if (kb.isWumpusDead()) {
            return 0;
        }
        Truth wumpus = kb.cell(p).wumpus();
        if (wumpus != Truth.UNKNOWN) {
            return wumpus == Truth.YES ? 1 : 0;
        }
        long candidates = kb.allCells().stream().filter(c -> kb.cell(c).wumpus() == Truth.UNKNOWN).count();
        return 1.0 / candidates;
    }

    // ------------------------------------------------------------------ перебор расстановок ям

    private Map<Position, Double> enumerateFringe() {
        List<Position> fringe = new ArrayList<>();
        List<List<Position>> constraints = new ArrayList<>();
        for (Position b : kb.allCells()) {
            CellKnowledge c = kb.cell(b);
            if (!c.visited || !Boolean.TRUE.equals(c.breeze)) {
                continue;
            }
            List<Position> neighbors = b.neighbors(kb.size());
            if (neighbors.stream().anyMatch(n -> kb.cell(n).pit() == Truth.YES)) {
                continue; // ветерок уже объяснён доказанной ямой
            }
            List<Position> unknown = neighbors.stream().filter(n -> kb.cell(n).pit() == Truth.UNKNOWN).toList();
            constraints.add(unknown);
            for (Position u : unknown) {
                if (!fringe.contains(u)) {
                    fringe.add(u);
                }
            }
        }
        if (fringe.isEmpty()) {
            return Map.of();
        }
        Enumeration e = new Enumeration(fringe, constraints);
        if (e.run()) {
            return e.result();
        }
        return roughEstimate(constraints);
    }

    /** Грубая оценка, если перебор слишком большой: 1 / число кандидатов у ветерка. */
    private Map<Position, Double> roughEstimate(List<List<Position>> constraints) {
        Map<Position, Double> result = new HashMap<>();
        for (List<Position> candidates : constraints) {
            double p = Math.max(pitPrior, 1.0 / candidates.size());
            for (Position c : candidates) {
                result.merge(c, p, Math::max);
            }
        }
        return result;
    }

    private final class Enumeration {
        private final List<Position> cells;
        private final List<List<Position>> constraints;
        /** Для каждой клетки — ограничения, которые полностью определены после её назначения. */
        private final List<List<List<Position>>> closingConstraints = new ArrayList<>();
        private final boolean[] pit;
        private final double[] pitWeight;
        private double totalWeight;
        private int nodes;

        Enumeration(List<Position> cells, List<List<Position>> constraints) {
            this.cells = cells;
            this.constraints = constraints;
            this.pit = new boolean[cells.size()];
            this.pitWeight = new double[cells.size()];
            for (int i = 0; i < cells.size(); i++) {
                closingConstraints.add(new ArrayList<>());
            }
            for (List<Position> c : constraints) {
                int last = c.stream().mapToInt(cells::indexOf).max().orElse(0);
                closingConstraints.get(last).add(c);
            }
        }

        boolean run() {
            return search(0, 1.0);
        }

        Map<Position, Double> result() {
            Map<Position, Double> result = new HashMap<>();
            for (int i = 0; i < cells.size(); i++) {
                result.put(cells.get(i), totalWeight == 0 ? pitPrior : pitWeight[i] / totalWeight);
            }
            return result;
        }

        private boolean search(int index, double weight) {
            if (++nodes > MAX_NODES) {
                return false;
            }
            if (index == cells.size()) {
                totalWeight += weight;
                for (int i = 0; i < pit.length; i++) {
                    if (pit[i]) {
                        pitWeight[i] += weight;
                    }
                }
                return true;
            }
            for (boolean value : new boolean[] {false, true}) {
                if (value && touchesPit(index)) {
                    continue; // ямы не стоят рядом по стороне
                }
                pit[index] = value;
                if (constraintsHold(index)
                        && !search(index + 1, weight * (value ? pitPrior : 1 - pitPrior))) {
                    return false;
                }
            }
            pit[index] = false;
            return true;
        }

        private boolean touchesPit(int index) {
            Position p = cells.get(index);
            for (Position n : p.neighbors(kb.size())) {
                if (kb.cell(n).pit() == Truth.YES) {
                    return true;
                }
                int j = cells.indexOf(n);
                if (j >= 0 && j < index && pit[j]) {
                    return true;
                }
            }
            return false;
        }

        private boolean constraintsHold(int index) {
            for (List<Position> c : closingConstraints.get(index)) {
                if (c.stream().noneMatch(p -> pit[cells.indexOf(p)])) {
                    return false;
                }
            }
            return true;
        }
    }
}
