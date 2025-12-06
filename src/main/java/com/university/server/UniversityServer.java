package com.university.server;

import com.university.config.Config;
import com.university.server.database.DatabaseManager;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * خادم النظام الجامعي المحسن
 */
public class UniversityServer {

    private static final int PORT = Config.getServerPort();
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private Map<String, ClientHandler> activeClients;
    private volatile boolean running;
    private DatabaseManager dbManager;

    // نظام الجلسات
    private final Map<String, ClientSession> clientSessions;

    public UniversityServer() {
        this.threadPool = Executors.newCachedThreadPool();
        this.activeClients = new ConcurrentHashMap<>();
        this.clientSessions = new ConcurrentHashMap<>();
        this.running = false;
        this.dbManager = DatabaseManager.getInstance();
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(PORT);
            running = true;
            System.out.println("═══════════════════════════════════════");
            System.out.println("   نظام إدارة الجامعة - الخادم");
            System.out.println("═══════════════════════════════════════");
            System.out.println("✓ الخادم يعمل على المنفذ: " + PORT);
            System.out.println("✓ في انتظار اتصال العملاء...");
            System.out.println("═══════════════════════════════════════\n");

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    String clientId = clientSocket.getInetAddress().toString() + ":" + clientSocket.getPort();
                    System.out.println("→ عميل جديد متصل: " + clientId);

                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    activeClients.put(clientId, handler);
                    threadPool.execute(handler);

                } catch (IOException e) {
                    if (running) {
                        System.err.println("خطأ في قبول الاتصال: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("فشل في بدء الخادم: " + e.getMessage());
        }
    }

    public void stop() {
        try {
            running = false;

            for (ClientHandler handler : activeClients.values()) {
                handler.close();
            }
            activeClients.clear();
            clientSessions.clear();

            threadPool.shutdown();
            if (!threadPool.awaitTermination(5, TimeUnit.SECONDS)) {
                threadPool.shutdownNow();
            }

            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            if (dbManager != null) {
                dbManager.closeConnection();
            }

            System.out.println("\n✓ تم إيقاف الخادم بنجاح");

        } catch (Exception e) {
            System.err.println("خطأ في إيقاف الخادم: " + e.getMessage());
        }
    }

    public void removeClient(String clientId) {
        activeClients.remove(clientId);
        System.out.println("← العميل قطع الاتصال: " + clientId);
        System.out.println("   عدد العملاء النشطين: " + activeClients.size());
    }

    public void addClientSession(String sessionId, ClientSession session) {
        clientSessions.put(sessionId, session);
    }

    public ClientSession getClientSession(String sessionId) {
        return clientSessions.get(sessionId);
    }

    public void removeClientSession(String sessionId) {
        clientSessions.remove(sessionId);
    }

    /**
     * جلسة العميل
     */
    public static class ClientSession {

        private final String sessionId;
        private final String username;
        private final String userRole;
        private final int userId;
        private long lastActivity;

        public ClientSession(String username, String userRole, int userId) {
            this.sessionId = UUID.randomUUID().toString();
            this.username = username;
            this.userRole = userRole;
            this.userId = userId;
            this.lastActivity = System.currentTimeMillis();
        }

        public void updateActivity() {
            this.lastActivity = System.currentTimeMillis();
        }

        public boolean isExpired() {
            return (System.currentTimeMillis() - lastActivity) > (30 * 60 * 1000);
        }

        public String getSessionId() {
            return sessionId;
        }

        public String getUsername() {
            return username;
        }

        public String getUserRole() {
            return userRole;
        }

        public int getUserId() {
            return userId;
        }

        public long getLastActivity() {
            return lastActivity;
        }
    }

    /**
     * مدير الصلاحيات
     */
    private static class PermissionManager {

        private static final Map<String, Set<String>> ROLE_ACTIONS = Map.of(
                "STUDENT", Set.of("GET_GRADES", "GET_SCHEDULE", "GET_ATTENDANCE", "GET_PROFILE", "GET_STUDENT_INFO", "GET_COURSES"),
                "PROFESSOR", Set.of("GET_GRADES", "GET_SCHEDULE", "GET_ATTENDANCE", "GET_STUDENTS", "GET_COURSES", "GET_PROFILE"),
                "ADMIN", Set.of("GET_GRADES", "GET_SCHEDULE", "MANAGE_USERS", "SYSTEM_SETTINGS", "VIEW_REPORTS", "GET_COURSES", "GET_PROFILE")
        );

        public static void checkPermission(String userRole, String action) throws SecurityException {
            Set<String> allowedActions = ROLE_ACTIONS.get(userRole);
            if (allowedActions == null || !allowedActions.contains(action)) {
                throw new SecurityException("الدور " + userRole + " غير مصرح له بـ " + action);
            }
        }
    }

    /**
     * معالج اتصالات العملاء
     */
    private static class ClientHandler implements Runnable {

        private Socket socket;
        private UniversityServer server;
        private ObjectInputStream input;
        private ObjectOutputStream output;
        private String clientId;
        private ClientSession clientSession;

        public ClientHandler(Socket socket, UniversityServer server) {
            this.socket = socket;
            this.server = server;
            this.clientId = socket.getInetAddress().toString() + ":" + socket.getPort();
        }

        @Override
        public void run() {
            try {
                // تهيئة الـ streams - الترتيب مهم!
                output = new ObjectOutputStream(socket.getOutputStream());
                output.flush();
                input = new ObjectInputStream(socket.getInputStream());

                System.out.println("✓ تم تهيئة الاتصال مع العميل: " + clientId);

                while (!socket.isClosed() && socket.isConnected()) {
                    try {
                        Object requestObj = input.readObject();

                        if (requestObj instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> request = (Map<String, Object>) requestObj;
                            Map<String, Object> response = processRequest(request);

                            // إرسال الرد للعميل
                            sendResponse(response);
                        } else {
                            System.err.println("طلب غير معروف من العميل: " + requestObj.getClass());
                        }

                    } catch (EOFException e) {
                        System.out.println("العميل أغلق الاتصال: " + clientId);
                        break;
                    } catch (SocketTimeoutException e) {
                        continue; // مهلة طبيعية
                    } catch (SocketException e) {
                        if (!socket.isClosed()) {
                            System.err.println("خطأ في اتصال العميل " + clientId + ": " + e.getMessage());
                        }
                        break;
                    }
                }

            } catch (IOException | ClassNotFoundException e) {
                System.err.println("خطأ في معالجة العميل " + clientId + ": " + e.getMessage());
            } finally {
                close();
                server.removeClient(clientId);
            }
        }

        /**
         * إرسال الرد للعميل
         */
        private void sendResponse(Map<String, Object> response) {
            if (output == null || socket.isClosed()) {
                return;
            }

            try {
                synchronized (output) {
                    output.writeObject(response);
                    output.flush();
                    output.reset(); // مهم لإعادة تعيين الكاش
                }

                String status = (String) response.get("status");
                Object requestId = response.get("requestId");
                System.out.println("   📤 تم إرسال الرد للطلب " + requestId + ": " + status);

            } catch (IOException e) {
                System.err.println("فشل في إرسال الرد للعميل " + clientId + ": " + e.getMessage());
                close();
            }
        }

        private Map<String, Object> processRequest(Map<String, Object> request) {
            Map<String, Object> response = new HashMap<>();
            String action = (String) request.get("action");
            Object requestId = request.get("requestId");

            // التأكد من وجود requestId في الرد
            response.put("requestId", requestId);
            System.out.println("   📨 طلب من " + clientId + ": " + action + " (ID: " + requestId + ")");

            try {
                // استخراج البيانات من الطلب
                Map<String, Object> data = extractRequestData(request);

                if (!"LOGIN".equals(action)) {
                    validateSession(request);
                    PermissionManager.checkPermission(clientSession.getUserRole(), action);
                }

                // معالجة الطلب بناءً على النوع
                switch (action) {
                    case "LOGIN":
                        response.putAll(handleLogin(data, requestId));
                        break;
                    case "LOGOUT":
                        response.putAll(handleLogout(requestId));
                        break;
                    case "GET_STUDENT_INFO":
                        response.putAll(handleGetStudentInfo(data, requestId));
                        break;
                    case "GET_COURSES":
                        response.putAll(handleGetCourses(data, requestId));
                        break;
                    case "GET_GRADES":
                        response.putAll(handleGetGrades(data, requestId));
                        break;
                    case "GET_SCHEDULE":
                        response.putAll(handleGetSchedule(data, requestId));
                        break;
                    case "GET_ATTENDANCE":
                        response.putAll(handleGetAttendance(data, requestId));
                        break;
                    case "GET_PROFILE":
                        response.putAll(handleGetProfile(data, requestId));
                        break;
                    default:
                        response.put("status", "ERROR");
                        response.put("message", "عملية غير معروفة: " + action);
                }

            } catch (SecurityException e) {
                response.put("status", "ERROR");
                response.put("message", "غير مصرح: " + e.getMessage());
            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في المعالجة: " + e.getMessage());
                e.printStackTrace();
            }

            return response;
        }

        /**
         * استخراج البيانات من الطلب
         */
        private Map<String, Object> extractRequestData(Map<String, Object> request) {
            Map<String, Object> data = new HashMap<>();

            // المحاولة 1: البيانات في حقل "data"
            if (request.containsKey("data")) {
                Object dataObj = request.get("data");
                if (dataObj instanceof Map) {
                    data = (Map<String, Object>) dataObj;
                }
            }

            // المحاولة 2: البيانات مباشرة في الطلب
            if (data.isEmpty()) {
                data = new HashMap<>(request);
                // إزالة الحقول النظامية
                data.remove("action");
                data.remove("requestId");
                data.remove("timestamp");
                data.remove("sessionId");
            }

            return data;
        }

        private Map<String, Object> handleLogin(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            String username = (String) data.get("username");
            String password = (String) data.get("password");

            System.out.println("   🔐 محاولة تسجيل دخول - المستخدم: '" + username + "'");

            if (username == null || username.trim().isEmpty()) {
                response.put("status", "ERROR");
                response.put("message", "اسم المستخدم فارغ");
                return response;
            }

            if (password == null || password.trim().isEmpty()) {
                response.put("status", "ERROR");
                response.put("message", "كلمة المرور فارغة");
                return response;
            }

            try {
                Map<String, Object> user = server.dbManager.authenticateUser(username, password);

                if (user != null) {
                    // إنشاء جلسة جديدة
                    clientSession = new ClientSession(
                            (String) user.get("username"),
                            (String) user.get("role"),
                            (Integer) user.get("userId")
                    );
                    server.addClientSession(clientSession.getSessionId(), clientSession);

                    response.put("status", "SUCCESS");
                    response.put("message", "تم تسجيل الدخول بنجاح");
                    response.put("userData", user);
                    response.put("sessionId", clientSession.getSessionId());

                    System.out.println("     ✅ تسجيل دخول ناجح: " + username + " (" + user.get("role") + ")");
                } else {
                    response.put("status", "ERROR");
                    response.put("message", "اسم المستخدم أو كلمة المرور غير صحيحة");
                    System.out.println("     ❌ فشل تسجيل دخول: " + username);
                }

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في النظام: " + e.getMessage());
                System.err.println("خطأ في مصادقة المستخدم: " + e.getMessage());
            }

            return response;
        }

        // === تعديل في ClientHandler.handleLogout ===
        private void validateSession(Map<String, Object> request) throws SecurityException {
            String sessionId = (String) request.get("sessionId");

            // إذا لم يوجد sessionId، نتحقق من clientSession الحالي
            if (sessionId == null && clientSession == null) {
                throw new SecurityException("جلسة غير صالحة");
            }

            if (sessionId != null) {
                clientSession = server.getClientSession(sessionId);
            }

            if (clientSession == null || clientSession.isExpired()) {
                if (sessionId != null) {
                    server.removeClientSession(sessionId);
                }
                clientSession = null;
                throw new SecurityException("انتهت الجلسة");
            }

            clientSession.updateActivity();
        }

        private Map<String, Object> handleLogout(Object requestId) {
            Map<String, Object> response = new HashMap<>();
            response.put("requestId", requestId);

            try {
                if (clientSession != null) {
                    server.removeClientSession(clientSession.getSessionId());
                    System.out.println("     ✅ تسجيل خروج ناجح: " + clientSession.getUsername());
                    clientSession = null;

                    response.put("status", "SUCCESS");
                    response.put("message", "تم تسجيل الخروج بنجاح");
                } else {
                    // ✅ تعديل: إذا لم توجد جلسة حالية، نرسل SUCCESS بدلاً من ERROR
                    response.put("status", "SUCCESS");
                    response.put("message", "لم تكن هناك جلسة نشطة");
                    System.out.println("     ⚠ محاولة تسجيل خروج بدون جلسة نشطة");
                }

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في تسجيل الخروج: " + e.getMessage());
                System.err.println("خطأ في تسجيل الخروج: " + e.getMessage());
            }

            return response;
        }

        private Map<String, Object> handleGetStudentInfo(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Map<String, Object> studentInfo = server.dbManager.getStudentInfo(clientSession.getUserId());

                if (studentInfo != null && !studentInfo.isEmpty()) {
                    response.put("status", "SUCCESS");
                    response.put("studentInfo", studentInfo);
                    System.out.println("     ✅ تم جلب معلومات الطالب بنجاح");
                } else {
                    response.put("status", "ERROR");
                    response.put("message", "لم يتم العثور على معلومات الطالب");
                    System.out.println("     ❌ لم يتم العثور على معلومات الطالب");
                }

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب المعلومات: " + e.getMessage());
                System.err.println("خطأ في جلب معلومات الطالب: " + e.getMessage());
            }

            return response;
        }

        private Map<String, Object> handleGetCourses(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                List<Map<String, Object>> courses = server.dbManager.getStudentCourses(clientSession.getUserId());

                response.put("status", "SUCCESS");
                response.put("courses", courses);
                System.out.println("     ✅ تم جلب المواد الدراسية بنجاح - عدد المواد: " + courses.size());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب المواد: " + e.getMessage());
                System.err.println("خطأ في جلب المواد الدراسية: " + e.getMessage());
            }

            return response;
        }

