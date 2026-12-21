package com.tidalhoster.app;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LogManager {
    private static final int MAX_LOGS = 500;
    private static final List<String> logs = new ArrayList<>();
    private static final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    public static synchronized void add(String level, String message) {
        String entry = "[" + fmt.format(new Date()) + "] [" + level + "] " + message;
        logs.add(entry);
        if (logs.size() > MAX_LOGS) {
            logs.remove(0);
        }
    }

    public static synchronized List<String> getAll() {
        return new ArrayList<>(logs);
    }

    public static synchronized void clear() {
        logs.clear();
    }
}
