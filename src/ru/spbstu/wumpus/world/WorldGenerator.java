package ru.spbstu.wumpus.world;

import ru.spbstu.wumpus.model.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Случайное распределение объектов в среде. */
public final class WorldGenerator {

    private static final int MAX_PLACEMENT_ATTEMPTS = 50;

    private WorldGenerator() { }

    public static World generate(WorldConfig config) {
        Random random = config.seed() == null ? new Random() : new Random(config.seed());
        int n = config.size();

        List<Position> rooms = new ArrayList<>();
        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
                Position p = new Position(x, y);
                if (!p.equals(Position.START)) {
                    rooms.add(p);
                }
            }
        }
        Set<Position> pits = new HashSet<>(placePits(rooms, config.pitCount(), n, random));

        // Вампус сторожит золото: оно лежит в соседней с ним комнате (не в его клетке и не дальше).
        List<Position> wumpusRooms = rooms.stream()
                .filter(p -> !pits.contains(p) && !goldRoomsAround(p, pits, n).isEmpty())
                .toList();
        Position wumpus;
        List<Position> goldRooms;
        if (!wumpusRooms.isEmpty()) {
            wumpus = wumpusRooms.get(random.nextInt(wumpusRooms.size()));
            goldRooms = goldRoomsAround(wumpus, pits, n);
        } else {
            // Очень плотные ямы на маленьком поле: у каждой свободной комнаты все соседи — ямы.
            // Убираем одну яму рядом с Вампусом, чтобы золоту было где лежать.
            List<Position> free = rooms.stream().filter(p -> !pits.contains(p)).toList();
            wumpus = free.get(random.nextInt(free.size()));
            goldRooms = goldRooms(wumpus, n);
        }
        Position gold = goldRooms.get(random.nextInt(goldRooms.size()));
        pits.remove(gold);
        return new World(n, pits, wumpus, gold);
    }

    /** Комнаты, где может лежать золото рядом с Вампусом: соседи по стороне, кроме стартовой клетки. */
    private static List<Position> goldRooms(Position wumpus, int size) {
        return wumpus.neighbors(size).stream().filter(p -> !p.equals(Position.START)).toList();
    }

    private static List<Position> goldRoomsAround(Position wumpus, Set<Position> pits, int size) {
        return goldRooms(wumpus, size).stream().filter(p -> !pits.contains(p)).toList();
    }

    /**
     * Ямы не могут стоять рядом по стороне — только по диагонали.
     * Жадно расставляем ямы в перемешанные клетки; если при высокой доле ям места не хватило,
     * пробуем другое перемешивание и оставляем лучшую расстановку.
     */
    private static Set<Position> placePits(List<Position> rooms, int pitCount, int size, Random random) {
        Set<Position> best = Set.of();
        for (int attempt = 0; attempt < MAX_PLACEMENT_ATTEMPTS && best.size() < pitCount; attempt++) {
            List<Position> order = new ArrayList<>(rooms);
            Collections.shuffle(order, random);
            Set<Position> pits = new HashSet<>();
            for (Position p : order) {
                if (pits.size() == pitCount) {
                    break;
                }
                if (!hasPitNeighbor(p, pits, size)) {
                    pits.add(p);
                }
            }
            if (pits.size() > best.size()) {
                best = pits;
            }
        }
        return best;
    }

    /** Есть ли среди соседей клетки (по стороне) уже поставленная яма. */
    public static boolean hasPitNeighbor(Position p, Set<Position> pits, int size) {
        for (Position n : p.neighbors(size)) {
            if (pits.contains(n)) {
                return true;
            }
        }
        return false;
    }

    /** Мир с рис. 7.2 книги Рассела–Норвига (удобен для проверки и демонстрации). */
    public static World bookExample() {
        Set<Position> pits = Set.of(new Position(2, 0), new Position(2, 2), new Position(3, 3));
        return new World(4, pits, new Position(0, 2), new Position(1, 2));
    }
}
