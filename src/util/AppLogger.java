package util;

import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Provides consistently formatted java.util.logging loggers with no external dependencies.
 */
public final class AppLogger {
    private static final DateTimeFormatter ISO_FORMAT =
        DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC);

    private static final Formatter STRUCTURED_FORMATTER = new Formatter() {
        @Override
        public String format(LogRecord record) {
            String ts = ISO_FORMAT.format(Instant.ofEpochMilli(record.getMillis()));
            StringBuilder sb = new StringBuilder();
            sb.append(ts)
              .append(" [").append(record.getLevel().getName()).append("] ")
              .append(record.getLoggerName())
              .append(" - ").append(formatMessage(record))
              .append(System.lineSeparator());
            if (record.getThrown() != null) {
                sb.append("  exception=").append(record.getThrown().getClass().getSimpleName())
                  .append(": ").append(record.getThrown().getMessage())
                  .append(System.lineSeparator());
            }
            return sb.toString();
        }
    };

    private AppLogger() {
    }

    public static Logger getLogger(Class<?> owner) {
        Logger logger = Logger.getLogger(owner.getName());
        synchronized (AppLogger.class) {
            if (logger.getHandlers().length == 0) {
                logger.setUseParentHandlers(false);
                ConsoleHandler handler = new ConsoleHandler();
                handler.setLevel(Level.ALL);
                handler.setFormatter(STRUCTURED_FORMATTER);
                logger.addHandler(handler);
                logger.setLevel(Level.INFO);
            }
        }
        return logger;
    }
}
