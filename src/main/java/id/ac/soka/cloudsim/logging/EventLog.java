package id.ac.soka.cloudsim.logging;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class EventLog implements AutoCloseable {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Logger logger;

    public EventLog(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        logger = Logger.getLogger("CloudSimSchedulerBenchmark");
        logger.setUseParentHandlers(false);
        logger.setLevel(java.util.logging.Level.INFO);
        for (var handler : logger.getHandlers()) {
            logger.removeHandler(handler);
            handler.close();
        }
        Formatter formatter = new Formatter() {
            @Override
            public String format(LogRecord record) {
                return "%s %-5s %s%n".formatted(
                    LocalDateTime.now().format(TIMESTAMP),
                    record.getLevel().getName(),
                    formatMessage(record)
                );
            }
        };
        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(java.util.logging.Level.INFO);
        console.setFormatter(formatter);
        FileHandler output = new FileHandler(file.toString(), false);
        output.setLevel(java.util.logging.Level.INFO);
        output.setFormatter(formatter);
        logger.addHandler(console);
        logger.addHandler(output);
    }

    public void info(String message) {
        logger.info(message);
    }

    public void warning(String message) {
        logger.warning(message);
    }

    @Override
    public void close() {
        for (var handler : logger.getHandlers()) {
            handler.flush();
            handler.close();
            logger.removeHandler(handler);
        }
    }
}
