package backend;

import model.Alert;
import model.Event;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Deterministic default rule set preserving TaskX's baseline classification behavior
 * without random alert dropping.
 */
public final class DefaultDetectionRules {
    private DefaultDetectionRules() {
    }

    public static List<DetectionRule> all() {
        return List.of(
            DefaultDetectionRules::failedLoginRule,
            DefaultDetectionRules::sensitiveFileAccessRule,
            DefaultDetectionRules::shellExecutionRule,
            DefaultDetectionRules::networkConnectionRule
        );
    }

    public static Optional<Alert> failedLoginRule(Event event) {
        if (event == null || event.getType() == null || event.getDescription() == null) {
            return Optional.empty();
        }
        if ("LOGIN_ATTEMPT".equals(event.getType()) && event.getDescription().contains("Failed")) {
            return Optional.of(new Alert(
                "HIGH",
                event.getSourceIP(),
                event.getType(),
                "Brute force suspicion: " + event.getDescription()
            ));
        }
        return Optional.empty();
    }

    public static Optional<Alert> sensitiveFileAccessRule(Event event) {
        if (event == null || event.getType() == null || event.getDescription() == null) {
            return Optional.empty();
        }
        if ("FILE_ACCESS".equals(event.getType()) && event.getDescription().contains("/etc/shadow")) {
            return Optional.of(new Alert(
                "HIGH",
                event.getSourceIP(),
                event.getType(),
                "Sensitive file access: " + event.getDescription()
            ));
        }
        return Optional.empty();
    }

    public static Optional<Alert> shellExecutionRule(Event event) {
        if (event == null || event.getType() == null || event.getDescription() == null) {
            return Optional.empty();
        }
        if ("PROCESS_START".equals(event.getType())) {
            String descLower = event.getDescription().toLowerCase(Locale.ROOT);
            if (descLower.contains("powershell") || descLower.contains("cmd")) {
                return Optional.of(new Alert(
                    "MEDIUM",
                    event.getSourceIP(),
                    event.getType(),
                    "Shell execution detected: " + event.getDescription()
                ));
            }
        }
        return Optional.empty();
    }

    public static Optional<Alert> networkConnectionRule(Event event) {
        if (event == null || event.getType() == null || event.getDescription() == null) {
            return Optional.empty();
        }
        if ("NETWORK_CONNECTION".equals(event.getType())) {
            return Optional.of(new Alert(
                "LOW",
                event.getSourceIP(),
                event.getType(),
                "External connection: " + event.getDescription()
            ));
        }
        return Optional.empty();
    }
}
