package dev.blunt;

public class HandlerSetup {
    public static void registerAll(){
        HandlerRegistry.register("email",job -> System.out.println("Sending email: " + job.payload()));
        HandlerRegistry.register("echo", job -> System.out.println("Echo: " + job.payload()));
    }
}
