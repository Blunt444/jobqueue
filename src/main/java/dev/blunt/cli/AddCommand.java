package dev.blunt.cli;

import java.util.UUID;

import dev.blunt.Job;
import dev.blunt.JobQueue;
import picocli.CommandLine;

@CommandLine.Command(name = "add")
public class AddCommand implements Runnable {
    // @CommandLine.Parameters(index = "0")
    // String id;
    @CommandLine.Parameters(index = "0")
    String type;
    @CommandLine.Parameters(index = "1")
    String payload;

    @CommandLine.Parameters(index = "2", arity = "0..1")
    String ms;

    @Override
    public void run() {
        System.out.println("Payload: " + payload);
        Job job = new Job(UUID.randomUUID().toString(), type, payload);

        if (ms == null) {
            System.out.println("Without ms");
            JobQueue.push(job);
        } else {
            System.out.println("With ms");
            JobQueue.push(job, Long.parseLong(ms));
        }
    }
}
