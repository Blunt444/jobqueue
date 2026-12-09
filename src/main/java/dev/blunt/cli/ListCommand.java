package dev.blunt.cli;

import java.util.List;

import dev.blunt.Job;
import dev.blunt.JobQueue;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "list")
public class ListCommand implements Runnable {

    @Option(names = { "-s", "--state" }, required = true)
    String state;
    @Option(names = { "-l", "--limit" }, defaultValue = "10")
    int limit;

    @Override
    public void run() {
        try {
            List<Job> jobs = JobQueue.peek(state, limit);

            if (jobs.isEmpty()) {
                System.out.println("No jobs in " + state);
            } else {
                for (Job job : jobs) {
                    System.out.printf("%s %-10s %s\n", job.id(), job.type(), job.payload());
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
