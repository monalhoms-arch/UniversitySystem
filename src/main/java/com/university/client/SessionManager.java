package com.university.client;

import com.university.config.Config;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * مدير الجلسات المحسن
 */
public class SessionManager {

    private static volatile SessionManager instance;

    private String currentUser;
    private String userRole;
    private int currentUserId;
    private int currentStudentId;
    private int currentProfessorId;
    private String currentUserName;

    private final Map<String, Object> sessionData;
    private Timer sessionTimer; // ⬅️ تم إزالة final من هنا
    private long lastActivityTime;
    private final AtomicBoolean sessionActive;

    private static final Map<String, Set<String>> ROLE_PERMISSIONS = Map.of(
            "STUDENT", Set.of(
                    "VIEW_PROFILE", "VIEW_GRADES", "VIEW_SCHEDULE",
                    "VIEW_ATTENDANCE", "VIEW_COURSES", "GENERATE_PDF"
            ),
            "PROFESSOR", Set.of(
                    "VIEW_PROFILE", "VIEW_GRADES", "VIEW_SCHEDULE", "VIEW_ATTENDANCE",
                    "VIEW_COURSES", "MANAGE_GRADES", "MANAGE_ATTENDANCE", "VIEW_STUDENTS"
            ),
            "ADMIN", Set.of(
                    "VIEW_PROFILE", "VIEW_GRADES", "VIEW_SCHEDULE", "VIEW_ATTENDANCE",
                    "VIEW_COURSES", "MANAGE_USERS", "MANAGE_COURSES", "SYSTEM_SETTINGS",
                    "VIEW_REPORTS", "MANAGE_ALL"
            )
    );

    private SessionManager() {
        this.sessionData = new ConcurrentHashMap<>();
        this.sessionTimer = new Timer(true); // ⬅️ التهيئة هنا
        this.sessionActive = new AtomicBoolean(false);
        resetSession();
    }

