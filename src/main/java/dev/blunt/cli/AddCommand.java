package dev.blunt.cli;

import java.util.UUID;

import dev.blunt.Job;
import dev.blunt.JobQueue;
import picocli.CommandLine;

@CommandLine.Command(name = "add")
public class AddCommand implements Runnable {
    // @CommandLine.Parameters(index = "0")
    // String id;
    @CommandLine.Option(names = { "-t", "--type" }, required = true)
    String type;
    @CommandLine.Option(names = { "-p", "--payload" }, required = true)
    String payload;

    @CommandLine.Option(names = { "-d", "--delay" })
    Long ms;

    @Override
    public void run() {
        // System.out.println("Payload: " + payload);

        try {
            Job job = new Job(UUID.randomUUID().toString(), type, payload);

            if (ms == null) {
                // System.out.println("Without ms");
                JobQueue.push(job);
            } else {
                // System.out.println("With ms");
                JobQueue.push(job, ms);
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
