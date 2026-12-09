package dev.blunt;

public record Job(String id, String type, String payload, int attempts, int maxAttempts) {

    public Job {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Job type can't be empty");
        } else if (type.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Job type can't contain space or tabs: " + type);
        } else if (payload == null || payload.isBlank()) {
            throw new IllegalArgumentException("Payload can't be empty");
        }
    }

    public Job(String id, String type, String payload) {
        this(id, type, payload, 0, 3);
    }
}
