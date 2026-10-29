package ru.spbstu.wumpus.agent.knowledge;

import ru.spbstu.wumpus.model.Percept;
import ru.spbstu.wumpus.model.Position;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * База знаний агента. Хранит наблюдения и выведенные факты на протяжении всей игры
 * (ничего не забывается) и выполняет логический вывод до неподвижной точки.
 *
 * <p>Правила среды, которые знает агент:
 * <ul>
 *   <li>R1: нет ветерка в клетке ⇒ ни в одной соседней клетке нет ямы;</li>
 *   <li>R2: ветерок в клетке ⇒ хотя бы в одной соседней клетке яма
 *       (если кандидат остался один — яма доказана);</li>
 *   <li>R3: нет запаха ⇒ ни в одной соседней клетке нет Вампуса;</li>
 *   <li>R4: Вампус ровно один ⇒ он среди соседей каждой клетки с запахом
 *       (пересечение кандидатов; один кандидат — Вампус доказан, остальные клетки свободны);</li>
 *   <li>R5: агент жив в клетке ⇒ в ней нет ямы и живого Вампуса;</li>
 *   <li>R6: крик (Scream) ⇒ Вампус мёртв и больше не опасен;</li>
 *   <li>R7: ямы не стоят рядом по стороне ⇒ у соседей доказанной ямы (P!) ям нет.</li>
 * </ul>
 */
public final class KnowledgeBase {

    private final int size;
    private final CellKnowledge[][] cells;
    private boolean wumpusDead;
    private final List<String> journal = new ArrayList<>();
    /** Причины доказанных фактов (P!, W!) текущего вызова tell. */
    private final List<String> proofs = new ArrayList<>();

