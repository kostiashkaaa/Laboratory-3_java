package ru.spbstu.wumpus;

import ru.spbstu.wumpus.agent.AgentSettings;
import ru.spbstu.wumpus.console.ConsoleRunner;
import ru.spbstu.wumpus.ui.MainFrame;
import ru.spbstu.wumpus.world.World;
import ru.spbstu.wumpus.world.WorldConfig;
import ru.spbstu.wumpus.world.WorldGenerator;

import javax.swing.SwingUtilities;

public final class Main {

    private Main() { }

    public static void main(String[] args) {
        if (!hasFlag(args, "--console")) {
            SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
            return;
        }
        World world;
        double pits = Double.parseDouble(option(args, "--pits", String.valueOf(WorldConfig.DEFAULT_PIT_DENSITY)));
        if (hasFlag(args, "--book")) {
            world = WorldGenerator.bookExample();
        } else {
            int size = Integer.parseInt(option(args, "--size", "4"));
            String seed = option(args, "--seed", null);
            world = WorldGenerator.generate(new WorldConfig(size, pits, seed == null ? null : Long.parseLong(seed)));
        }
        double risk = Double.parseDouble(option(args, "--risk", "0")) / 100;
        new ConsoleRunner(System.out).run(world, new AgentSettings(risk, pits));
    }

    private static boolean hasFlag(String[] args, String flag) {
        for (String a : args) {
            if (a.equals(flag)) {
                return true;
            }
        }
        return false;
    }

    private static String option(String[] args, String name, String defaultValue) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(name)) {
                return args[i + 1];
            }
        }
        return defaultValue;
    }
}
