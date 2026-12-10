package dev.blunt;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

public class JobQueue {

    public static final JedisPool pool = new JedisPool("localhost", 6379);

    public static final String readyKey = "jobs";
    public static final String delayKey = "jobs:delayed";
    public static final String activeKey = "jobs:active";
    public static final String retryKey = "jobs:retry";
    public static final String deadKey = "jobs:dead";
    public static final String attemptsKey = "jobs:attempts";

    private static final String claimScript = loadScript("lua/claim.lua");
    private static final String requeueScript = loadScript("lua/requeue.lua");
    private static final String ackScript = loadScript("lua/ack.lua");
    private static final String retryScript = loadScript("lua/retry.lua");
    private static final String renewLeaseScript = loadScript("lua/renewLease.lua");
    private static final String promoteDelayedScript = loadScript("lua/promoteDelayed.lua");
    private static final String retryDeadScript = loadScript("lua/retryDead.lua");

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

    public static Map<String, Long> stats() {

        try (Jedis j = pool.getResource()) {
            Map<String, Long> stats = new LinkedHashMap<>();

            stats.put("Waiting", j.llen(readyKey));
            stats.put("Scheduled", j.zcard(delayKey));
            stats.put("Running", j.zcard(activeKey));
            stats.put("Retrying", j.zcard(retryKey));
            stats.put("Dead", j.llen(deadKey));

            return stats;
        }
    }

    public static List<Job> peek(String state, int limit) {
        try (Jedis j = pool.getResource()) {
            List<String> raw = switch (state.toLowerCase()) {
                case "waiting" -> j.lrange(readyKey, -limit, -1);
                case "scheduled" -> j.zrange(delayKey, 0, limit - 1);
                case "running" -> j.zrange(activeKey, 0, limit - 1);
                case "retrying" -> j.zrange(retryKey, 0, limit - 1);
                case "dead" -> j.lrange(deadKey, 0, limit - 1);
                default -> throw new IllegalArgumentException(
                        "Unkown state: " + state + " Use waiting, scheduled, running, retrying or dead.");
            };

            return raw.stream().map(JobQueue::decode).toList();
        }
    }

    public static String encode(Job job) {
        String encodedString = job.id() + "\t" + job.type() + "\t" + job.maxAttempts() + "\t" + job.payload();
        return encodedString;
    }

    public static Job decode(String encodedString) {
        String[] decodedString = encodedString.split("\t", 4);
        Job job = new Job(decodedString[0], decodedString[1], decodedString[3], 0, Integer.parseInt(decodedString[2]));
        return job;
    }

    public static boolean retryDead(String id) {
        try (Jedis j = pool.getResource()) {
            // for (int i = 0; i < j.llen(deadKey); i++) {
            // Job job = decode(j.lindex(deadKey, i));

            // if (job.id().equals(id)) {
            // push(job);
            // j.lrem(deadKey, 1, encode(job));
            // return;
            // }
            // }
            Object result = j.eval(retryDeadScript, List.of(deadKey, readyKey), List.of(id));

            return ((Number) (result)).longValue() == 1;
        }
    }

    public static boolean push(Job job) {
        try (Jedis j = pool.getResource()) {
            j.lpush(readyKey, encode(job));
            return true;
        }
    }

    public static boolean push(Job job, long ms) {
        try (Jedis j = pool.getResource()) {
            long delayMs = System.currentTimeMillis() + ms;
            j.zadd(delayKey, delayMs, encode(job));
            return true;
        }
    }

    public static Job poll() {
        try (Jedis j = pool.getResource()) {
            String encodedString = j.rpop("jobs");

            if (encodedString == null) {
                return null;
            }

            return decode(encodedString);
        }
    }

    public static ClaimedJob claim(long leaseMs) {
        try (Jedis j = pool.getResource()) {

            Object result = j.eval(
                    claimScript,
                    java.util.List.of(readyKey, activeKey, attemptsKey),
                    java.util.List.of(String.valueOf(leaseMs)));

            if (result == null) {
                return null;
            }

            List<?> values = (List<?>) result;

            String encodedJob = (String) values.get(0);
            long fencingToken = Long.parseLong((String) values.get(1));

            return new ClaimedJob(decode(encodedJob), fencingToken);

        }
    }

    public static long requeueExpired() {
        int batchSize = 100;
        int cap = 50000;
        int base = 1000;
        try (Jedis j = pool.getResource()) {

            Object result = j.eval(
                    requeueScript,
                    java.util.List.of(retryKey, activeKey, attemptsKey, deadKey),
                    java.util.List.of(String.valueOf(batchSize), String.valueOf(cap), String.valueOf(base)));

            return ((Number) result).longValue();
        }
    }

    public static long retryJobs() {
        int batchSize = 100;
        try (Jedis j = pool.getResource()) {
            Object result = j.eval(
                    retryScript,
                    java.util.List.of(readyKey, retryKey),
                    java.util.List.of(String.valueOf(batchSize)));

            return ((Number) result).longValue();
        }
    }

    public static boolean ack(Job job, long fencingToken) {
        try (Jedis j = pool.getResource()) {
            String jobEncode = encode(job);

            Object result = j.eval(
                    ackScript,
                    java.util.List.of(activeKey, attemptsKey),
                    java.util.List.of(jobEncode, String.valueOf(fencingToken)));

            return ((Number) result).longValue() == 1;
        }
    }

    public static boolean renewLease(long ms, Job job) {
        try (Jedis j = pool.getResource()) {
            Object result = j.eval(
                    renewLeaseScript,
                    java.util.List.of(activeKey),
                    java.util.List.of(String.valueOf(ms), encode(job)));

            return ((Number) result).longValue() == 1;
        }
    }

    public static long promoteDelayedJobs() {
        int batchSize = 100;
        try (Jedis j = pool.getResource()) {
            Object result = j.eval(
                    promoteDelayedScript,
                    java.util.List.of(readyKey, delayKey),
                    java.util.List.of(String.valueOf(batchSize)));

            return ((Number) result).longValue();
        }
    }
}
