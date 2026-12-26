package backend;

import model.Alert;
import model.Event;
import util.AppLogger;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Deterministic event analyzer backed by configurable {@link DetectionRule} instances.
 */
public class Analyzer implements Runnable {
    private static final Logger LOGGER = AppLogger.getLogger(Analyzer.class);

    private final BlockingQueue<Event> queue;
    private final AlertStorage storage;
    private final List<DetectionRule> rules;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public Analyzer(BlockingQueue<Event> queue, AlertStorage storage) {
        this(queue, storage, DefaultDetectionRules.all());
    }

    public Analyzer(BlockingQueue<Event> queue, AlertStorage storage, List<DetectionRule> rules) {
        this.queue = Objects.requireNonNull(queue, "queue must not be null");
        this.storage = Objects.requireNonNull(storage, "storage must not be null");
        this.rules = List.copyOf(Objects.requireNonNull(rules, "rules must not be null"));
    }

    public void stop() {
        running.set(false);
    }

    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void run() {
        LOGGER.info("Analyzer started with " + rules.size() + " detection rule(s).");
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                Event event = queue.take();
                analyze(event);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (RuntimeException e) {
                LOGGER.log(Level.SEVERE, "Unexpected error while analyzing event", e);
            }
        }
        running.set(false);
        LOGGER.info("Analyzer stopped.");
    }

    /**
     * Evaluates an event deterministically against all configured rules.
     *
     * @return the generated {@link Alert}, or {@link Optional#empty()} if no rule matched.
     */
    public Optional<Alert> evaluateEvent(Event event) {
        if (event == null) {
            return Optional.empty();
        }
        for (DetectionRule rule : rules) {
            Optional<Alert> match = rule.evaluate(event);
            if (match.isPresent()) {
                return match;
            }
        }
        return Optional.empty();
    }

    public Optional<Alert> analyze(Event event) {
        Optional<Alert> alertOpt = evaluateEvent(event);
        alertOpt.ifPresent(alert -> {
            storage.save(alert);
            LOGGER.log(Level.INFO, "Alert generated: {0}", alert);
        });
        return alertOpt;
    }
}
