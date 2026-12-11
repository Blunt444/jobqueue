package dev.blunt;

import dev.blunt.cli.Main;

public class HandlerSetup {
    public static void registerAll() {
        HandlerRegistry.register("email", job -> {
            System.out.println("Sending email: " + job.payload());
            Main.printProjectName();
        });
        HandlerRegistry.register("echo", job -> {
            System.out.println("Echo: " + job.payload());
            Main.printProjectName();
        });
    }
}
