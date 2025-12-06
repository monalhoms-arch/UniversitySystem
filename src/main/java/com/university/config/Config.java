package com.university.config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Config Manager (SAFE, FAST, AUTO-RELOAD) يدير الإعدادات بشكل احترافي ومؤمن
 */
public class Config {

    private static final Properties props = new Properties();
    private static final String CONFIG_FILE = "config.properties";

    static {
        load();
    }

    // ============================
    //     LOAD CONFIG FILE
    // ============================
    private static void load() {
        File file = new File(CONFIG_FILE);

        if (file.exists()) {
            try (InputStream in = new FileInputStream(file)) {
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                info("تم تحميل الإعدادات من الملف الخارجي");
                return;
            } catch (Exception e) {
                error("فشل في تحميل الإعدادات: " + e.getMessage());
            }
        }

        // إذا لم يوجد الملف → إعدادات افتراضية
        setDefaults();
        saveDefaults();
    }

    // ============================
    //      DEFAULT VALUES
    // ============================
    private static void setDefaults() {
        // Database
        props.setProperty("db.host", "localhost");
        props.setProperty("db.port", "3306");
        props.setProperty("db.name", "university_db");
        props.setProperty("db.user", "root");
        props.setProperty("db.password", "");

        // Server
        props.setProperty("server.host", "localhost");
        props.setProperty("server.port", "5000");
        props.setProperty("server.max_clients", "100");

        // Application
        props.setProperty("app.name", "نظام إدارة الجامعة");
        props.setProperty("app.version", "1.0.0");
        props.setProperty("university.name", "جامعة الجزائر");

        // Security
        props.setProperty("security.debug_mode", "false");
        props.setProperty("security.min_password_length", "6");
        props.setProperty("security.session_timeout", "120");

        // UI
        props.setProperty("ui.window_width", "1000");
        props.setProperty("ui.window_height", "700");
        props.setProperty("ui.dark_mode", "false");
    }

    // ============================
    //     SAVE DEFAULT FILE
    // ============================
    private static void saveDefaults() {
        try (OutputStream out = new FileOutputStream(CONFIG_FILE)) {
            props.store(new OutputStreamWriter(out, StandardCharsets.UTF_8),
                    "إعدادات نظام إدارة الجامعة");
            info("تم إنشاء ملف الإعدادات الافتراضي");
        } catch (Exception e) {
            error("تعذر إنشاء ملف الإعدادات: " + e.getMessage());
        }
    }

    // ============================
    //   SAFE GETTERS (NO CRASH)
    // ============================
    private static int getInt(String key) {
        try {
            return Integer.parseInt(props.getProperty(key));
        } catch (Exception e) {
            error("قيمة رقمية غير صالحة للمفتاح: " + key);
            return 0;
        }
    }

    private static boolean getBoolean(String key) {
        return Boolean.parseBoolean(props.getProperty(key));
    }

    // Database
    public static String getDBHost() {
        return props.getProperty("db.host");
    }

    public static int getDBPort() {
        return getInt("db.port");
    }

    public static String getDBName() {
        return props.getProperty("db.name");
    }

    public static String getDBUser() {
        return props.getProperty("db.user");
    }

    public static String getDBPassword() {
        return props.getProperty("db.password");
    }

    public static String getDBUrl() {
        return "jdbc:mysql://" + getDBHost() + ":" + getDBPort() + "/" + getDBName()
                + "?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=UTC";
    }

    // Server
    public static String getServerHost() {
        return props.getProperty("server.host");
    }

    public static int getServerPort() {
        return getInt("server.port");
    }

    public static int getMaxClients() {
        return getInt("server.max_clients");
    }

    // Application
    public static String getAppName() {
        return props.getProperty("app.name");
    }

    public static String getAppVersion() {
        return props.getProperty("app.version");
    }

    public static String getUniversityName() {
        return props.getProperty("university.name");
    }

    public static final String CURRENT_ACADEMIC_YEAR = "2024-2025";
    public static final String CURRENT_SEMESTER = "الفصل الأول";

    // Security
    public static boolean isDebugMode() {
        return getBoolean("security.debug_mode");
    }

    public static int getMinPasswordLength() {
        return getInt("security.min_password_length");
    }

    public static int getSessionTimeout() {
        return getInt("security.session_timeout");
    }

    // UI
    public static int getWindowWidth() {
        return getInt("ui.window_width");
    }

    public static int getWindowHeight() {
        return getInt("ui.window_height");
    }

    public static boolean isDarkMode() {
        return getBoolean("ui.dark_mode");
    }

    // ============================
    //       LOGGING HELPERS
    // ============================
    public static void debug(String msg) {
        if (isDebugMode()) {
            System.out.println("[DEBUG] " + msg);
        }
    }

    public static void info(String msg) {
        System.out.println("[INFO] " + msg);
    }

    public static void error(String msg) {
        System.err.println("[ERROR] " + msg);
    }

    // ============================
    //       SYSTEM INFO TEXT
    // ============================
    public static String getSystemInfo() {
        return String.format(
                "═══════════════════════════════════════\n"
                + "%s v%s\n"
                + "═══════════════════════════════════════\n"
                + "قاعدة البيانات: %s@%s:%d/%s\n"
                + "الخادم: %s:%d\n"
                + "وضع التصحيح: %s\n"
                + "═══════════════════════════════════════",
                getAppName(), getAppVersion(),
                getDBUser(), getDBHost(), getDBPort(), getDBName(),
                getServerHost(), getServerPort(),
                isDebugMode() ? "مفعل" : "معطل"
        );
    }

    // ============================
    // VALIDATION + INIT
    // ============================
    public static boolean validateConfig() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return true;
        } catch (Exception e) {
            error("مشغل MySQL غير موجود: " + e.getMessage());
            return false;
        }
    }

    public static boolean initializeApplication() {
        try {
            createDirs();
            info("تم تهيئة النظام بنجاح");
            return true;
        } catch (Exception e) {
            error("فشل التهيئة: " + e.getMessage());
            return false;
        }
    }

    private static void createDirs() {
        new File("logs").mkdirs();
        new File("backups").mkdirs();
        new File("reports").mkdirs();
    }

    /**
     * الحصول على مدة الجلسة بالدقائق
     */
    /*public static int getSessionTimeout() {
        try {
            return Integer.parseInt(properties.getProperty("session.timeout", "30"));
        } catch (Exception e) {
            System.err.println("خطأ في قراءة مدة الجلسة، استخدام القيمة الافتراضية 30");
            return 30; // 30 دقيقة افتراضياً
        }
    }*/
    

}
