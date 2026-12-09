package dev.blunt;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class RetryScheduler {

    private static ScheduledExecutorService scheduler;

    public static void start() {

        scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {

            try {
                long count = JobQueue.retryJobs();

                if (count > 0) {
                    System.out.println("retried " + count + " jobs");
                }
            } catch (Exception e) {
                System.out.println("Failed to retry jobs: " + e.getMessage());
            }

        }, 0, 1, TimeUnit.SECONDS);
    }

    public static void stop() {
        scheduler.shutdown();
        scheduler = null;
    }
}
