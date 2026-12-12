package io;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Sets up java.util.logging for the application.
 * All messages go to the log file; warnings and errors are also shown on the console.
 */
public class LoggerConfig {

    private static final String LOG_FILE = "rescue.log";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private LoggerConfig() {
    }

    public static void setup() {
        Logger root = Logger.getLogger("");
        for (Handler handler : root.getHandlers()) {
            root.removeHandler(handler);
        }
        root.setLevel(Level.INFO);

        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(Level.WARNING);
        console.setFormatter(new Formatter() {
            @Override
            public String format(LogRecord record) {
                return record.getLevel() + ": " + formatMessage(record) + System.lineSeparator();
            }
        });
        root.addHandler(console);

        try {
            FileHandler file = new FileHandler(LOG_FILE, true);
            file.setLevel(Level.INFO);
            file.setFormatter(new Formatter() {
                @Override
                public String format(LogRecord record) {
                    String source = record.getLoggerName();
                    source = source.substring(source.lastIndexOf('.') + 1);
                    LocalDateTime time = LocalDateTime.ofInstant(record.getInstant(), ZoneId.systemDefault());
                    return time.format(TIME_FORMAT) + " " + record.getLevel() + " [" + source + "] "
                            + formatMessage(record) + System.lineSeparator();
                }
            });
            root.addHandler(file);
        } catch (IOException e) {
            root.warning("Could not open the log file " + LOG_FILE + ": " + e.getMessage());
        }
    }
}
