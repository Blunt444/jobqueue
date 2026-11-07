package dev.blunt;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class SchedulerService {

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final LeaderLock leaderLock = new LeaderLock();
    private final ScheduleRunner scheduleRunner;
    private final AtomicBoolean started = new AtomicBoolean(false); 

    public SchedulerService(ScheduleRegistry registry) {
        this.scheduleRunner = new ScheduleRunner(registry, leaderLock);
    }

    public void start() {

        if(!started.compareAndSet(false, true)){
            return;
        }

        executor.scheduleAtFixedRate(() -> {
            try {
                run();
            } catch (Exception e) {
                System.out.println("Scheduled execution failed: " + e.getMessage());
                e.printStackTrace();
            }
        }, 0, 3, TimeUnit.SECONDS);
    }

    public void stop() {
        executor.shutdown();
        boolean terminated = false;

        try {
            terminated = executor.awaitTermination(5, TimeUnit.SECONDS);
            if(!terminated){
                executor.shutdownNow();
                terminated = executor.awaitTermination(5,TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        if(terminated){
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
