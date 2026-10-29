package ru.spbstu.wumpus.model;

/**
 * Показания пяти датчиков охотника: (Stench, Breeze, Glitter, Bump, Scream).
 * Это «сырые данные», а не знания о мире.
 */
public record Percept(boolean stench, boolean breeze, boolean glitter, boolean bump, boolean scream) {

    @Override
    public String toString() {
        return "(" + label(stench, "Stench") + ", " + label(breeze, "Breeze") + ", "
                + label(glitter, "Glitter") + ", " + label(bump, "Bump") + ", "
                + label(scream, "Scream") + ")";
    }

    private static String label(boolean value, String name) {
        return value ? name : "none";
    }
}
