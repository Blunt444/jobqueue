package dev.blunt;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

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
        if(service == null){
            return;
        }
        service.shutdown();
        service = null;
    }
}
