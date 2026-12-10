package dev.blunt.cli;

import dev.blunt.JobQueue;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "dead")
public class DeadCommand implements Runnable {

    @Option(names = { "-i", "--id" }, required = true)
    String id;

    @Override
    public void run() {

        if (JobQueue.retryDead(id)) {
            System.out.println("Requeued Dead job back into waiting.");
        } else {
            System.out.println("Failed to requeue Dead job back into waiting(Retried or Missing ID).");
        }
    }
}
