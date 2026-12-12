package dev.blunt.cli;

import java.util.concurrent.atomic.AtomicBoolean;

import dev.blunt.DelayedScheduler;
import dev.blunt.HandlerSyncScheduler;
import dev.blunt.RequeueScheduler;
import dev.blunt.RetryScheduler;
import dev.blunt.ScheduleRegistry;
import dev.blunt.SchedulerService;
import dev.blunt.WorkerPool;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

@CommandLine.Command(name = "worker", subcommands = { WorkerCommand.ResizeCommand.class })
public class WorkerCommand implements Runnable {

    @Option(names = { "-t", "--threads" }, defaultValue = "4")
    int threads;

    AtomicBoolean isCreated = new AtomicBoolean(false);
    WorkerPool pool;

    private static void stop(Runnable r) {
        try {
            r.run();
        } catch (Exception e) {
            System.out.println("Error while stopping: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        if (threads < 1) {
            System.out.println("Error: threads must be atleast 1");
            return;
        }

        if (!isCreated.compareAndSet(false, true)) {
            System.out.println("Error: Already worker pool is defined. You may resize the pool size");
            return;
        }

        // HandlerSetup.registerAll();
        ScheduleRegistry registry = new ScheduleRegistry();
        SchedulerService service = new SchedulerService(registry);

        pool = new WorkerPool(threads);
        pool.start();
        RequeueScheduler.start();
        DelayedScheduler.start();
        RetryScheduler.start();
        HandlerSyncScheduler.start();
        service.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Stopping workers...");
            stop(pool::stop);
            stop(RequeueScheduler::stop);
            stop(DelayedScheduler::stop);
            stop(RetryScheduler::stop);
            stop(HandlerSyncScheduler::stop);
            stop(service::stop);
        }));

        System.out.println("Started " + threads + " workers.");
    }

    @Command(name = "resize")
    public static class ResizeCommand implements Runnable {

        @ParentCommand
        WorkerCommand parent;

        @Option(names = { "-s", "--size" }, required = true)
        int size;

        @Option(names = { "-t", "--type" }, required = true)
        String type;

        @Override
        public void run() {
            if (parent.pool == null) {
                System.out.println("No pool is running..");
                return;
            }

            int poolSize = parent.pool.getPoolSize();

            try {
                if (type.equalsIgnoreCase("up")) {
                    parent.pool.scaleUp(size);
                    System.out.println(
                            "Your worker pool size scaled up from " + poolSize + " to " + parent.pool.getPoolSize());
                } else if (type.equalsIgnoreCase("down")) {
                    parent.pool.scaleDown(size);
                    System.out.println(
                            "Your worker pool size scaled down from " + poolSize + " to " + parent.pool.getPoolSize());
                } else {
                    System.out.println("Invalid type. Type can be only 'up' or 'down");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            }

        }
    }
}
