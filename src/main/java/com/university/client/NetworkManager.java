package com.university.client;

import com.university.config.Config;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * مدير اتصالات الشبكة المحسن
 */
public class NetworkManager {

    private static NetworkManager instance;
    private Socket socket;
    private ObjectOutputStream output;
    private ObjectInputStream input;
    private boolean connected;
    private final Object connectionLock = new Object();

    private final ExecutorService requestExecutor;
    private final Map<Integer, CompletableFuture<Map<String, Object>>> pendingRequests;
    private int requestIdCounter;

    private NetworkManager() {
        this.requestExecutor = Executors.newFixedThreadPool(3);
        this.pendingRequests = new ConcurrentHashMap<>();
        this.requestIdCounter = 0;
        this.connected = false;
    }

    public static synchronized NetworkManager getInstance() {
        if (instance == null) {
            instance = new NetworkManager();
        }
        return instance;
    }

    public boolean connectToServer() {
        synchronized (connectionLock) {
            if (connected) {
                return true;
            }

            try {
                socket = new Socket(Config.getServerHost(), Config.getServerPort());
                socket.setKeepAlive(true);
                socket.setSoTimeout(30000);
                socket.setTcpNoDelay(true);

                output = new ObjectOutputStream(socket.getOutputStream());
                input = new ObjectInputStream(socket.getInputStream());
                connected = true;

                startResponseListener();

                Config.info("تم الاتصال بالخادم بنجاح");
                return true;

            } catch (IOException e) {
                connected = false;
                System.err.println("فشل الاتصال بالخادم: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * إرسال طلب إلى الخادم مع إدارة الطلبات المعلقة
     */
    public CompletableFuture<Map<String, Object>> sendRequest(String action, Map<String, Object> data) {
        return CompletableFuture.supplyAsync(() -> {
            if (!connectToServer()) {
                return createErrorResponse("فشل في الاتصال بالخادم");
            }

            int requestId = ++requestIdCounter;
            CompletableFuture<Map<String, Object>> responseFuture = new CompletableFuture<>();
            pendingRequests.put(requestId, responseFuture);

            try {
                // إنشاء كائن الطلب
                Map<String, Object> request = new HashMap<>();
                request.put("requestId", requestId);
                request.put("action", action);
                request.put("timestamp", System.currentTimeMillis());
                if (data != null) {
                    request.put("data", data);
                }

                // إرسال الطلب
                synchronized (connectionLock) {
                    if (output != null) {
                        output.writeObject(request);
                        output.flush();
                        System.out.println("تم إرسال الطلب: " + action + " (ID: " + requestId + ")");
                    } else {
                        throw new IOException("اتصال الإخراج غير متوفر");
                    }
                }

                // انتظار الرد مع مهلة
                try {
                    return responseFuture.get(30, TimeUnit.SECONDS);

                } catch (TimeoutException e) {
                    System.err.println("انتهت مهلة الطلب: " + requestId);
                    pendingRequests.remove(requestId);
                    return createErrorResponse("انتهت مهلة الطلب");

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    pendingRequests.remove(requestId);
                    return createErrorResponse("تم مقاطعة الطلب");
                }

            } catch (IOException e) {
                System.err.println("خطأ في إرسال الطلب: " + e.getMessage());
                pendingRequests.remove(requestId);
                handleConnectionLoss();
                return createErrorResponse("خطأ في الاتصال: " + e.getMessage());

            } catch (Exception e) {
                System.err.println("خطأ غير متوقع في إرسال الطلب: " + e.getMessage());
                pendingRequests.remove(requestId);
                return createErrorResponse("خطأ غير متوقع: " + e.getMessage());
            }
        }, requestExecutor);
    }

    /**
     * بدء الاستماع لردود الخادم
     */
    private void startResponseListener() {
        Thread listenerThread = new Thread(() -> {
            System.out.println("بدء استماع ردود الخادم...");

            while (connected && socket != null && !socket.isClosed()) {
                try {
                    Object receivedObject = input.readObject();

                    if (receivedObject instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> response = (Map<String, Object>) receivedObject;
                        processServerResponse(response);

                    } else {
                        System.err.println("كائن غير متوقع: " + receivedObject.getClass().getName());
                    }

                } catch (EOFException e) {
                    System.out.println("تم إغلاق الاتصال من قبل الخادم");
                    break;
                } catch (SocketTimeoutException e) {
                    // مهلة طبيعية، تستمر في الاستماع
                    continue;
                } catch (SocketException e) {
                    if (connected) {
                        System.err.println("خطأ في المقبوس: " + e.getMessage());
                    }
                    break;
                } catch (IOException e) {
                    if (connected) {
                        System.err.println("خطأ في الإدخال/الإخراج: " + e.getMessage());
                    }
                    break;
                } catch (ClassNotFoundException e) {
                    System.err.println("خطأ في فئة الكائن المستلم: " + e.getMessage());
                } catch (Exception e) {
                    System.err.println("خطأ غير متوقع في الاستماع: " + e.getMessage());
                    e.printStackTrace();
                }
            }

            handleConnectionLoss();
            System.out.println("توقف استماع ردود الخادم");
        });

        listenerThread.setDaemon(true);
        listenerThread.setName("Network-Response-Listener");
        listenerThread.start();
    }

    /**
     * معالجة رد الخادم مع التعامل مع الردود بدون معرف
     */
    private void processServerResponse(Map<String, Object> response) {
        // محاولة استخراج معرف الطلب بطرق مختلفة
        Integer requestId = extractRequestId(response);

        if (requestId != null) {
            CompletableFuture<Map<String, Object>> future = pendingRequests.remove(requestId);
            if (future != null) {
                future.complete(response);
                System.out.println("تم استلام رد للطلب: " + requestId);
            } else {
                System.err.println("طلب غير معروف: " + requestId + " - الرد: " + response);
                handleUnknownResponse(response);
            }
        } else {
            System.err.println("رد بدون معرف طلب صالح: " + response);
            // محاولة ربطه بآخر طلب معلق
            handleResponseWithoutRequestId(response);
        }
    }

    /**
     * التعامل مع الردود التي لا تحتوي على requestId
     */
    private void handleResponseWithoutRequestId(Map<String, Object> response) {
        // إذا كان الرد يحتوي على حالة خطأ، يمكن أن يكون رداً على آخر طلب
        Object status = response.get("status");

        if ("ERROR".equals(status) || "SUCCESS".equals(status)) {
            // البحث عن آخر طلب معلق لم يستلم رداً بعد
            if (!pendingRequests.isEmpty()) {
                // الحصول على آخر طلب (أعلى requestId)
                Integer lastRequestId = Collections.max(pendingRequests.keySet());
                CompletableFuture<Map<String, Object>> future = pendingRequests.remove(lastRequestId);

                if (future != null) {
                    // إضافة requestId للرد لتجنب الأخطاء في الكود الذي يتوقع وجوده
                    response.put("requestId", lastRequestId);
                    response.put("inferredRequestId", true); // علامة أن المعرف مستنتج

                    future.complete(response);
                    System.out.println("✓ تم استنتاج رد للطلب: " + lastRequestId + " من الرد بدون معرف");
                    return;
                }
            }

            System.err.println("خطأ من الخادم بدون معرف طلب: " + response.get("message"));
        }
    }

    /**
     * استخراج معرف الطلب من الرد بطرق متعددة
     */
    private Integer extractRequestId(Map<String, Object> response) {
        // المحاولة الأولى: الحقل requestId مباشرة
        Object requestIdObj = response.get("requestId");
        if (requestIdObj instanceof Integer) {
            return (Integer) requestIdObj;
        } else if (requestIdObj instanceof String) {
            try {
                return Integer.parseInt((String) requestIdObj);
            } catch (NumberFormatException e) {
                System.err.println("طلب معرف غير صالح: " + requestIdObj);
            }
        }

        // المحاولة الثانية: الحقل id
        Object idObj = response.get("id");
        if (idObj instanceof Integer) {
            return (Integer) idObj;
        }

        // المحاولة الثالثة: البحث في أي حقل رقمي
        for (Map.Entry<String, Object> entry : response.entrySet()) {
            if (entry.getValue() instanceof Integer) {
                String key = entry.getKey().toLowerCase();
                if (key.contains("request") || key.contains("id")) {
                    return (Integer) entry.getValue();
                }
            }
        }

        return null;
    }

    /**
     * التعامل مع الردود غير المعروفة
     */
    private void handleUnknownResponse(Map<String, Object> response) {
        // إذا كان الرد يحتوي على حالة خطأ، يمكن معالجته بشكل عام
        Object status = response.get("status");
        if ("ERROR".equals(status) || "UNAUTHORIZED".equals(status)) {
            System.err.println("خطأ عام من الخادم: " + response.get("message"));
            // يمكن إضافة معالجة للأخطاء العامة هنا
        }

        // إذا كان الرد يحتوي على إجراء، يمكن معالجته
        Object action = response.get("action");
        if (action instanceof String) {
            System.out.println("رد غير مطلوب للإجراء: " + action);
        }
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("status", "ERROR");
        errorResponse.put("message", message);
        errorResponse.put("timestamp", System.currentTimeMillis());
        return errorResponse;
    }

    private void handleConnectionLoss() {
        synchronized (connectionLock) {
            if (connected) {
                connected = false;
                System.err.println("فقد الاتصال بالخادم");

                // إكمال جميع الطلبات المعلقة بخطأ
                for (Map.Entry<Integer, CompletableFuture<Map<String, Object>>> entry : pendingRequests.entrySet()) {
                    Map<String, Object> errorResponse = createErrorResponse("فقد الاتصال بالخادم");
                    entry.getValue().complete(errorResponse);
                }
                pendingRequests.clear();

                closeResources();
            }
        }
    }

    private void closeResources() {
        try {
            if (input != null) {
                input.close();
                input = null;
            }
        } catch (IOException e) {
            System.err.println("خطأ في إغلاق الإدخال: " + e.getMessage());
        }

        try {
            if (output != null) {
                output.close();
                output = null;
            }
        } catch (IOException e) {
            System.err.println("خطأ في إغلاق الإخراج: " + e.getMessage());
        }

        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
                socket = null;
            }
        } catch (IOException e) {
            System.err.println("خطأ في إغلاق المقبوس: " + e.getMessage());
        }
    }

    public void closeConnection() {
        synchronized (connectionLock) {
            connected = false;
            closeResources();

            if (requestExecutor != null && !requestExecutor.isShutdown()) {
                requestExecutor.shutdown();
                try {
                    if (!requestExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                        requestExecutor.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    requestExecutor.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }

            pendingRequests.clear();
            System.out.println("تم إغلاق اتصال الشبكة بالكامل");
        }
    }

    public boolean isConnected() {
        synchronized (connectionLock) {
            return connected && socket != null && !socket.isClosed() && socket.isConnected();
        }
    }

    public String getConnectionStatus() {
        if (isConnected()) {
            return "متصل بـ " + Config.getServerHost() + ":" + Config.getServerPort();
        } else {
            return "غير متصل";
        }
    }

    // دوال مساعدة للطلبات الشائعة
    public CompletableFuture<Map<String, Object>> login(String username, String password) {
        Map<String, Object> data = new HashMap<>();
        data.put("username", username);
        data.put("password", password);
        return sendRequest("LOGIN", data);
    }

    public CompletableFuture<Map<String, Object>> logout() {
        return sendRequest("LOGOUT", new HashMap<>());
    }

    public CompletableFuture<Map<String, Object>> getStudentGrades(int studentId) {
        Map<String, Object> data = new HashMap<>();
        data.put("studentId", studentId);
        return sendRequest("GET_GRADES", data);
    }

    public CompletableFuture<Map<String, Object>> getStudentSchedule(int studentId) {
        Map<String, Object> data = new HashMap<>();
        data.put("studentId", studentId);
        return sendRequest("GET_SCHEDULE", data);
    }

    public CompletableFuture<Map<String, Object>> getStudentAttendance(int studentId) {
        Map<String, Object> data = new HashMap<>();
        data.put("studentId", studentId);
        return sendRequest("GET_ATTENDANCE", data);
    }

    public CompletableFuture<Map<String, Object>> getStudentInfo(int studentId) {
        Map<String, Object> data = new HashMap<>();
        data.put("studentId", studentId);
        return sendRequest("GET_STUDENT_INFO", data);
    }

    public CompletableFuture<Map<String, Object>> getProfile() {
        return sendRequest("GET_PROFILE", new HashMap<>());
    }

    /**
     * إعادة الاتصال بالخادم
     */
    public boolean reconnect() {
        synchronized (connectionLock) {
            closeConnection();
            return connectToServer();
        }
    }

    /**
     * الحصول على إحصائيات الاتصال
     */
    public Map<String, Object> getConnectionStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("connected", connected);
        stats.put("pendingRequests", pendingRequests.size());
        stats.put("server", Config.getServerHost() + ":" + Config.getServerPort());
        stats.put("socketStatus", (socket != null)
                ? (socket.isConnected() ? "متصل" : "غير متصل") : "غير موجود");
        return stats;
    }
}
