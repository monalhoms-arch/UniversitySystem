package com.university.utils;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * مدير السجلات المحسن
 */
public class Logger {

    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = LOG_DIR + "/app.log";
    private static final DateTimeFormatter dtFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static {
        try {
            File dir = new File(LOG_DIR);
            if (!dir.exists()) dir.mkdirs();

            File file = new File(LOG_FILE);
            if (!file.exists()) file.createNewFile();
        } catch (IOException e) {
            System.err.println("فشل إنشاء ملف السجل: " + e.getMessage());
        }
    }

    public static void info(String message) {
        log("INFO", message, null);
    }

    public static void warn(String message) {
        log("WARN", message, null);
    }

    public static void error(String message, Throwable e) {
        log("ERROR", message, e);
    }

    private static void log(String level, String message, Throwable e) {
        String timestamp = LocalDateTime.now().format(dtFormatter);
        try (FileWriter fw = new FileWriter(LOG_FILE, true);
             PrintWriter pw = new PrintWriter(fw)) {

            pw.printf("[%s] [%s] %s%n", timestamp, level, message);
            if (e != null) {
                e.printStackTrace(pw);
            }

        } catch (IOException ioException) {
            System.err.println("فشل الكتابة في سجل الأحداث: " + ioException.getMessage());
        }
    }
}