        private Map<String, Object> handleGetGrades(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                List<Map<String, Object>> grades = server.dbManager.getStudentGrades(clientSession.getUserId());

                response.put("status", "SUCCESS");
                response.put("grades", grades);
                System.out.println("     ✅ تم جلب الدرجات بنجاح - عدد السجلات: " + grades.size());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الدرجات: " + e.getMessage());
                System.err.println("خطأ في جلب الدرجات: " + e.getMessage());
            }

            return response;
        }

        private Map<String, Object> handleGetSchedule(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                List<Map<String, Object>> schedule = server.dbManager.getStudentSchedule(clientSession.getUserId());

                response.put("status", "SUCCESS");
                response.put("schedule", schedule);
                System.out.println("     ✅ تم جلب الجدول الدراسي بنجاح");

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الجدول: " + e.getMessage());
                System.err.println("خطأ في جلب الجدول الدراسي: " + e.getMessage());
            }

            return response;
        }

        private Map<String, Object> handleGetAttendance(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                List<Map<String, Object>> attendance = server.dbManager.getStudentAttendance(clientSession.getUserId());
                Map<String, Object> stats = server.dbManager.getAttendanceStats(clientSession.getUserId());

                response.put("status", "SUCCESS");
                response.put("attendance", attendance);
                response.put("stats", stats);
                System.out.println("     ✅ تم جلب سجل الحضور بنجاح");

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الحضور: " + e.getMessage());
                System.err.println("خطأ في جلب سجل الحضور: " + e.getMessage());
            }

            return response;
        }

        private Map<String, Object> handleGetProfile(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Map<String, Object> profile = server.dbManager.getUserProfile(clientSession.getUserId());

                response.put("status", "SUCCESS");
                response.put("profile", profile);
                System.out.println("     ✅ تم جلب الملف الشخصي بنجاح");

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الملف الشخصي: " + e.getMessage());
                System.err.println("خطأ في جلب الملف الشخصي: " + e.getMessage());
            }

            return response;
        }

        /*private void validateSession(Map<String, Object> request) throws SecurityException {
            String sessionId = (String) request.get("sessionId");
            if (sessionId == null) {
                throw new SecurityException("جلسة غير صالحة");
            }

            clientSession = server.getClientSession(sessionId);
            if (clientSession == null || clientSession.isExpired()) {
                server.removeClientSession(sessionId);
                throw new SecurityException("انتهت الجلسة");
            }

            clientSession.updateActivity();
        }*/
        public void close() {
            try {
                if (input != null) {
                    input.close();
                }
                if (output != null) {
                    output.close();
                }
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
                if (clientSession != null) {
                    server.removeClientSession(clientSession.getSessionId());
                }
            } catch (IOException e) {
                System.err.println("خطأ في إغلاق اتصال العميل: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        UniversityServer server = new UniversityServer();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nجاري إيقاف الخادم...");
            server.stop();
        }));

        server.start();
    }
}
