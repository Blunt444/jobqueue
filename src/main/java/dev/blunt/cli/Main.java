package dev.blunt.cli;

import java.util.Scanner;

import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(name = "JobQueue", subcommands = { AddCommand.class, StatsCommand.class, ListCommand.class,
        WorkerCommand.class, ScheduleCommand.class, HandlerCommand.class, DeadCommand.class })
public class Main implements Runnable {

    public static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        CommandLine commandLine = new CommandLine(new Main());

        while (true) {
            System.out.print("JobQueue> ");

            String command = sc.nextLine();

            if (command.isBlank() || command.isEmpty()) {
                continue;
            }

            if (command.equalsIgnoreCase("exit") || command.equalsIgnoreCase("quit")) {
                break;
            }

            String[] tokens = Tokenizer.tokenize(command).toArray(new String[0]);
            commandLine.execute(tokens);
        }

        System.exit(0);
    }

    public static void printProjectName() {
        System.out.print("JobQueue> ");
    }

    @Override
    public void run() {

    }
}
