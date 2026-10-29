package ru.spbstu.wumpus.model;

public enum GameStatus {
    IN_PROGRESS("Игра идёт"),
    WON("Победа: золото вынесено из пещеры"),
    ESCAPED("Агент выбрался без золота"),
    KILLED_BY_PIT("Агент упал в яму"),
    EATEN_BY_WUMPUS("Агента съел Вампус"),
    STEP_LIMIT("Превышен лимит шагов");

    private final String title;

    GameStatus(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    public boolean isFinished() {
        return this != IN_PROGRESS;
    }

    public boolean isDeath() {
        return this == KILLED_BY_PIT || this == EATEN_BY_WUMPUS;
    }
}
