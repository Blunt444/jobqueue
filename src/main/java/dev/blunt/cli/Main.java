package dev.blunt.cli;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(name = "JobQueue", subcommands = { AddCommand.class, StatsCommand.class, ListCommand.class,
        WorkerCommand.class, ScheduleCommand.class, HandlerCommand.class })
public class Main implements Runnable {

    public static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        CommandLine commandLine = new CommandLine(new Main());
        Pattern pattern = Pattern.compile("\"([^\"]*)\"|(\\S+)");

        while (true) {
            System.out.print("JobQueue> ");

            String command = sc.nextLine();

            if (command.isBlank() || command.isEmpty()) {
                continue;
            }

            if (command.equalsIgnoreCase("exit") || command.equalsIgnoreCase("quit")) {
                break;
            }

            List<String> list = new ArrayList<>();
            Matcher m = pattern.matcher(command);

            while (m.find()) {
                if (m.group(1) != null) {
                    if (!m.group(1).isBlank() || !m.group(1).isEmpty())
                        list.add(m.group(1));
                } else {
                    if (!m.group(2).isBlank() || !m.group(2).isEmpty())
                        list.add(m.group(2));
                }
            }

            String[] tokens = list.toArray(new String[0]);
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
