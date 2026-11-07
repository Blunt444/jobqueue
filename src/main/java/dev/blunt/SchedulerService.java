package dev.blunt;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SchedulerService {

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final LeaderLock leaderLock = new LeaderLock();
    private final ScheduleRunner scheduleRunner;

    public SchedulerService(ScheduleRegistry registry) {
        this.scheduleRunner = new ScheduleRunner(registry, leaderLock);
    }

    public void start() {
        executor.scheduleAtFixedRate(() -> {
            run();
        }, 0, 3, TimeUnit.SECONDS);
    }

    public void stop() {
        executor.shutdown();

        try {
            if(!executor.awaitTermination(5, TimeUnit.SECONDS)){
                executor.shutdownNow();
                executor.awaitTermination(5,TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        finally{
            leaderLock.release();
        }
    }

    private void run() {
        if(!leaderLock.isLeader()){
            if(leaderLock.tryAcquire()){
                scheduleRunner.runOnce();
            }
        }
        else{
            if(leaderLock.renew()){
                scheduleRunner.runOnce();
            }
        }
    }
}
