package backend;

import model.Event;

import java.util.Random;

/**
 * Demonstration-mode {@link EventSource} that produces synthetic security events.
 * Does NOT capture real OS or Windows Event Log telemetry.
 */
public class SimulatedEventSource implements EventSource {
    private static final String[] EVENT_TYPES = {
        "LOGIN_ATTEMPT", "FILE_ACCESS", "NETWORK_CONNECTION", "PROCESS_START"
    };
    private static final String[] IPS = {
        "192.168.1.10", "10.0.0.5", "172.16.0.2", "8.8.8.8"
    };

    private final Random random;
    private final long minDelayMs;
    private final long maxDelayMs;

    public SimulatedEventSource() {
        this(new Random(), 2000L, 5000L);
    }

    public SimulatedEventSource(Random random, long minDelayMs, long maxDelayMs) {
        if (minDelayMs < 0 || maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("Invalid delay range: " + minDelayMs + ".." + maxDelayMs);
        }
        this.random = random;
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
    }

    @Override
    public Event nextEvent() throws InterruptedException {
        long spread = maxDelayMs - minDelayMs;
        long delay = minDelayMs + (spread > 0 ? Math.abs(random.nextLong()) % (spread + 1) : 0);
        if (delay > 0) {
            Thread.sleep(delay);
        }

        String type = EVENT_TYPES[random.nextInt(EVENT_TYPES.length)];
        String ip = IPS[random.nextInt(IPS.length)];
        String description = generateDescription(type);
        return new Event(type, description, ip);
    }

    private String generateDescription(String type) {
        return switch (type) {
            case "LOGIN_ATTEMPT" -> random.nextBoolean()
                ? "Successful login for user admin"
                : "Failed login attempt for user root";
            case "FILE_ACCESS" -> "Accessed /etc/shadow";
            case "NETWORK_CONNECTION" -> "Connection established to port 443";
            case "PROCESS_START" -> "Started process: " + (random.nextBoolean() ? "cmd.exe" : "powershell.exe");
            default -> "Generic system event";
        };
    }
}
