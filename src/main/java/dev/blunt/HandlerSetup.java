package dev.blunt;

public class HandlerSetup {
    public static void registerAll() {
        HandlerStore.save("demoEmail", "Sending email: {payload}");
        HandlerStore.save("demoEcho", "Echo: {payload}");
    }
}
