package dev.blunt.cli;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import dev.blunt.CronExpression;
import dev.blunt.Job;
import dev.blunt.Schedule;
import dev.blunt.ScheduleStore;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "schedule", subcommands = { ScheduleCommand.AddCommand.class, ScheduleCommand.ListCommand.class,
        ScheduleCommand.RemoveCommand.class })
public class ScheduleCommand implements Runnable {

    @Command(name = "add")
    public static class AddCommand implements Runnable {
        @Option(names = { "-c", "--cron" }, required = true)
        String cron;
        @Option(names = { "-t", "--type" }, required = true)
        String type;
        @Option(names = { "-p", "--payload" }, required = true)
        String payload;

        @Override
        public void run() {
            try {
                CronExpression cronExpression = CronExpression.parse(cron);
                Job job = new Job(UUID.randomUUID().toString(), type, payload);

                Schedule schedule = new Schedule(cronExpression, job);
                ScheduleStore.save(schedule);
                System.out.println("Successfully registered the schedule. Schedule Id: " + schedule.getScheduleId());

            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    @Command(name = "list")
    public static class ListCommand implements Runnable {

        @Option(names = { "-l", "--limit" }, defaultValue = "10")
        int size;
        @Option(names = { "-t", "--type" })
        String sortType = "id";
        @Option(names = { "-m", "--mode" })
        String sortMode = "desc";

        private void peek(List<Schedule> schedules, int size) {
            for (int i = 0; i < size; i++) {
                Schedule schedule = schedules.get(i);
                Job job = schedule.getJob();
                String lastFiredAt = ScheduleStore.getLastFired(schedule) == null ? "never" : ScheduleStore.getLastFired(schedule).toString();
                System.out.printf("%-36s %-15s %-15s %-15s %-15s %-15s\n", schedule.getScheduleId(),
                        schedule.getCronExpression().getExpression(), job.type(), job.payload(),
                        schedule.getCreatedAt(), lastFiredAt);
            }
        }

        @Override
        public void run() {

            if (size <= 0) {
                System.out.println("Size must be atleast 1");
                return;
            }

            List<Schedule> schedules = ScheduleStore.loadAll();

            if(schedules.isEmpty()){
                System.out.println("No Schedules");
                return;
            }

            int limit = Math.min(size, schedules.size());

            if (sortType.equalsIgnoreCase("id")) {
                if (sortMode.equalsIgnoreCase("desc")) {
                    schedules.sort(Comparator.comparing(Schedule::getScheduleId).reversed());
                    peek(schedules, limit);
                } else if (sortMode.equalsIgnoreCase("asc")) {
                    schedules.sort(Comparator.comparing(Schedule::getScheduleId));
                    peek(schedules, limit);
                } else {
                    System.out.println("Invalid sort mode. Use 'asc' or 'desc'");
                }
            } else if (sortType.equalsIgnoreCase("createdat")) {
                if (sortMode.equalsIgnoreCase("desc")) {
                    schedules.sort(Comparator.comparing(Schedule::getCreatedAt).thenComparing(Schedule::getScheduleId)
                            .reversed());
                    peek(schedules, limit);
                } else if (sortMode.equalsIgnoreCase("asc")) {
                    schedules.sort(Comparator.comparing(Schedule::getCreatedAt).thenComparing(Schedule::getScheduleId));
                    peek(schedules, limit);
                } else {
                    System.out.println("Invalid sort mode. Use 'asc' or 'desc'");
                }
            } else {
                System.out.println("Invalid sort type '" + sortType + "' Use 'id' or 'createdat' as value");
            }
        }
    }

    @Command(name = "remove")
    public static class RemoveCommand implements Runnable {

        @Option(names = { "-i", "--id" }, required = true)
        String id;

        @Override
        public void run() {
            boolean result = ScheduleStore.delete(id);

            if (result) {
                System.out.println("Deleted schedule with ID: " + id);
            } else {
                System.out.println("Failed to delete (or) Invalid schedule id. ID: " + id);
            }
        }
    }

    @Override
    public void run() {
        System.out.println("Use schedule add | schedule list | schedule remove");
    }

}
