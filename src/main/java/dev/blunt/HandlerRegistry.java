package dev.blunt;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import redis.clients.jedis.Jedis;

public class HandlerRegistry {

    private final static Map<String, Consumer<Job>> handlers = new ConcurrentHashMap<>();
    private final static Set<String> reportIds = new HashSet<>();

    public static void register(String type, Consumer<Job> handler) {

        if (type.isBlank() || type.isEmpty()) {
            System.out.println("Type can't be empty");
            return;
        } else if (type.chars().anyMatch(Character::isWhitespace)) {
            System.out.println("Type shouldn't have space or tabs: " + type);
            return;
        }

        handlers.put(type, handler);
    }

    public static boolean delete(String type) {
        return handlers.remove(type) == null ? false : true;
    }

    public static Consumer<Job> getHandler(String type) {
        return handlers.get(type);
    }

    public static void syncHandlers() {
        try (Jedis j = JobQueue.pool.getResource()) {
            Set<String> ids = new HashSet<>();
            for (Map.Entry<String, String> entry : HandlerStore.loadAll().entrySet()) {
                String type = entry.getKey();
                String consumerString = entry.getValue();

                if (consumerString.isBlank() || consumerString.isEmpty()) {
                    if (!reportIds.contains(type)) {
                        System.out.println(
                                "Command is empty for handler. Please delete the handler. Handler name: " + type);
                        reportIds.add(type);
                    }
                    continue;
                } else {
                    if (reportIds.contains(type))
                        reportIds.remove(type);
                }

                Consumer<Job> consumer = HandlerStore.decode(consumerString);
                ids.add(entry.getKey());

                register(type, consumer);
            }

            for (Map.Entry<String, Consumer<Job>> entry : handlers.entrySet()) {
                if (!ids.contains(entry.getKey())) {
                    delete(entry.getKey());
                }
            }
        }
    }

    public static void clear() {
        handlers.clear();
    }
}
