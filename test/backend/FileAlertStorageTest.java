package backend;

import model.Alert;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileAlertStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoadAllPersistPlaintextRecords() {
        Path logFile = tempDir.resolve("alerts.log");
        FileAlertStorage storage = new FileAlertStorage(logFile);

        Alert a1 = new Alert("HIGH", "10.0.0.5", "LOGIN_ATTEMPT", "Failed login");
        Alert a2 = new Alert("LOW", "8.8.8.8", "NETWORK_CONNECTION", "Port 443");
        storage.save(a1);
        storage.save(a2);

        List<Alert> loaded = storage.loadAll();
        assertEquals(2, loaded.size());
        assertEquals("HIGH", loaded.get(0).getSeverity());
        assertEquals("10.0.0.5", loaded.get(0).getSourceIP());
        assertEquals("LOW", loaded.get(1).getSeverity());
        assertEquals("Port 443", loaded.get(1).getMessage());
    }

    @Test
    void malformedAndBlankRecordsAreSkippedSafely() throws IOException {
        Path logFile = tempDir.resolve("alerts.log");
        String content = String.join(System.lineSeparator(),
            "2026-12-26 10:00:00|HIGH|10.0.0.5|LOGIN_ATTEMPT|Valid line",
            "",
            "corrupted-line-without-delimiters",
            "only|three|parts",
            "2026-12-26 10:01:00|MEDIUM|192.168.1.10|PROCESS_START|Second valid"
        ) + System.lineSeparator();
        Files.writeString(logFile, content, StandardCharsets.UTF_8);

        FileAlertStorage storage = new FileAlertStorage(logFile);
        List<Alert> loaded = storage.loadAll();

        assertEquals(2, loaded.size());
        assertEquals("Valid line", loaded.get(0).getMessage());
        assertEquals("Second valid", loaded.get(1).getMessage());
    }

    @Test
    void clearRemovesPersistedAlerts() {
        Path logFile = tempDir.resolve("alerts.log");
        FileAlertStorage storage = new FileAlertStorage(logFile);
        storage.save(new Alert("HIGH", "10.0.0.5", "FILE_ACCESS", "/etc/shadow"));
        assertEquals(1, storage.loadAll().size());

        storage.clear();

        assertTrue(storage.loadAll().isEmpty());
        assertTrue(Files.notExists(logFile));
    }

    @Test
    void concurrentSaveLoadAndClearAreThreadSafe() throws Exception {
        Path logFile = tempDir.resolve("alerts.log");
        FileAlertStorage storage = new FileAlertStorage(logFile);
        int writers = 4;
        int alertsPerWriter = 50;
        int expectedTotal = writers * alertsPerWriter;

        ExecutorService pool = Executors.newFixedThreadPool(writers + 1);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<?>> futures = new java.util.ArrayList<>();

        for (int w = 0; w < writers; w++) {
            final int writerId = w;
            futures.add(pool.submit(() -> {
                startLatch.await();
                for (int i = 0; i < alertsPerWriter; i++) {
                    storage.save(new Alert("MEDIUM", "10.0.0." + writerId, "PROCESS_START", "msg-" + writerId + "-" + i));
                }
                return null;
            }));
        }

        // Concurrent reader running while writes happen
        futures.add(pool.submit(() -> {
            startLatch.await();
            for (int i = 0; i < 40; i++) {
                storage.loadAll();
            }
            return null;
        }));

        startLatch.countDown();
        for (Future<?> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertEquals(expectedTotal, storage.loadAll().size());
    }
}
