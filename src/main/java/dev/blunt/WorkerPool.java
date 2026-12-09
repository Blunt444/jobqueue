package dev.blunt;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class WorkerPool {

    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final List<Worker> workers = new ArrayList<>();
    private boolean started = false;
    private boolean stopped = false;

    public WorkerPool(int poolSize) {

        if (poolSize <= 0) {
            throw new IllegalArgumentException("Pool size must be greater than 0.");
        }

        for (int i = 0; i < poolSize; i++) {
            Worker w = new Worker();
            workers.add(w);
        }
    }

    public synchronized int getPoolSize() {
        return workers.size();
    }

    public synchronized void scaleUp(int size) {

        if (size < 1) {
            throw new IllegalArgumentException("Size must be at least 1.");
        }

        if (stopped) {
            throw new IllegalStateException("Worker pool is Stopped");
        }

        for (int i = 0; i < size; i++) {
            Worker w = new Worker();
            workers.add(w);

            if (started)
                executor.submit(w::run);
        }
    }

    public synchronized void scaleDown(int size) {

        if (size < 1) {
            throw new IllegalArgumentException("Size must be atleast 1.");
        }

        if (size >= workers.size()) {
            throw new IllegalArgumentException("Can't remove " + size + " workers, At least one worker must be in pool, Currently " + workers.size() + " exist");
        }

        if (stopped) {
            throw new IllegalStateException("Worker pool is Stopped");
        }

        for (int i = 0; i < size; i++) {
            workers.get(workers.size() - 1).stop();
            workers.remove(workers.size() - 1);
        }
    }

    public synchronized void start() {

        if (stopped) {
            throw new IllegalStateException("Worker pool is stopped.");
        }

        if (started) {
            System.out.println("Workers already started");
            return;
        }

        started = true;

        for (int i = 0; i < workers.size(); i++) {
            executor.submit(workers.get(i)::run);
        }
    }

    public synchronized void stop() {

        if(stopped){
            return;
        }

        stopped = true;

        for (Worker worker : workers) {
            worker.stop();
        }

        executor.shutdown();

        try {
            boolean finished = executor.awaitTermination(5, TimeUnit.SECONDS);

            if (!finished) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
