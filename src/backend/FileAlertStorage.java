package backend;

import model.Alert;
import util.AppLogger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thread-safe, file-backed implementation of {@link AlertStorage}.
 *
 * <p><strong>Storage format (Phase 1):</strong> Plaintext UTF-8 pipe-delimited lines
 * ({@code timestamp|severity|sourceIP|type|message}) written to {@code data/alerts.log}.
 * Alerts are <em>not</em> encrypted in Phase 1. The legacy 0-byte {@code data/alerts.enc}
 * file in the repository is an unused placeholder; real AES-GCM encryption is planned for Phase 2.
 */
public class FileAlertStorage implements AlertStorage {
    private static final Logger LOGGER = AppLogger.getLogger(FileAlertStorage.class);
    private static final Path DEFAULT_FILE_PATH = Paths.get("data", "alerts.log");

    private final Path filePath;
    private final Object lock = new Object();

    public FileAlertStorage() {
        this(DEFAULT_FILE_PATH);
    }

    public FileAlertStorage(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "filePath must not be null");
        ensureParentDirectory();
    }

    public Path getFilePath() {
        return filePath;
    }

    private void ensureParentDirectory() {
        Path parent = filePath.toAbsolutePath().getParent();
        if (parent == null) {
            return;
        }
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to create alert storage directory: " + parent, e);
        }
    }

    @Override
    public void save(Alert alert) {
        if (alert == null) {
            LOGGER.warning("Ignored attempt to save a null alert.");
            return;
        }
        synchronized (lock) {
            ensureParentDirectory();
            try (BufferedWriter writer = Files.newBufferedWriter(
                    filePath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND);
                 PrintWriter out = new PrintWriter(writer)) {
                out.println(alert.toLogLine());
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Error saving alert to " + filePath, e);
                throw new UncheckedStorageException("Failed to save alert to " + filePath, e);
            }
        }
    }

    @Override
    public List<Alert> loadAll() {
        synchronized (lock) {
            List<Alert> alerts = new ArrayList<>();
            if (!Files.exists(filePath)) {
                return alerts;
            }
            int lineNumber = 0;
            try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    if (line.isBlank()) {
                        continue;
                    }
                    Alert alert = Alert.fromLogLine(line);
                    if (alert != null) {
                        alerts.add(alert);
                    } else {
                        LOGGER.log(Level.WARNING,
                            "Skipping malformed alert record at line {0} in {1}",
                            new Object[]{lineNumber, filePath});
                    }
                }
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Error loading alerts from " + filePath, e);
                throw new UncheckedStorageException("Failed to load alerts from " + filePath, e);
            }
            return alerts;
        }
    }

    @Override
    public void clear() {
        synchronized (lock) {
            try {
                Files.deleteIfExists(filePath);
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Error clearing alert storage at " + filePath, e);
                throw new UncheckedStorageException("Failed to clear alerts at " + filePath, e);
            }
        }
    }

    /**
     * Runtime exception thrown when an underlying alert persistence operation fails.
     */
    public static class UncheckedStorageException extends RuntimeException {
        public UncheckedStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