    public static SessionManager getInstance() {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager();
                }
            }
        }
        return instance;
    }

    public boolean startSession(Map<String, Object> userData) {
        try {
            if (userData == null || userData.isEmpty()) {
                System.err.println("بيانات المستخدم فارغة أو غير صالحة");
                return false;
            }

            // تحقق من وجود البيانات الأساسية
            if (!userData.containsKey("username") || !userData.containsKey("role")) {
                System.err.println("بيانات المستخدم ناقصة: " + userData.keySet());
                return false;
            }

            this.currentUser = (String) userData.get("username");
            this.userRole = (String) userData.get("role");
            this.currentUserName = (String) userData.get("fullName");

            // قيم افتراضية في حالة عدم وجود البيانات
            if (this.currentUserName == null || this.currentUserName.trim().isEmpty()) {
                this.currentUserName = this.currentUser; // استخدام اسم المستخدم إذا لم يكن هناك اسم كامل
            }

            this.currentUserId = safeGetInt(userData, "userId");
            this.currentStudentId = safeGetInt(userData, "studentId");
            this.currentProfessorId = safeGetInt(userData, "professorId");

            this.lastActivityTime = System.currentTimeMillis();
            this.sessionActive.set(true);

            startSessionTimer();

            System.out.println("✓ بدأت جلسة جديدة للمستخدم: " + currentUser + " (" + userRole + ")");
            System.out.println("✓ معلومات الجلسة: ID=" + currentUserId + ", StudentID=" + currentStudentId + ", ProfessorID=" + currentProfessorId);
            return true;

        } catch (Exception e) {
            System.err.println("✗ فشل في بدء الجلسة: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private int safeGetInt(Map<String, Object> data, String key) {
        try {
            if (data == null || !data.containsKey(key)) {
                return -1;
            }

            Object value = data.get(key);
            if (value instanceof Integer) {
                return (Integer) value;
            } else if (value instanceof String) {
                String strValue = ((String) value).trim();
                return strValue.isEmpty() ? -1 : Integer.parseInt(strValue);
            } else if (value instanceof Number) {
                return ((Number) value).intValue();
            }
        } catch (Exception e) {
            System.err.println("قيمة غير صالحة لـ " + key + ": " + data.get(key));
        }
        return -1;
    }

    public void endSession() {
        String oldUser = currentUser;
        resetSession();
        if (sessionTimer != null) {
            sessionTimer.cancel();
        }
        System.out.println("✓ تم إنهاء جلسة المستخدم: " + oldUser);
    }

    private void resetSession() {
        this.currentUser = null;
        this.userRole = null;
        this.currentUserId = -1;
        this.currentStudentId = -1;
        this.currentProfessorId = -1;
        this.currentUserName = null;
        this.sessionData.clear();
        this.lastActivityTime = 0;
        this.sessionActive.set(false);
    }

    /**
     * بدء مؤقت الجلسة
     */
    private void startSessionTimer() {
        try {
            // إلغاء أي مؤقتات سابقة
            if (sessionTimer != null) {
                sessionTimer.cancel();
                sessionTimer = null; // ⬅️ إعادة التعيين
            }

            // إنشاء مؤقت جديد
            sessionTimer = new Timer(true);

            sessionTimer.schedule(new TimerTask() {
                @Override
                public void run() {
                    try {
                        // فحص بسيط دون إجراءات - فقط للتسجيل
                        if (sessionActive.get() && currentUser != null) {
                            long inactiveTime = System.currentTimeMillis() - lastActivityTime;
                            long timeoutMs = Config.getSessionTimeout() * 60 * 1000;

                            if (inactiveTime > timeoutMs) {
                                System.out.println("⏰ مؤقت الجلسة: الجلسة منتهية للمستخدم " + currentUser);
                            } else if (Config.isDebugMode()) {
                                long remaining = (timeoutMs - inactiveTime) / (60 * 1000);
                                if (remaining < 5) { // تحذير إذا بقي أقل من 5 دقائق
                                    System.out.println("⏰ مؤقت الجلسة: متبقي " + remaining + " دقيقة للمستخدم " + currentUser);
                                }
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("خطأ في مؤقت الجلسة: " + e.getMessage());
                    }
                }
            }, 60000, 60000); // فحص كل دقيقة

        } catch (Exception e) {
            System.err.println("خطأ في بدء مؤقت الجلسة: " + e.getMessage());
        }
    }

    /**
     * التحقق من انتهاء مدة الجلسة
     */
    public boolean isSessionExpired() {
        // إذا لم تكن هناك جلسة نشطة، تعتبر منتهية
        if (!sessionActive.get() || currentUser == null || lastActivityTime == 0) {
            return true;
        }

        try {
            long inactiveTime = System.currentTimeMillis() - lastActivityTime;
            long timeoutMs = Config.getSessionTimeout() * 60 * 1000; // تحويل الدقائق إلى مللي ثانية

            boolean expired = inactiveTime > timeoutMs;

            if (expired) {
                System.out.println("✗ الجلسة منتهية - وقت الخمول: " + (inactiveTime / 1000 / 60) + " دقيقة");
                // لا ننهي الجلسة تلقائياً هنا، نترك للـ client أن يفعل ذلك
            }

            return expired;

        } catch (Exception e) {
            System.err.println("خطأ في التحقق من انتهاء الجلسة: " + e.getMessage());
            return true; // في حالة الخطأ، نعتبر الجلسة منتهية
        }
    }

    /**
     * التحقق من صلاحية الجلسة (ليست منتهية ولا فارغة)
     */
    public boolean isValidSession() {
        return sessionActive.get() && currentUser != null && !isSessionExpired();
    }

    /**
     * الحصول على الوقت المتبقي للجلسة بالدقائق
     */
    public long getRemainingSessionTime() {
        if (!sessionActive.get() || lastActivityTime == 0) {
            return 0;
        }

        long inactiveTime = System.currentTimeMillis() - lastActivityTime;
        long timeoutMs = Config.getSessionTimeout() * 60 * 1000;
        long remaining = timeoutMs - inactiveTime;

        return Math.max(0, remaining / 1000 / 60); // التحويل إلى دقائق
    }

    public void updateActivity() {
        if (sessionActive.get()) {
            this.lastActivityTime = System.currentTimeMillis();
        }
    }

    public boolean hasPermission(String permission) {
        if (userRole == null || permission == null) {
            return false;
        }
        Set<String> permissions = ROLE_PERMISSIONS.get(userRole.toUpperCase());
        return permissions != null && permissions.contains(permission.toUpperCase());
    }

    /**
     * التحقق من الصلاحية مع رمز خطأ
     */
    public PermissionResult checkPermission(String permission) {
        if (userRole == null) {
            return new PermissionResult(false, "لا توجد جلسة نشطة");
        }

        if (permission == null) {
            return new PermissionResult(false, "الصلاحية غير محددة");
        }

        if (isSessionExpired()) {
            return new PermissionResult(false, "انتهت مدة الجلسة");
        }

        Set<String> permissions = ROLE_PERMISSIONS.get(userRole.toUpperCase());
        boolean hasPerm = permissions != null && permissions.contains(permission.toUpperCase());

        return new PermissionResult(hasPerm, hasPerm ? "مسموح" : "غير مسموح للدور: " + userRole);
    }

    public void setSessionData(String key, Object value) {
        if (key != null) {
            sessionData.put(key, value);
        }
    }

    public Object getSessionData(String key) {
        return key != null ? sessionData.get(key) : null;
    }

    public <T> T getSessionData(String key, Class<T> type) {
        if (key == null || type == null) {
            return null;
        }

        Object value = sessionData.get(key);
        return type.isInstance(value) ? type.cast(value) : null;
    }

    public boolean removeSessionData(String key) {
        return key != null && sessionData.remove(key) != null;
    }

    public void clearSessionData() {
        sessionData.clear();
    }

    // Getters
    public boolean isLoggedIn() {
        return sessionActive.get() && currentUser != null && !isSessionExpired();
    }

    public String getCurrentUser() {
        return currentUser;
    }

    public String getUserRole() {
        return userRole;
    }

    public Integer getCurrentUserId() {
        return currentUserId;
    }

    public Integer getCurrentStudentId() {
        return currentStudentId;
    }

    public Integer getCurrentProfessorId() {
        return currentProfessorId;
    }

    public String getCurrentUserName() {
        return currentUserName;
    }

    public long getLastActivityTime() {
        return lastActivityTime;
    }

    public boolean isSessionActive() {
        return sessionActive.get();
    }

    // في class SessionManager، أضف هذه الدوال:
    /**
     * تحديث اسم المستخدم الحالي
     */
    public boolean setCurrentUserName(String userName) {
        if (userName == null || userName.trim().isEmpty()) {
            return false;
        }

        try {
            this.currentUserName = userName.trim();

            // تخزين في بيانات الجلسة أيضاً
            setSessionData("userName", this.currentUserName);

            System.out.println("✓ تم تحديث اسم المستخدم إلى: " + this.currentUserName);
            return true;

        } catch (Exception e) {
            System.err.println("✗ فشل في تحديث اسم المستخدم: " + e.getMessage());
            return false;
        }
    }

    /**
     * تحديث بيانات المستخدم
     */
    public boolean updateUserData(Map<String, Object> userData) {
        if (userData == null || userData.isEmpty()) {
            return false;
        }

        try {
            // تحديث الحقول الأساسية إذا كانت موجودة
            if (userData.containsKey("fullName")) {
                setCurrentUserName((String) userData.get("fullName"));
            }

            if (userData.containsKey("username") && userData.get("username") instanceof String) {
                this.currentUser = (String) userData.get("username");
            }

            if (userData.containsKey("role") && userData.get("role") instanceof String) {
                this.userRole = (String) userData.get("role");
            }

            // تحديث الأرقام
            if (userData.containsKey("userId")) {
                this.currentUserId = safeGetInt(userData, "userId");
            }

            if (userData.containsKey("studentId")) {
                this.currentStudentId = safeGetInt(userData, "studentId");
            }

            if (userData.containsKey("professorId")) {
                this.currentProfessorId = safeGetInt(userData, "professorId");
            }

            // تخزين جميع البيانات في الجلسة
            for (Map.Entry<String, Object> entry : userData.entrySet()) {
                setSessionData(entry.getKey(), entry.getValue());
            }

            // تحديث وقت النشاط
            updateActivity();

            System.out.println("✓ تم تحديث بيانات المستخدم: " + userData.keySet());
            return true;

        } catch (Exception e) {
            System.err.println("✗ فشل في تحديث بيانات المستخدم: " + e.getMessage());
            return false;
        }
    }

    /**
     * الحصول على اسم المستخدم الكامل أو اسم المستخدم
     */
    public String getDisplayName() {
        if (currentUserName != null && !currentUserName.trim().isEmpty()) {
            return currentUserName;
        }
        return currentUser != null ? currentUser : "مستخدم";
    }

    /**
     * الحصول على معلومات الجلسة بشكل آمن
     */
    public Map<String, Object> getSessionInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("currentUser", currentUser);
        info.put("userRole", userRole);
        info.put("userId", currentUserId);
        info.put("studentId", currentStudentId);
        info.put("professorId", currentProfessorId);
        info.put("userName", currentUserName);
        info.put("lastActivity", new Date(lastActivityTime));
        info.put("sessionDataSize", sessionData.size());
        info.put("sessionActive", sessionActive.get());
        info.put("sessionExpired", isSessionExpired());
        info.put("remainingTimeMinutes", getRemainingSessionTime());
        info.put("validSession", isValidSession());
        return info;
    }

    /**
     * طباعة حالة الجلسة للتصحيح
     */
    public void printSessionStatus() {
        Map<String, Object> info = getSessionInfo();
        System.out.println("=== حالة الجلسة ===");
        info.forEach((key, value) -> System.out.println(key + ": " + value));
        System.out.println("==================");
    }

    /**
     * نتيجة التحقق من الصلاحية
     */
    public static class PermissionResult {

        private final boolean allowed;
        private final String message;

        public PermissionResult(boolean allowed, String message) {
            this.allowed = allowed;
            this.message = message;
        }

        public boolean isAllowed() {
            return allowed;
        }

        public String getMessage() {
            return message;
        }

        @Override
        public String toString() {
            return "PermissionResult{allowed=" + allowed + ", message='" + message + "'}";
        }
    }

    /**
     * تنظيف الموارد
     */
    public void cleanup() {
        endSession();
        if (sessionTimer != null) {
            sessionTimer.cancel();
            sessionTimer.purge();
            sessionTimer = null;
        }
    }

    public void close() {
        cleanup();
    }
}
