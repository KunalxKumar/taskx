package backend;

import model.Event;
import util.AppLogger;

import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Collects events from an {@link EventSource} and publishes them to a {@link BlockingQueue}.
 */
public class EventCollector implements Runnable {
    private static final Logger LOGGER = AppLogger.getLogger(EventCollector.class);

    private final BlockingQueue<Event> queue;
    private final EventSource eventSource;
    private final AtomicBoolean running = new AtomicBoolean(true);

    /**
     * Demonstration-mode constructor backed by {@link SimulatedEventSource}.
     */
    public EventCollector(BlockingQueue<Event> queue) {
        this(queue, new SimulatedEventSource());
    }

    public EventCollector(BlockingQueue<Event> queue, EventSource eventSource) {
        this.queue = Objects.requireNonNull(queue, "queue must not be null");
        this.eventSource = Objects.requireNonNull(eventSource, "eventSource must not be null");
    }

    public void stop() {
        running.set(false);
    }

    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void run() {
        LOGGER.info("EventCollector started using " + eventSource.getClass().getSimpleName() + ".");
        try {
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                Event event = eventSource.nextEvent();
                if (event == null) {
                    continue;
                }
                queue.put(event);
                LOGGER.log(Level.FINE, "Collected event: {0}", event);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "EventCollector encountered an unexpected error", e);
        } finally {
            running.set(false);
            try {
                eventSource.close();
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "Failed to close EventSource cleanly", e);
            }
            LOGGER.info("EventCollector stopped.");
        }
    }
}
