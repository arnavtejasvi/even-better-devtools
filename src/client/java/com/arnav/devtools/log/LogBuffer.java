package com.arnav.devtools.log;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public final class LogBuffer {
    public static final int MAX_LINES = 500;

    public record LogLine(long timestampMs, String level, String logger, String message) {}

    private static final ArrayDeque<LogLine> buffer = new ArrayDeque<>(MAX_LINES + 1);

    private LogBuffer() {}

    public static synchronized void add(LogLine line) {
        buffer.addLast(line);
        if (buffer.size() > MAX_LINES) buffer.removeFirst();
    }

    public static synchronized List<LogLine> snapshot() {
        return new ArrayList<>(buffer);
    }
}
