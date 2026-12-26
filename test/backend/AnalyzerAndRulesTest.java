package backend;

import model.Alert;
import model.Event;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalyzerAndRulesTest {

    private static class InMemoryAlertStorage implements AlertStorage {
        final List<Alert> saved = new ArrayList<>();

        @Override
        public synchronized void save(Alert alert) {
            saved.add(alert);
        }

        @Override
        public synchronized List<Alert> loadAll() {
            return new ArrayList<>(saved);
        }

        @Override
        public synchronized void clear() {
            saved.clear();
        }
    }

    @Test
    void failedLoginProducesHighAlert() {
        Analyzer analyzer = new Analyzer(new LinkedBlockingQueue<>(), new InMemoryAlertStorage());
        Event event = new Event("LOGIN_ATTEMPT", "Failed login attempt for user root", "10.0.0.5");

        Optional<Alert> alert = analyzer.evaluateEvent(event);

        assertTrue(alert.isPresent());
        assertEquals("HIGH", alert.get().getSeverity());
        assertEquals("LOGIN_ATTEMPT", alert.get().getType());
        assertEquals("10.0.0.5", alert.get().getSourceIP());
        assertTrue(alert.get().getMessage().startsWith("Brute force suspicion:"));
    }

    @Test
    void successfulLoginDoesNotProduceAlert() {
        Analyzer analyzer = new Analyzer(new LinkedBlockingQueue<>(), new InMemoryAlertStorage());
        Event event = new Event("LOGIN_ATTEMPT", "Successful login for user admin", "192.168.1.10");

        assertTrue(analyzer.evaluateEvent(event).isEmpty());
    }

    @Test
    void sensitiveFileAccessProducesHighAlert() {
        Analyzer analyzer = new Analyzer(new LinkedBlockingQueue<>(), new InMemoryAlertStorage());
        Event event = new Event("FILE_ACCESS", "Accessed /etc/shadow", "172.16.0.2");

        Optional<Alert> alert = analyzer.evaluateEvent(event);

        assertTrue(alert.isPresent());
        assertEquals("HIGH", alert.get().getSeverity());
        assertTrue(alert.get().getMessage().contains("/etc/shadow"));
    }

    @Test
    void shellExecutionIsCaseInsensitiveAndMedium() {
        Analyzer analyzer = new Analyzer(new LinkedBlockingQueue<>(), new InMemoryAlertStorage());
        Event ps = new Event("PROCESS_START", "Started process: PowerShell.exe", "10.0.0.5");
        Event cmd = new Event("PROCESS_START", "Started process: cmd.exe", "10.0.0.5");

        assertEquals("MEDIUM", analyzer.evaluateEvent(ps).orElseThrow().getSeverity());
        assertEquals("MEDIUM", analyzer.evaluateEvent(cmd).orElseThrow().getSeverity());
    }

    @Test
    void lowSeverityNetworkAlertsAreNeverDroppedRandomly() {
        InMemoryAlertStorage storage = new InMemoryAlertStorage();
        Analyzer analyzer = new Analyzer(new LinkedBlockingQueue<>(), storage);
        Event networkEvent = new Event("NETWORK_CONNECTION", "Connection established to port 443", "8.8.8.8");

        int iterations = 100;
        for (int i = 0; i < iterations; i++) {
            Optional<Alert> result = analyzer.analyze(networkEvent);
            assertTrue(result.isPresent(), "LOW alert must be emitted deterministically on iteration " + i);
            assertEquals("LOW", result.get().getSeverity());
        }

        assertEquals(iterations, storage.loadAll().size());
    }

    @Test
    void customRuleCanBeInjectedIndependently() {
        InMemoryAlertStorage storage = new InMemoryAlertStorage();
        DetectionRule customRule = event -> "CUSTOM".equals(event.getType())
            ? Optional.of(new Alert("HIGH", event.getSourceIP(), event.getType(), "Custom match"))
            : Optional.empty();
        Analyzer analyzer = new Analyzer(new LinkedBlockingQueue<>(), storage, List.of(customRule));

        assertTrue(analyzer.analyze(new Event("OTHER", "ignored", "1.2.3.4")).isEmpty());
        assertTrue(analyzer.analyze(new Event("CUSTOM", "triggered", "1.2.3.4")).isPresent());
        assertEquals(1, storage.loadAll().size());
    }
}
