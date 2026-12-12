package dev.blunt.cli;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import dev.blunt.HandlerStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "handler", subcommands = { HandlerCommand.AddCommand.class, HandlerCommand.ListCommand.class,
        HandlerCommand.RemoveCommand.class })
public class HandlerCommand implements Runnable {

    @Command(name = "add")
    public static class AddCommand implements Runnable {

        @Option(names = { "-t", "--type" }, required = true)
        String type;
        @Option(names = { "-c", "--consumer" }, required = true)
        String consumer;

        @Override
        public void run() {

            if (type.isBlank() || type.isEmpty()) {
                System.out.println("Type can't be empty");
                return;
            } else if (type.chars().anyMatch(Character::isWhitespace)) {
                System.out.println("Type shouldn't have space or tabs: " + type);
                return;
            }

            if(consumer.isBlank() || consumer.isEmpty()){
                System.out.println("Command is empty for handler. Handler name: " + type);
                return;
            }

            HandlerStore.save(type, consumer);
        }
    }

    @Command(name = "remove")
    public static class RemoveCommand implements Runnable {
        @Option(names = { "-t", "--type" }, required = true)
        String type;

        @Override
        public void run() {
            boolean deleted = HandlerStore.delete(type);

            if (deleted) {
                System.out.println("Successfully removed " + type + " handler from handlers");
            } else {
                System.out.println("Failed to delete " + type + " handler");
            }
        }
    }

    @Command(name = "list")
    public static class ListCommand implements Runnable {
        @Option(names = { "-l", "--l" }, defaultValue = "10")
        int size;
        @Option(names = { "-m", "--mode" })
        String sortMode = "desc";

        private void peek(List<Map.Entry<String, String>> handlers, int limit) {
            for (int i = 0; i < limit; i++) {
                Map.Entry<String, String> handler = handlers.get(i);
                System.out.printf("%-10s %s\n", handler.getKey(), handler.getValue());
            }
        }

        @Override
        public void run() {
            if (size < 1) {
                System.out.println("Size must atleast be 1");
                return;
            }

            List<Map.Entry<String, String>> handlers = new ArrayList<>(HandlerStore.loadAll().entrySet());

            if (handlers.isEmpty()) {
                System.out.println("No Handlers");
                return;
            }

            int limit = Math.min(size, handlers.size());

            if (sortMode.equalsIgnoreCase("desc")) {
                handlers.sort(Map.Entry.comparingByKey(Comparator.reverseOrder()));
                peek(handlers, limit);
            } else if (sortMode.equalsIgnoreCase("asc")) {
                handlers.sort(Map.Entry.comparingByKey());
                peek(handlers, limit);
            } else {
                System.out.println("Invalid sort mode. Use 'asc' or 'desc'");
            }

        }
    }

    @Override
    public void run() {
        System.out.println("Use handler add | handler list | handler remove");
    }
}
