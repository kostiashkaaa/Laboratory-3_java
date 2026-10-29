package ru.spbstu.wumpus.world;

import ru.spbstu.wumpus.model.Action;
import ru.spbstu.wumpus.model.Direction;
import ru.spbstu.wumpus.model.GameStatus;
import ru.spbstu.wumpus.model.Percept;
import ru.spbstu.wumpus.model.Position;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Среда «Мир Вампуса» — истинное состояние пещеры. Агент её не видит:
 * он получает только {@link Percept} после каждого действия.
 */
public final class World {

    public static final int GOLD_REWARD = 1000;
    public static final int DEATH_PENALTY = -1000;
    public static final int ACTION_COST = -1;
    public static final int ARROW_COST = -10;

    private final int size;
    private final Set<Position> pits;
    private final Position wumpus;
    private boolean wumpusAlive = true;
    private Position gold;

    private Position hunter = Position.START;
    private Direction hunterDirection = Direction.EAST;
    private boolean hunterHasArrow = true;
    private boolean hunterHasGold;

    private GameStatus status = GameStatus.IN_PROGRESS;
    private int score;
    private int actionCount;

    public World(int size, Set<Position> pits, Position wumpus, Position gold) {
        if (size < 2) {
            throw new IllegalArgumentException("Размер поля должен быть не меньше 2");
        }
        if (pits.contains(Position.START) || Position.START.equals(wumpus)) {
            throw new IllegalArgumentException("Стартовая клетка должна быть безопасной");
        }
        for (Position pit : pits) {
            if (WorldGenerator.hasPitNeighbor(pit, pits, size)) {
                throw new IllegalArgumentException("Ямы не могут стоять рядом по стороне (только по диагонали): " + pit);
            }
        }
        if (gold == null || gold.manhattan(wumpus) != 1) {
            throw new IllegalArgumentException("Золото должно лежать в соседней с Вампусом комнате: Вампус "
                    + wumpus + ", золото " + gold);
        }
        if (pits.contains(gold)) {
            throw new IllegalArgumentException("Золото не может лежать в яме: " + gold);
        }
        this.size = size;
        this.pits = Set.copyOf(pits);
        this.wumpus = wumpus;
        this.gold = gold;
    }

    /** Восприятие в текущей клетке охотника (без Bump/Scream — они возникают только как реакция на действие). */
    public Percept perceive() {
        return perceive(false, false);
    }

    public Percept execute(Action action) {
        if (status.isFinished()) {
            throw new IllegalStateException("Игра уже завершена: " + status.title());
        }
        actionCount++;
        score += ACTION_COST;
        boolean bump = false;
        boolean scream = false;

        switch (action) {
            case FORWARD -> {
                Position next = hunter.step(hunterDirection);
                if (next.inBounds(size)) {
                    hunter = next;
                    checkDeath();
                } else {
                    bump = true;
                }
            }
            case TURN_LEFT -> hunterDirection = hunterDirection.left();
            case TURN_RIGHT -> hunterDirection = hunterDirection.right();
            case GRAB -> {
                if (hunter.equals(gold)) {
                    hunterHasGold = true;
                    gold = null;
                }
            }
            case SHOOT -> {
                if (hunterHasArrow) {
                    hunterHasArrow = false;
                    score += ARROW_COST;
                    scream = shootArrow();
                }
            }
            case CLIMB -> {
                if (hunter.equals(Position.START)) {
                    if (hunterHasGold) {
                        score += GOLD_REWARD;
                        status = GameStatus.WON;
                    } else {
                        status = GameStatus.ESCAPED;
                    }
                }
            }
        }
        return perceive(bump, scream);
    }

    private void checkDeath() {
        if (pits.contains(hunter)) {
            status = GameStatus.KILLED_BY_PIT;
            score += DEATH_PENALTY;
        } else if (wumpusAlive && hunter.equals(wumpus)) {
            status = GameStatus.EATEN_BY_WUMPUS;
            score += DEATH_PENALTY;
        }
    }

    /** Стрела летит по прямой до стены или до Вампуса. */
    private boolean shootArrow() {
        Position p = hunter.step(hunterDirection);
        while (p.inBounds(size)) {
            if (wumpusAlive && p.equals(wumpus)) {
                wumpusAlive = false;
                return true;
            }
            p = p.step(hunterDirection);
        }
        return false;
    }

    private Percept perceive(boolean bump, boolean scream) {
        boolean stench = wumpus.equals(hunter) || wumpus.manhattan(hunter) == 1;
        boolean breeze = false;
        for (Position n : hunter.neighbors(size)) {
            if (pits.contains(n)) {
                breeze = true;
                break;
            }
        }
        boolean glitter = hunter.equals(gold);
        return new Percept(stench, breeze, glitter, bump, scream);
    }

    public int size() {
        return size;
    }

    public Set<Position> pits() {
        return Collections.unmodifiableSet(new HashSet<>(pits));
    }

    public boolean hasPit(Position p) {
        return pits.contains(p);
    }

    public Position wumpus() {
        return wumpus;
    }

    public boolean isWumpusAlive() {
        return wumpusAlive;
    }

    /** null, если золото уже поднято. */
    public Position gold() {
        return gold;
    }

    public Position hunterPosition() {
        return hunter;
    }

    public Direction hunterDirection() {
        return hunterDirection;
    }

    public boolean hunterHasArrow() {
        return hunterHasArrow;
    }

    public boolean hunterHasGold() {
        return hunterHasGold;
    }

    public GameStatus status() {
        return status;
    }

    public int score() {
        return score;
    }

    public int actionCount() {
        return actionCount;
    }
}
