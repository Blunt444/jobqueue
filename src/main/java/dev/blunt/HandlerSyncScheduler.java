package dev.blunt;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Handler;

public class HandlerSyncScheduler {

    private static ScheduledExecutorService service;

    public static void start() {
        service = Executors.newSingleThreadScheduledExecutor();

        service.scheduleAtFixedRate(() -> {

            try {
                HandlerRegistry.syncHandlers();
            } catch (Exception e) {
                System.out.println("Handler sync Error: " + e.getMessage());
            }

        }, 0, 1, TimeUnit.SECONDS);
    }

    public static void stop() {
        service.shutdown();
        service = null;
    }
}
