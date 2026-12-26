package backend;

import model.Event;

/**
 * Abstraction for event telemetry sources.
 * Phase 1 ships with {@link SimulatedEventSource} for demonstration mode;
 * Phase 3 will introduce real Windows telemetry implementations.
 */
public interface EventSource extends AutoCloseable {
    Event nextEvent() throws InterruptedException;

    @Override
    default void close() {
        // Optional resource cleanup for real telemetry collectors.
    }
}
