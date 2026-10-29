package ru.spbstu.wumpus.world;

/**
 * Параметры генерации мира.
 *
 * @param size       размер поля N (поле N×N)
 * @param pitDensity доля комнат с ямами — число ям растёт пропорционально числу комнат
 * @param seed       зерно генератора; null — случайное
 */
public record WorldConfig(int size, double pitDensity, Long seed) {

    public static final int MIN_SIZE = 3;
    public static final int MAX_SIZE = 20;
    public static final double DEFAULT_PIT_DENSITY = 0.2;

    public WorldConfig {
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new IllegalArgumentException("Размер поля должен быть от " + MIN_SIZE + " до " + MAX_SIZE);
        }
        if (pitDensity < 0 || pitDensity > 0.5) {
            throw new IllegalArgumentException("Плотность ям должна быть от 0 до 0.5");
        }
    }

    public static WorldConfig defaults(int size) {
        return new WorldConfig(size, DEFAULT_PIT_DENSITY, null);
    }

    /** Количество ям: доля от всех комнат, кроме стартовой; хотя бы одна клетка остаётся свободной. */
    public int pitCount() {
        int rooms = size * size - 1;
        int count = (int) Math.round(rooms * pitDensity);
        return Math.min(count, rooms - 1);
    }
}
