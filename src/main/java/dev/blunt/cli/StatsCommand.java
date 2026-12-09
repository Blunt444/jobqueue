package dev.blunt.cli;

import java.util.Map;

import dev.blunt.JobQueue;
import picocli.CommandLine.Command;

@Command(name = "stats")
public class StatsCommand implements Runnable {
    @Override
    public void run() {
        Map<String, Long> stats = JobQueue.stats();

        for (Map.Entry<String, Long> entry : stats.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }
    }
}
