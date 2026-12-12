package dev.blunt;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import dev.blunt.cli.Tokenizer;

public class CommandRunner {
    public static void run(String commandLine, Job job) {

        if (!"true".equalsIgnoreCase(System.getenv("JOBQUEUE_ALLOW_COMMANDS"))) {
            throw new IllegalStateException(
                    "Command handlers are disabled in this worker. Set JOBQUEUE_ALLOW_COMMANDS=true to enable them");
        }

        String[] tokens = Tokenizer.tokenize(commandLine).toArray(new String[0]);

        if (tokens.length == 0) {
            throw new IllegalArgumentException("Handler command is empty");
        }

        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            tokens[i] = switch (token.toLowerCase()) {
                case "{payload}" -> job.payload();
                case "{id}" -> job.id();
                case "{type}" -> job.type();
                case "{attempts}" -> job.attempts() + "";
                case "{maxattempts}" -> job.maxAttempts() + "";
                default -> token;
            };
        }

        ProcessBuilder pb = new ProcessBuilder(tokens);
        Map<String, String> env = pb.environment();

        String home = System.getenv("JOBQUEUE_HOME");
        if(home == null){
            home = Path.of("").toAbsolutePath().toString();
        }

        Path path = Paths.get(home);
        pb.directory(path.toFile());
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);

        env.put("JOB_ID", job.id());
        env.put("JOB_TYPE", job.type());
        // env.put("JOB_PAYLOAD", job.payload());
        env.put("JOB_ATTEMPTS", job.attempts() + "");
        env.put("JOB_MAX_ATTEMPTS", job.maxAttempts() + "");

        Process process;

        long timeout = 300;

        String value = System.getenv("JOBQUEUE_COMMAND_TIMEOUT_SECONDS");

        if (value != null && !value.isEmpty()) {
            try {
                long parsed = Long.parseLong(value.trim());
                if (parsed > 0)
                    timeout = parsed;
            } catch (NumberFormatException e) {
            }
        }

        try {
            process = pb.start();
        } catch (IOException e) {
            throw new RuntimeException("Cannot run '" + tokens[0]
                    + "': is it installed and on PATH? (" + e.getMessage() + ")", e);
        }

        try (OutputStream os = process.getOutputStream()) {
            os.write(job.payload().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
        }

        try {
            if (!process.waitFor(timeout, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new RuntimeException("Command timed out after " + timeout + "s: " + commandLine);
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while running: " + commandLine, e);
        }

        int exitCode = process.exitValue();

        if (exitCode != 0) {
            throw new RuntimeException("Command exited with code " + exitCode + ": " + commandLine);
        }
    }
}
