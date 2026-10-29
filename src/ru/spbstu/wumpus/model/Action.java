package ru.spbstu.wumpus.model;

/** Исполнительные механизмы (приводы) охотника. */
public enum Action {
    FORWARD("Вперёд"),
    TURN_LEFT("Поворот налево"),
    TURN_RIGHT("Поворот направо"),
    SHOOT("Выстрел"),
    GRAB("Взять золото"),
    CLIMB("Выбраться из пещеры");

    private final String title;

    Action(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
