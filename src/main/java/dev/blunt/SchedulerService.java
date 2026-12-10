package dev.blunt;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class SchedulerService {

    private ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final LeaderLock leaderLock = new LeaderLock();
    private final ScheduleRunner scheduleRunner;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private final AtomicBoolean stopped = new AtomicBoolean(false);
    private final ScheduleRegistry registry;

    public SchedulerService(ScheduleRegistry registry) {
        this.registry = registry;
        this.scheduleRunner = new ScheduleRunner(registry, leaderLock);
    }

    private void syncRegistry() {

        // Collection<Schedule> registerSchedules = registry.getAll();
        Set<String> ids = new HashSet<>();

        for (Schedule schedule : ScheduleStore.loadAll()) {
            Schedule sh = registry.getSchedule(schedule.getScheduleId());
            ids.add(schedule.getScheduleId());
            if (sh == null) {
                registry.register(schedule);
                // ids.add(schedule.getScheduleId());
                continue;
            }

            if (!ScheduleStore.encode(sh).equals(ScheduleStore.encode(schedule))) {
                registry.register(schedule);
            }

            // if (sh.getCronExpression().hashCode() !=
            // schedule.getCronExpression().hashCode()) {
            // registry.update(schedule.getScheduleId(), schedule.getCronExpression());
            // }
            // Job shJob = sh.getJob();
            // Job scJob = schedule.getJob();
            // if (!shJob.type().equals(scJob.type()) ||
            // !shJob.payload().equals(scJob.payload())) {
            // registry.update(schedule.getScheduleId(), scJob);
            // }

        }

        for (Schedule schedule : registry.getAll()) {
            String id = schedule.getScheduleId();
            if (!ids.contains(id)) {
                registry.remove(id);
            }
        }
    }

    public void start() {

        executor = Executors.newSingleThreadScheduledExecutor();

        if (!started.compareAndSet(false, true)) {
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

        if (!stopped.compareAndSet(false, true)) {
            return;
        }

        executor.shutdown();

        boolean terminated = false;

        try {
            terminated = executor.awaitTermination(5, TimeUnit.SECONDS);
            if (!terminated) {
                executor.shutdownNow();
                terminated = executor.awaitTermination(5, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        if (terminated) {
            leaderLock.release();
        }
    }

    private void run() {
        syncRegistry();
        if (!leaderLock.isLeader()) {
            if (leaderLock.tryAcquire()) {
                scheduleRunner.runOnce();
            }
        } else {
            if (leaderLock.renew()) {
                scheduleRunner.runOnce();
            }
        }
    }
}
