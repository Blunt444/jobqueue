package dev.blunt;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import redis.clients.jedis.Jedis;

public class ScheduleStore {

    public final static String lastFiredKey = "scheduler:last-fired";
    public final static String schedulesKey = "scheduler:schedules";
    private final static String scheduleFireScript = loadScript("lua/scheduleFire.lua");
    private final static String advanceCursorScript = loadScript("lua/advanceCursor.lua");

    private static String loadScript(String resource) {
        try (InputStream in = JobQueue.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("lua script not found");
            }

            return new String(in.readAllBytes(), StandardCharsets.UTF_8);

        } catch (IOException e) {
            throw new IllegalStateException("Couldn't laod lua scripts");
        }
    }

    public static String encode(Schedule schedule) {
        Job scheduleJob = schedule.getJob();
        String encodedString = schedule.getScheduleId() + "\t" + schedule.getCronExpression().getExpression() + "\t"
                + schedule.getCreatedAt() + "\t" + scheduleJob.type() + "\t" + scheduleJob.maxAttempts()
                + "\t" + scheduleJob.payload();

        return encodedString;
    }

    public static void save(Schedule schedule) {
        try (Jedis j = JobQueue.pool.getResource()) {
            j.hset(schedulesKey, schedule.getScheduleId(), encode(schedule));
        }
    }

    public static boolean delete(String scheduleId) {
        try (Jedis j = JobQueue.pool.getResource()) {
            Object result = j.hdel(schedulesKey, scheduleId);
            deleteCursor(scheduleId);
            // System.out.println("Successfully deleted a schedule with id: " + scheduleId);
            return ((Number) result).longValue() == 1;
        }
    }

    public static List<Schedule> loadAll() {
        try (Jedis j = JobQueue.pool.getResource()) {

            List<Schedule> schedules = new ArrayList<>();
            for (Map.Entry<String, String> entry : j.hgetAll(schedulesKey).entrySet()) {
                try {
                    schedules.add(decode(entry.getValue()));
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }

            return schedules;
        }
    }

    public static Schedule decode(String scheduleExpression) {
        String[] parts = scheduleExpression.split("\t", 6);

        if (parts.length != 6) {
            throw new IllegalArgumentException("Bad Schedule Expression: " + scheduleExpression);
        }

        try {
            // CronExpression cronExpression = new CronExpression();
            Job job = new Job(UUID.randomUUID().toString(), parts[3], parts[5], 0, Integer.parseInt(parts[4]));
            Schedule schedule = new Schedule(parts[0], CronExpression.parse(parts[1]), job,
                    LocalDateTime.parse(parts[2]));
            return schedule;
        } catch (Exception e) {
            throw new IllegalArgumentException("Bad schedule expression: " + scheduleExpression);
        }
    }

    public static void fire(Schedule schedule, LocalDateTime dateTime, LeaderLock leaderLock) {
        try (Jedis j = JobQueue.pool.getResource()) {
            Job scheduleJob = schedule.getJob();
            Object result = j.eval(
                    scheduleFireScript,
                    List.of(lastFiredKey, JobQueue.readyKey, LeaderLock.leaderKey),
                    List.of(schedule.getScheduleId(), dateTime.toString(),
                            JobQueue.encode(new Job(UUID.randomUUID().toString(), scheduleJob.type(),
                                    scheduleJob.payload(), scheduleJob.attempts(), scheduleJob.maxAttempts())),
                            leaderLock.getOwnerId()));
        }
    }

    public static LocalDateTime getLastFired(Schedule schedule) {
        try (Jedis j = JobQueue.pool.getResource()) {
            String result = j.get(lastFiredKey + ":" + schedule.getScheduleId());

            if (result == null) {
                return null;
            }

            return LocalDateTime.parse(result);
        }
    }

    public static LocalDateTime getLastFired(String scheduleId) {
        try (Jedis j = JobQueue.pool.getResource()) {
            String result = j.get(lastFiredKey + ":" + scheduleId);

            if (result == null) {
                return null;
            }
            return LocalDateTime.parse(result);
        }
    }

    public static void advanceCursor(Schedule schedule, LocalDateTime candidate, LeaderLock leaderLock) {
        try (Jedis j = JobQueue.pool.getResource()) {
            Object result = j.eval(
                    advanceCursorScript,
                    List.of(lastFiredKey, LeaderLock.leaderKey),
                    List.of(schedule.getScheduleId(), candidate.toString(), leaderLock.getOwnerId()));
        }
    }

    public static void deleteCursor(String scheduleId) {
        try (Jedis j = JobQueue.pool.getResource()) {
            j.del(lastFiredKey + ":" + scheduleId);
        }
    }

}