    public KnowledgeBase(int size) {
        this.size = size;
        this.cells = new CellKnowledge[size][size];
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                cells[x][y] = new CellKnowledge();
            }
        }
        // Агент знает правила: стартовая клетка безопасна.
        cell(Position.START).pit = Truth.NO;
        cell(Position.START).wumpus = Truth.NO;
    }

    /**
     * TELL: сообщает базе знаний восприятие в клетке pos и запускает вывод.
     *
     * @return новые выводы, сделанные на этом шаге (в человекочитаемом виде)
     */
    public List<String> tell(Position pos, Percept percept) {
        Set<Position> safeBefore = safeCells();
        proofs.clear();

        CellKnowledge c = cell(pos);
        boolean firstVisit = !c.visited;
        c.visited = true;
        c.breeze = percept.breeze();
        c.stench = percept.stench();
        c.glitter = percept.glitter();
        // R5
        c.pit = Truth.NO;
        if (c.wumpus != Truth.YES) {
            c.wumpus = Truth.NO;
        }
        // R6
        if (percept.scream() && !wumpusDead) {
            wumpusDead = true;
            proofs.add("Слышен крик: Вампус убит" + wumpusLocation().map(w -> " в " + w).orElse("")
                    + ", его клетка больше не опасна");
        }

        infer();

        List<String> conclusions = new ArrayList<>(proofs);
        Set<Position> newSafe = new LinkedHashSet<>(safeCells());
        newSafe.removeAll(safeBefore);
        if (!newSafe.isEmpty()) {
            conclusions.add("Безопасны (OK): " + join(newSafe));
        }
        if (firstVisit) {
            describeCandidates(pos, conclusions);
        }
        if (conclusions.isEmpty()) {
            conclusions.add("Новых выводов нет");
        }
        journal.add("Восприятие в " + pos + ": " + percept);
        journal.addAll(conclusions);
        return List.copyOf(conclusions);
    }

    private void infer() {
        boolean changed;
        do {
            changed = false;
            for (Position p : allCells()) {
                CellKnowledge c = cell(p);
                if (c.pit == Truth.YES) {                                               // R7
                    for (Position n : p.neighbors(size)) {
                        changed |= setPit(n, Truth.NO);
                    }
                }
                if (!c.visited) {
                    continue;
                }
                List<Position> neighbors = p.neighbors(size);
                if (Boolean.FALSE.equals(c.breeze)) {                                   // R1
                    for (Position n : neighbors) {
                        changed |= setPit(n, Truth.NO);
                    }
                } else if (Boolean.TRUE.equals(c.breeze)) {                             // R2
                    List<Position> candidates = neighbors.stream()
                            .filter(n -> cell(n).pit != Truth.NO).toList();
                    if (candidates.size() == 1 && setPit(candidates.get(0), Truth.YES)) {
                        proofs.add("Яма в " + candidates.get(0) + " (P!): ветерок в " + p
                                + ", а в остальных соседних клетках ям нет");
                        changed = true;
                    }
                }
                if (Boolean.FALSE.equals(c.stench)) {                                   // R3
                    for (Position n : neighbors) {
                        changed |= setWumpus(n, Truth.NO);
                    }
                }
            }
            changed |= inferWumpusLocation();                                          // R4
        } while (changed);
    }

    private boolean inferWumpusLocation() {
        Optional<Position> known = wumpusLocation();
        boolean changed = false;
        if (known.isPresent()) {
            for (Position p : allCells()) {
                if (!p.equals(known.get())) {
                    changed |= setWumpus(p, Truth.NO);
                }
            }
            return changed;
        }

        Set<Position> candidates = null;
        List<Position> stenchCells = new ArrayList<>();
        for (Position p : allCells()) {
            CellKnowledge c = cell(p);
            if (c.visited && Boolean.TRUE.equals(c.stench)) {
                stenchCells.add(p);
                Set<Position> around = p.neighbors(size).stream()
                        .filter(n -> cell(n).wumpus != Truth.NO)
                        .collect(Collectors.toCollection(HashSet::new));
                if (candidates == null) {
                    candidates = around;
                } else {
                    candidates.retainAll(around);
                }
            }
        }
        if (candidates == null) {
            return false;
        }
        for (Position p : allCells()) {
            if (!candidates.contains(p)) {
                changed |= setWumpus(p, Truth.NO);
            }
        }
        if (candidates.size() == 1) {
            Position w = candidates.iterator().next();
            if (setWumpus(w, Truth.YES)) {
                proofs.add("Вампус в " + w + " (W!): запах в " + join(stenchCells)
                        + ", других кандидатов не осталось");
                changed = true;
            }
        }
        return changed;
    }

    /** «В соседних клетках A или B (или в обеих) может быть яма» — как на слайдах. */
    private void describeCandidates(Position pos, List<String> out) {
        CellKnowledge c = cell(pos);
        if (Boolean.TRUE.equals(c.breeze)) {
            List<Position> candidates = pos.neighbors(size).stream()
                    .filter(n -> cell(n).pit == Truth.UNKNOWN).toList();
            if (candidates.size() > 1) {
                out.add("В соседних клетках " + join(candidates, " или ") + " (возможно, в нескольких) может быть яма (P?)");
            }
        }
        if (Boolean.TRUE.equals(c.stench) && !wumpusDead && wumpusLocation().isEmpty()) {
            List<Position> candidates = pos.neighbors(size).stream()
                    .filter(n -> cell(n).wumpus == Truth.UNKNOWN).toList();
            if (candidates.size() > 1) {
                out.add("Вампус в одной из клеток " + join(candidates, " или ") + " (W?)");
            }
        }
    }

    private boolean setPit(Position p, Truth value) {
        CellKnowledge c = cell(p);
        if (c.pit != Truth.UNKNOWN) {
            return false;
        }
        c.pit = value;
        return true;
    }

    private boolean setWumpus(Position p, Truth value) {
        CellKnowledge c = cell(p);
        if (c.wumpus != Truth.UNKNOWN) {
            return false;
        }
        c.wumpus = value;
        return true;
    }

    // ------------------------------------------------------------------ ASK

    /** Клетка доказуемо безопасна: ямы нет и нет живого Вампуса. */
    public boolean isSafe(Position p) {
        CellKnowledge c = cell(p);
        return c.pit == Truth.NO && (c.wumpus == Truth.NO || wumpusDead);
    }

    public boolean isVisited(Position p) {
        return cell(p).visited;
    }

    /** P? — яма возможна (рядом есть ветерок), но не доказана. */
    public boolean isPitPossible(Position p) {
        return cell(p).pit == Truth.UNKNOWN && hasVisitedNeighbor(p, c -> Boolean.TRUE.equals(c.breeze));
    }

    /** W? — Вампус возможен (рядом есть запах), но не доказан. */
    public boolean isWumpusPossible(Position p) {
        return !wumpusDead && cell(p).wumpus == Truth.UNKNOWN
                && hasVisitedNeighbor(p, c -> Boolean.TRUE.equals(c.stench));
    }

    public Optional<Position> wumpusLocation() {
        for (Position p : allCells()) {
            if (cell(p).wumpus == Truth.YES) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    public boolean isWumpusDead() {
        return wumpusDead;
    }

    public CellKnowledge cell(Position p) {
        return cells[p.x()][p.y()];
    }

    public int size() {
        return size;
    }

    /** Полная история восприятий и выводов за всю игру. */
    public List<String> journal() {
        return List.copyOf(journal);
    }

    /** Пометки клетки в нотации книги: V, OK, B, S, G, P?, P!, W?, W!. */
    public List<String> marks(Position p) {
        CellKnowledge c = cell(p);
        List<String> marks = new ArrayList<>();
        if (c.visited) {
            marks.add("V");
        }
        if (isSafe(p)) {
            marks.add("OK");
        }
        if (Boolean.TRUE.equals(c.breeze)) {
            marks.add("B");
        }
        if (Boolean.TRUE.equals(c.stench)) {
            marks.add("S");
        }
        if (Boolean.TRUE.equals(c.glitter)) {
            marks.add("G");
        }
        if (c.pit == Truth.YES) {
            marks.add("P!");
        } else if (isPitPossible(p)) {
            marks.add("P?");
        }
        if (c.wumpus == Truth.YES) {
            marks.add(wumpusDead ? "W†" : "W!");
        } else if (isWumpusPossible(p)) {
            marks.add("W?");
        }
        return marks;
    }

    // ------------------------------------------------------------------ helpers

    public List<Position> allCells() {
        List<Position> result = new ArrayList<>(size * size);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                result.add(new Position(x, y));
            }
        }
        return result;
    }

    private Set<Position> safeCells() {
        return allCells().stream().filter(this::isSafe).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private boolean hasVisitedNeighbor(Position p, java.util.function.Predicate<CellKnowledge> condition) {
        for (Position n : p.neighbors(size)) {
            CellKnowledge c = cell(n);
            if (c.visited && condition.test(c)) {
                return true;
            }
        }
        return false;
    }

    private static String join(Iterable<Position> positions) {
        return join(positions, ", ");
    }

    private static String join(Iterable<Position> positions, String separator) {
        List<String> parts = new ArrayList<>();
        positions.forEach(p -> parts.add(p.toString()));
        return String.join(separator, parts);
    }
}
