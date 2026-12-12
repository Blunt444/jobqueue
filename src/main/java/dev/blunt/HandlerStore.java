package dev.blunt;

import java.util.Map;
import java.util.function.Consumer;

import redis.clients.jedis.Jedis;

public class HandlerStore {

    public static final String handlersKey = "handler:handlers";

    public static String encode(String type, String consumer) {
        String encodedString = type + "\t" + consumer;

        return encodedString;
    }

    public static void save(String type, String consumer) {
        try (Jedis j = JobQueue.pool.getResource()) {

            if (j.hget(handlersKey, type) != null) {
                j.hset(handlersKey, type, consumer);
                System.out.println("Updated handler. Handler Type: " + type);
            } else {
                j.hset(handlersKey, type, consumer);
                System.out.println("Added a new handler. Handler Type: " + type);
            }
        }
    }

    public static boolean delete(String type) {
        try (Jedis j = JobQueue.pool.getResource()) {
            Object result = j.hdel(handlersKey, type);

            return ((Number) result).longValue() == 1;
        }
    }

    public static Consumer<Job> decode(String consumerString) {

        try {
            // String[] parts = encodedString.split("\t", 2);

            // if (parts.length != 2) {
            // throw new IllegalArgumentException("The Handler is invalid. Handler: " +
            // encodedString);
            // }

            // String type = parts[1];
            // String consumerString = parts[2];

            Consumer<Job> consumer = (job) -> CommandRunner.run(consumerString, job);
            return consumer;

        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid command");
        }
    }

    public static Map<String, String> loadAll() {
        try (Jedis j = JobQueue.pool.getResource()) {
            return j.hgetAll(handlersKey);
        }
    }

}
