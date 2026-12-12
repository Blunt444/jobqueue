package dev.blunt;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

// import java.util.Map;
// import java.util.concurrent.ConcurrentHashMap;

public class Worker {

    // public final Map<String, Consumer<Job>> handlers = new ConcurrentHashMap<>();
    private volatile boolean running = true;

    // Worker(Consumer<Job> handler) {
    // this.handler = handler;
    // }
    void run() {
        while (running) {
            try {
                ClaimedJob claimedJob = JobQueue.claim(30_000);

                if (claimedJob == null) {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        System.out.println("A worker just died");
                        Thread.currentThread().interrupt();
                        running = false;
                    }
                    continue;
                }

                Job job = claimedJob.job();
                long fencingToken = claimedJob.fencingToken();

                if (job == null) {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        System.out.println("A worker just died");
                        Thread.currentThread().interrupt();
                        running = false;
                    }
                } else {
                    Consumer<Job> handler = HandlerRegistry.getHandler(job.type());
                    if (handler != null) {
                        try (ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor()) {
                            try {
                                heartbeat.scheduleAtFixedRate(() -> {
                                    try {
                                        boolean renewed = JobQueue.renewLease(30_000, job);

                                        if (!renewed) {
                                            System.out.println("Couldn't renew lease for job id " + job.id());
                                        }
                                    } catch (Exception e) {
                                        System.out.println(
                                                "Heart beat error for job id " + job.id() + " : " + e.getMessage());
                                    }
                                }, 10, 10, TimeUnit.SECONDS);
                            } catch (Exception e) {
                                System.out.println("Heartbeat failed: " + e.getMessage());
                            }

                            handler.accept(job);

                            if (!JobQueue.ack(job, fencingToken)) {
                                System.out.println("Couldn't ack the job " + job.id());
                            }
                        } catch (Exception e) {
                            System.out.println("job id: " + job.id() + " failed: " + e.getMessage());
                        } finally {

                        }
                    } else {
                        System.out.println("no handler for this type " + job.type() + " job id: " + job.id());
                    }
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());

                try {
                    Thread.sleep(100);
                } catch (InterruptedException err) {
                    Thread.currentThread().interrupt();
                }
            }

        }
    }

    public void stop() {
        running = false;
    }
}
