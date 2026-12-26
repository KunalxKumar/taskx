package backend;

import model.Alert;
import model.Event;

import java.util.Optional;

/**
 * Deterministic detection rule evaluated against an incoming {@link Event}.
 */
@FunctionalInterface
public interface DetectionRule {
    Optional<Alert> evaluate(Event event);
}
