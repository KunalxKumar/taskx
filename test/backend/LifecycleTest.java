package backend;

import model.Alert;
import model.Event;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LifecycleTest {

    @TempDir
    Path tempDir;

    @Test
    void eventCollectorAndAnalyzerShutDownCleanlyAndCloseSource() throws InterruptedException {
        AtomicBoolean closed = new AtomicBoolean(false);
        EventSource fastSource = new EventSource() {
            @Override
            public Event nextEvent() throws InterruptedException {
                Thread.sleep(20);
                return new Event("NETWORK_CONNECTION", "Connection established to port 443", "8.8.8.8");
            }

            @Override
            public void close() {
                closed.set(true);
            }
        };

        BlockingQueue<Event> queue = new LinkedBlockingQueue<>();
        FileAlertStorage storage = new FileAlertStorage(tempDir.resolve("alerts.log"));
        EventCollector collector = new EventCollector(queue, fastSource);
        Analyzer analyzer = new Analyzer(queue, storage);

        Thread collectorThread = new Thread(collector, "test-collector");
        Thread analyzerThread = new Thread(analyzer, "test-analyzer");
        collectorThread.start();
        analyzerThread.start();

        // Allow at least one event to flow through the pipeline
        Thread.sleep(120);

        collector.stop();
        analyzer.stop();
        collectorThread.interrupt();
        analyzerThread.interrupt();

        collectorThread.join(3000);
        analyzerThread.join(3000);

        assertFalse(collectorThread.isAlive(), "EventCollector thread should terminate on stop + interrupt");
        assertFalse(analyzerThread.isAlive(), "Analyzer thread should terminate on stop + interrupt");
        assertFalse(collector.isRunning());
        assertFalse(analyzer.isRunning());
        assertTrue(closed.get(), "EventSource.close() must be called on collector shutdown");
        assertTrue(!storage.loadAll().isEmpty(), "At least one deterministic LOW alert should be persisted");
        for (Alert alert : storage.loadAll()) {
            assertTrue("LOW".equals(alert.getSeverity()));
        }
    }
}
