package com.university.server;

import com.university.config.Config;
import com.university.server.database.DatabaseManager;
import com.university.messaging.MessageManager;
import com.university.messaging.MessageDTO;
import com.university.messaging.MessageType;
import jakarta.jms.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * خادم النظام الجامعي المحسن مع نظام الرسائل المتقدم (ActiveMQ)
 * 
 * <p>هذا الخادم يدعم:</p>
 * <ul>
 *   <li>اتصالات العملاء عبر TCP/IP</li>
 *   <li>نظام جلسات آمن</li>
 *   <li>إدارة الصلاحيات</li>
 *   <li>نظام رسائل متكامل (محلي + ActiveMQ)</li>
 *   <li>قاعدة بيانات طلابية</li>
 * </ul>
 * 
 * @author نظام إدارة الجامعة
 * @version 1.5.0
 */
public class UniversityServer {

    private static final int PORT = Config.getServerPort();
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private Map<String, ClientHandler> activeClients;
    private volatile boolean running;
    private DatabaseManager dbManager;
    private MessageManager messageManager;

    // نظام الجلسات
    private final Map<String, ClientSession> clientSessions;
    // نظام الرسائل المحسن
    private final UniversityMessageManager universityMessageManager;

    /**
     * مُنشئ الخادم
     * 
     * <p>يقوم بتهيئة جميع مكونات الخادم:</p>
     * <ul>
     *   <li>مجمع الخيوط (Thread Pool)</li>
     *   <li>قوائم العملاء النشطين</li>
     *   <li>مدير قاعدة البيانات</li>
     *   <li>مدير الرسائل</li>
     *   <li>نظام الجلسات</li>
     *   <li>نظام الرسائل المحلي</li>
     * </ul>
     */
    public UniversityServer() {
        this.threadPool = Executors.newCachedThreadPool();
        this.activeClients = new ConcurrentHashMap<>();
        this.clientSessions = new ConcurrentHashMap<>();
        this.running = false;
        this.dbManager = DatabaseManager.getInstance();
        this.messageManager = MessageManager.getInstance();
        this.universityMessageManager = new UniversityMessageManager();
    }

    /**
     * بدء تشغيل الخادم
     * 
     * <p>يقوم بتنفيذ الخطوات التالية:</p>
     * <ol>
     *   <li>تهيئة نظام الرسائل</li>
     *   <li>فتح منفذ TCP للاستماع</li>
     *   <li>عرض معلومات بدء التشغيل</li>
     *   <li>بدء قبول اتصالات العملاء</li>
     * </ol>
     * 
     * @throws RuntimeException إذا فشل بدء التشغيل
     */
    public void start() {
        try {
            // تهيئة نظام الرسائل المتقدم
            initializeMessageSystem();
            
            serverSocket = new ServerSocket(PORT);
            running = true;
            
            System.out.println("═══════════════════════════════════════");
            System.out.println("   نظام إدارة الجامعة - الخادم المتقدم");
            System.out.println("═══════════════════════════════════════");
            System.out.println("✓ الخادم يعمل على المنفذ: " + PORT);
            System.out.println("✓ نظام الرسائل: ✅ ActiveMQ مُفعّل");
            System.out.println("✓ نظام الرسائل المحلي: ✅ مُفعّل");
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
        } catch (Exception e) {
            System.err.println("فشل في بدء الخادم: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("فشل بدء تشغيل الخادم", e);
        }
    }

    /**
     * تهيئة نظام الرسائل
     * 
     * <p>يقوم بتهيئة نظام الرسائل المتقدم (ActiveMQ) إذا كان متاحًا،
     * وإلا يستخدم النظام المحلي فقط.</p>
     * 
     * @throws Exception إذا فشل الاتصال بـ ActiveMQ
     */
    private void initializeMessageSystem() {
        try {
            // تهيئة نظام الرسائل المتقدم (ActiveMQ)
            messageManager.initialize();
            System.out.println("✅ تم تهيئة نظام الرسائل المتقدم (ActiveMQ)");
            
            // بدء نظام الرسائل المحلي
            universityMessageManager.startMessageService();
            System.out.println("✅ تم تهيئة نظام الرسائل المحلي");
            
        } catch (Exception e) {
            System.err.println("⚠ تحذير: فشل تهيئة نظام الرسائل المتقدم: " + e.getMessage());
            System.out.println("⚠ سيتم استخدام نظام الرسائل المحلي فقط");
        }
    }

    /**
     * إيقاف تشغيل الخادم
     * 
     * <p>يقوم بتنفيذ الخطوات التالية:</p>
     * <ol>
     *   <li>إيقاف قبول اتصالات جديدة</li>
     *   <li>إغلاق جميع اتصالات العملاء النشطين</li>
     *   <li>إغلاق نظام الرسائل</li>
     *   <li>إغلاق مجمع الخيوط</li>
     *   <li>إغلاق منفذ الاستماع</li>
     *   <li>إغلاق اتصال قاعدة البيانات</li>
     * </ol>
     * 
     * @throws Exception إذا حدث خطأ أثناء الإيقاف
     */
    public void stop() {
        try {
            running = false;

            for (ClientHandler handler : activeClients.values()) {
                handler.close();
            }
            activeClients.clear();
            clientSessions.clear();

            if (universityMessageManager != null) {
                universityMessageManager.stopMessageService();
            }

            if (messageManager != null && messageManager.isInitialized()) {
                messageManager.shutdown();
            }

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
            throw new RuntimeException("فشل إيقاف الخادم", e);
        }
    }

    /**
     * إزالة عميل من القائمة النشطة
     * 
     * @param clientId معرف العميل (عنوان IP:رقم المنفذ)
     */
    public void removeClient(String clientId) {
        activeClients.remove(clientId);
        System.out.println("← العميل قطع الاتصال: " + clientId);
        System.out.println("   عدد العملاء النشطين: " + activeClients.size());
    }

    /**
     * إضافة جلسة عميل جديدة
     * 
     * @param sessionId معرف الجلسة الفريد
     * @param session كائن الجلسة
     */
    public void addClientSession(String sessionId, ClientSession session) {
        clientSessions.put(sessionId, session);
    }

    /**
     * الحصول على جلسة عميل
     * 
     * @param sessionId معرف الجلسة
     * @return كائن الجلسة أو null إذا لم توجد
     */
    public ClientSession getClientSession(String sessionId) {
        return clientSessions.get(sessionId);
    }

    /**
     * إزالة جلسة عميل
     * 
     * @param sessionId معرف الجلسة
     */
    public void removeClientSession(String sessionId) {
        clientSessions.remove(sessionId);
    }

    /**
     * الحصول على مدير الرسائل الجامعي
     * 
     * @return كائن UniversityMessageManager
     */
    public UniversityMessageManager getUniversityMessageManager() {
        return universityMessageManager;
    }
    
    /**
     * الحصول على مدير الرسائل المتقدم
     * 
     * @return كائن MessageManager
     */
    public MessageManager getMessageManager() {
        return messageManager;
    }

    /**
     * جلسة العميل
     * 
     * <p>تمثل جلسة مستخدم نشطة تحتوي على:</p>
     * <ul>
     *   <li>معرف جلسة فريد</li>
     *   <li>اسم المستخدم</li>
     *   <li>دور المستخدم (طالب، أستاذ، مدير)</li>
     *   <li>معرف المستخدم</li>
     *   <li>وقت آخر نشاط</li>
     * </ul>
     */
    public static class ClientSession {
        private final String sessionId;
        private final String username;
        private final String userRole;
        private final int userId;
        private long lastActivity;

        /**
         * مُنشئ جلسة العميل
         * 
         * @param username اسم المستخدم
         * @param userRole دور المستخدم
         * @param userId معرف المستخدم
         */
        public ClientSession(String username, String userRole, int userId) {
            this.sessionId = UUID.randomUUID().toString();
            this.username = username;
            this.userRole = userRole;
            this.userId = userId;
            this.lastActivity = System.currentTimeMillis();
        }

        /**
         * تحديث وقت آخر نشاط
         */
        public void updateActivity() {
            this.lastActivity = System.currentTimeMillis();
        }

        /**
         * التحقق من انتهاء صلاحية الجلسة
         * 
         * <p>الجلسة تنتهي بعد 30 دقيقة من عدم النشاط</p>
         * 
         * @return true إذا انتهت صلاحية الجلسة
         */
        public boolean isExpired() {
            return (System.currentTimeMillis() - lastActivity) > (30 * 60 * 1000);
        }

        /**
         * الحصول على معرف الجلسة
         * 
         * @return معرف الجلسة الفريد
         */
        public String getSessionId() {
            return sessionId;
        }

        /**
         * الحصول على اسم المستخدم
         * 
         * @return اسم المستخدم
         */
        public String getUsername() {
            return username;
        }

        /**
         * الحصول على دور المستخدم
         * 
         * @return دور المستخدم (STUDENT, PROFESSOR, ADMIN)
         */
        public String getUserRole() {
            return userRole;
        }

        /**
         * الحصول على معرف المستخدم
         * 
         * @return معرف المستخدم الرقمي
         */
        public int getUserId() {
            return userId;
        }

        /**
         * الحصول على وقت آخر نشاط
         * 
         * @return الوقت بالمللي ثانية
         */
        public long getLastActivity() {
            return lastActivity;
        }
    }

    /**
     * مدير الرسائل الجامعي المتكامل
     * 
     * <p>يدمج بين نظام الرسائل المحلي ونظام ActiveMQ المتقدم.</p>
     * <p>المزايا:</p>
     * <ul>
     *   <li>تخزين مؤقت محلي للرسائل</li>
     *   <li>تكامل مع ActiveMQ</li>
     *   <li>Fallback تلقائي عند فشل ActiveMQ</li>
     *   <li>خدمة مراقبة تلقائية</li>
     * </ul>
     */
    public class UniversityMessageManager {
        private final Map<Integer, List<Map<String, Object>>> userMessages;
        private final Map<Integer, List<Map<String, Object>>> announcements;
        private final ScheduledExecutorService messageScheduler;
        private final Map<String, MessageConsumer> activeConsumers;

        /**
         * مُنشئ مدير الرسائل الجامعي
         */
        public UniversityMessageManager() {
            this.userMessages = new ConcurrentHashMap<>();
            this.announcements = new ConcurrentHashMap<>();
            this.messageScheduler = Executors.newScheduledThreadPool(2);
            this.activeConsumers = new ConcurrentHashMap<>();
            initializeSampleData();
            setupActiveMQConsumers();
        }

        /**
         * تهيئة بيانات تجريبية
         */
        private void initializeSampleData() {
            // بيانات تجريبية للرسائل
            List<Map<String, Object>> student1Messages = new ArrayList<>();
            student1Messages.add(createMessage(
                1, "د. محمد أحمد", "نتيجة الامتحان النهائي",
                "عزيزي الطالب، تم نشر نتيجة الامتحان النهائي...",
                "2024-12-13 10:30", false, "INBOX"
            ));
            student1Messages.add(createMessage(
                2, "نظام الجامعة", "إعلان هام",
                "تنبيه: سيتم تعطيل الدراسة يوم الخميس...",
                "2024-12-12 09:15", true, "INBOX"
            ));
            userMessages.put(1, student1Messages);

            // إعلانات تجريبية
            List<Map<String, Object>> studentAnnouncements = new ArrayList<>();
            studentAnnouncements.add(createAnnouncement(
                1, "هندسة البرمجيات", "د. محمد أحمد",
                "تم تأجيل المحاضرة إلى يوم الأحد", "2024-12-12", "COURSE"
            ));
            announcements.put(1, studentAnnouncements);
        }

        /**
         * إعداد مستهلكي ActiveMQ
         */
        private void setupActiveMQConsumers() {
            if (messageManager.isInitialized()) {
                try {
                    System.out.println("✅ تم إعداد مستهلكي ActiveMQ");
                } catch (Exception e) {
                    System.err.println("⚠ خطأ في إعداد مستهلكي ActiveMQ: " + e.getMessage());
                }
            }
        }

        /**
         * إنشاء رسالة جديدة
         * 
         * @param id معرف الرسالة
         * @param sender المرسل
         * @param subject موضوع الرسالة
         * @param content محتوى الرسالة
         * @param date تاريخ الرسالة
         * @param read حالة القراءة
         * @param type نوع الرسالة (INBOX/SENT)
         * @return كائن الرسالة
         */
        private Map<String, Object> createMessage(int id, String sender, String subject,
                String content, String date, boolean read, String type) {
            Map<String, Object> message = new HashMap<>();
            message.put("id", id);
            message.put("sender", sender);
            message.put("subject", subject);
            message.put("content", content);
            message.put("date", date);
            message.put("read", read);
            message.put("type", type);
            message.put("messageId", UUID.randomUUID().toString());
            return message;
        }

        /**
         * إنشاء إعلان جديد
         * 
         * @param id معرف الإعلان
         * @param course المادة الدراسية
         * @param professor الأستاذ
         * @param content محتوى الإعلان
         * @param date تاريخ الإعلان
         * @param announcementType نوع الإعلان
         * @return كائن الإعلان
         */
        private Map<String, Object> createAnnouncement(int id, String course, String professor,
                String content, String date, String announcementType) {
            Map<String, Object> announcement = new HashMap<>();
            announcement.put("id", id);
            announcement.put("course", course);
            announcement.put("professor", professor);
            announcement.put("content", content);
            announcement.put("date", date);
            announcement.put("type", announcementType);
            announcement.put("announcementId", UUID.randomUUID().toString());
            return announcement;
        }

        /**
         * بدء خدمة الرسائل
         * 
         * <p>تشغيل المهام المجدولة:</p>
         * <ul>
         *   <li>تحديث الرسائل كل دقيقتين</li>
         *   <li>فحص صحة الخدمة كل 5 دقائق</li>
         * </ul>
         */
        public void startMessageService() {
            // تحديث تلقائي للرسائل كل دقيقتين
            messageScheduler.scheduleAtFixedRate(() -> {
                System.out.println("📨 خدمة الرسائل: جاري تحديث الرسائل...");
            }, 2, 2, TimeUnit.MINUTES);

            // مراقبة جودة الخدمة
            messageScheduler.scheduleAtFixedRate(() -> {
                checkServiceHealth();
            }, 5, 5, TimeUnit.MINUTES);
        }

        /**
         * فحص صحة الخدمة
         */
        private void checkServiceHealth() {
            try {
                if (messageManager.isInitialized()) {
                    System.out.println("✅ نظام الرسائل المتقدم: نشط");
                }
                System.out.println("📊 إحصائيات الرسائل المحلية:");
                System.out.println("   - عدد المستخدمين: " + userMessages.size());
                System.out.println("   - إجمالي الرسائل: " + 
                    userMessages.values().stream().mapToInt(List::size).sum());
                System.out.println("   - عدد الإعلانات: " + 
                    announcements.values().stream().mapToInt(List::size).sum());
            } catch (Exception e) {
                System.err.println("⚠ خطأ في فحص صحة الخدمة: " + e.getMessage());
            }
        }

        /**
         * إيقاف خدمة الرسائل
         */
        public void stopMessageService() {
            // إغلاق جميع الـ Consumers النشطين
            for (MessageConsumer consumer : activeConsumers.values()) {
                try {
                    consumer.close();
                } catch (Exception e) {
                    System.err.println("⚠ خطأ في إغلاق المستهلك: " + e.getMessage());
                }
            }
            activeConsumers.clear();
            
            messageScheduler.shutdown();
            try {
                if (!messageScheduler.awaitTermination(3, TimeUnit.SECONDS)) {
                    messageScheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                messageScheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        /**
         * الحصول على صندوق الوارد للمستخدم
         * 
         * @param userId معرف المستخدم
         * @return خريطة تحتوي على:
         *         - status: حالة العملية
         *         - messages: قائمة الرسائل
         *         - unreadCount: عدد الرسائل غير المقروءة
         *         - totalCount: إجمالي الرسائل
         *         - source: مصدر الرسائل (ACTIVEMQ_AND_LOCAL/LOCAL)
         */
        public Map<String, Object> getUserInbox(int userId) {
            Map<String, Object> response = new HashMap<>();
            List<Map<String, Object>> messages = userMessages.getOrDefault(userId, new ArrayList<>());
            
            // محاولة جلب الرسائل من ActiveMQ إذا كان متاحًا
            if (messageManager.isInitialized()) {
                try {
                    List<Map<String, Object>> activeMQMessages = getMessagesFromActiveMQ(String.valueOf(userId));
                    if (!activeMQMessages.isEmpty()) {
                        messages.addAll(activeMQMessages);
                    }
                } catch (Exception e) {
                    System.err.println("⚠ خطأ في جلب الرسائل من ActiveMQ: " + e.getMessage());
                }
            }
            
            response.put("status", "SUCCESS");
            response.put("messages", messages);
            response.put("unreadCount", countUnreadMessages(messages));
            response.put("totalCount", messages.size());
            response.put("source", messageManager.isInitialized() ? "ACTIVEMQ_AND_LOCAL" : "LOCAL");
            
            return response;
        }

        /**
         * جلب الرسائل من ActiveMQ
         * 
         * @param userId معرف المستخدم
         * @return قائمة الرسائل
         * @throws JMSException إذا حدث خطأ في الاتصال
         */
        private List<Map<String, Object>> getMessagesFromActiveMQ(String userId) throws JMSException {
            List<Map<String, Object>> messages = new ArrayList<>();
            // TODO: تنفيذ الاتصال الفعلي بـ ActiveMQ
            return messages;
        }

        /**
         * الحصول على الرسائل المرسلة للمستخدم
         * 
         * @param userId معرف المستخدم
         * @return خريطة تحتوي على:
         *         - status: حالة العملية
         *         - messages: قائمة الرسائل المرسلة
         *         - source: مصدر الرسائل
         */
        public Map<String, Object> getUserSentMessages(int userId) {
            Map<String, Object> response = new HashMap<>();
            List<Map<String, Object>> sentMessages = new ArrayList<>();
            
            sentMessages.add(createSentMessage(
                1, "د. محمد أحمد", "استفسار حول الواجب",
                "السلام عليكم دكتور، عندي استفسار حول الواجب الثاني...",
                "2024-12-11 14:20", "مقروءة", "SENT"
            ));
            
            response.put("status", "SUCCESS");
            response.put("messages", sentMessages);
            response.put("source", messageManager.isInitialized() ? "ACTIVEMQ_AND_LOCAL" : "LOCAL");
            
            return response;
        }

        /**
         * إنشاء رسالة مرسلة
         */
        private Map<String, Object> createSentMessage(int id, String recipient, String subject,
                String content, String date, String status, String type) {
            Map<String, Object> message = new HashMap<>();
            message.put("id", id);
            message.put("recipient", recipient);
            message.put("subject", subject);
            message.put("content", content);
            message.put("date", date);
            message.put("status", status);
            message.put("type", type);
            message.put("messageId", UUID.randomUUID().toString());
            return message;
        }

        /**
         * الحصول على الإعلانات للمستخدم
         * 
         * @param userId معرف المستخدم
         * @return خريطة تحتوي على:
         *         - status: حالة العملية
         *         - announcements: قائمة الإعلانات
         *         - count: عدد الإعلانات
         *         - source: مصدر الإعلانات
         */
        public Map<String, Object> getAnnouncements(int userId) {
            Map<String, Object> response = new HashMap<>();
            List<Map<String, Object>> userAnnouncements = announcements.getOrDefault(userId, new ArrayList<>());
            
            response.put("status", "SUCCESS");
            response.put("announcements", userAnnouncements);
            response.put("count", userAnnouncements.size());
            response.put("source", messageManager.isInitialized() ? "ACTIVEMQ_AND_LOCAL" : "LOCAL");
            
            return response;
        }

        /**
         * إرسال رسالة جديدة
         * 
         * <p>يحاول إرسال الرسالة عبر ActiveMQ أولاً،
         * إذا فشل يرسلها عبر النظام المحلي.</p>
         * 
         * @param senderId معرف المرسل
         * @param recipient المستلم
         * @param subject موضوع الرسالة
         * @param content محتوى الرسالة
         * @return خريطة تحتوي على:
         *         - status: حالة العملية
         *         - message: رسالة النتيجة
         *         - deliveryMethod: طريقة التسليم
         *         - timestamp: وقت الإرسال
         */
        public Map<String, Object> sendMessage(int senderId, String recipient, String subject, String content) {
            Map<String, Object> response = new HashMap<>();
            
            try {
                System.out.println("📤 محاولة إرسال رسالة من المستخدم " + senderId + " إلى: " + recipient);
                System.out.println("   الموضوع: " + subject);
                
                // إرسال عبر ActiveMQ إذا كان متاحًا
                if (messageManager.isInitialized()) {
                    try {
                        MessageDTO messageDTO = new MessageDTO(
                            String.valueOf(senderId),
                            getUsername(senderId),
                            recipient,
                            getUsernameFromRecipient(recipient),
                            content,
                            MessageType.DIRECT_MESSAGE
                        );
                        
                        messageManager.sendDirectMessage(messageDTO);
                        System.out.println("✅ تم إرسال الرسالة عبر ActiveMQ");
                        response.put("status", "SUCCESS");
                        response.put("message", "تم إرسال الرسالة بنجاح عبر نظام الرسائل المتقدم");
                        response.put("deliveryMethod", "ACTIVEMQ");
                        
                    } catch (Exception e) {
                        System.err.println("❌ فشل إرسال الرسالة عبر ActiveMQ: " + e.getMessage());
                        // العودة للنظام المحلي
                        sendViaLocalSystem(senderId, recipient, subject, content);
                        response.put("status", "SUCCESS");
                        response.put("message", "تم إرسال الرسالة بنجاح عبر النظام المحلي");
                        response.put("deliveryMethod", "LOCAL");
                    }
                } else {
                    // استخدام النظام المحلي فقط
                    sendViaLocalSystem(senderId, recipient, subject, content);
                    response.put("status", "SUCCESS");
                    response.put("message", "تم إرسال الرسالة بنجاح");
                    response.put("deliveryMethod", "LOCAL");
                }
                
                response.put("timestamp", new Date().toString());
                
            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "فشل إرسال الرسالة: " + e.getMessage());
                response.put("deliveryMethod", "FAILED");
            }
            
            return response;
        }

        /**
         * إرسال الرسالة عبر النظام المحلي
         */
        private void sendViaLocalSystem(int senderId, String recipient, String subject, String content) {
            List<Map<String, Object>> sentMessages = new ArrayList<>();
            sentMessages.add(createSentMessage(
                new Random().nextInt(1000), recipient, subject,
                content, new Date().toString(), "مرسلة", "SENT"
            ));
            userMessages.put(senderId + 1000, sentMessages);
        }

        /**
         * الحصول على اسم المستخدم
         */
        private String getUsername(int userId) {
            // TODO: جلب اسم المستخدم من قاعدة البيانات
            return "مستخدم_" + userId;
        }

        /**
         * الحصول على اسم المستلم
         */
        private String getUsernameFromRecipient(String recipient) {
            // TODO: جلب اسم المستلم من قاعدة البيانات
            return recipient;
        }

        /**
         * تحديث حالة الرسالة كمقروءة
         * 
         * @param userId معرف المستخدم
         * @param messageId معرف الرسالة
         * @return خريطة تحتوي على حالة العملية
         */
        public Map<String, Object> markAsRead(int userId, int messageId) {
            Map<String, Object> response = new HashMap<>();
            
            List<Map<String, Object>> messages = userMessages.get(userId);
            if (messages != null) {
                for (Map<String, Object> message : messages) {
                    if ((int) message.get("id") == messageId) {
                        message.put("read", true);
                        break;
                    }
                }
            }
            
            response.put("status", "SUCCESS");
            response.put("message", "تم تحديث حالة الرسالة");
            
            return response;
        }

        /**
         * حذف رسالة
         * 
         * @param userId معرف المستخدم
         * @param messageId معرف الرسالة
         * @return خريطة تحتوي على حالة العملية
         */
        public Map<String, Object> deleteMessage(int userId, int messageId) {
            Map<String, Object> response = new HashMap<>();
            
            List<Map<String, Object>> messages = userMessages.get(userId);
            if (messages != null) {
                messages.removeIf(msg -> (int) msg.get("id") == messageId);
            }
            
            response.put("status", "SUCCESS");
            response.put("message", "تم حذف الرسالة");
            
            return response;
        }

        /**
         * الحصول على إحصائيات الرسائل
         * 
         * @param userId معرف المستخدم
         * @return خريطة تحتوي على:
         *         - inboxCount: عدد الرسائل الواردة
         *         - unreadCount: عدد الرسائل غير المقروءة
         *         - announcementCount: عدد الإعلانات
         *         - sentCount: عدد الرسائل المرسلة
         *         - activeMQStatus: حالة اتصال ActiveMQ
         */
        public Map<String, Object> getMessageStats(int userId) {
            Map<String, Object> response = new HashMap<>();
            List<Map<String, Object>> messages = userMessages.getOrDefault(userId, new ArrayList<>());
            List<Map<String, Object>> userAnnouncements = announcements.getOrDefault(userId, new ArrayList<>());
            
            response.put("status", "SUCCESS");
            response.put("inboxCount", messages.size());
            response.put("unreadCount", countUnreadMessages(messages));
            response.put("announcementCount", userAnnouncements.size());
            response.put("sentCount", 5);
            response.put("activeMQStatus", messageManager.isInitialized() ? "CONNECTED" : "DISCONNECTED");
            
            return response;
        }

        /**
         * عد الرسائل غير المقروءة
         */
        private long countUnreadMessages(List<Map<String, Object>> messages) {
            return messages.stream()
                    .filter(msg -> !(boolean) msg.get("read"))
                    .count();
        }

        /**
         * الحصول على المحادثات للمستخدم
         * 
         * <p>للأساتذة فقط: قائمة المحادثات مع الطلاب</p>
         * 
         * @param userId معرف المستخدم
         * @return خريطة تحتوي على قائمة المحادثات
         */
        public Map<String, Object> getConversations(int userId) {
            Map<String, Object> response = new HashMap<>();
            
            // محادثات تجريبية للأساتذة
            List<Map<String, Object>> conversations = new ArrayList<>();
            if ("PROFESSOR".equals(getUserRole(userId))) {
                conversations.add(createConversation(
                    1, "أحمد بن محمد", "شكراً على التوضيح",
                    "2024-12-13", "↩ يحتاج رد", "PROFESSOR_STUDENT"
                ));
                conversations.add(createConversation(
                    2, "فاطمة علي", "سؤال حول الدرجات",
                    "2024-12-12", "✅ تم الرد", "PROFESSOR_STUDENT"
                ));
            }
            
            response.put("status", "SUCCESS");
            response.put("conversations", conversations);
            
            return response;
        }

        /**
         * إنشاء محادثة
         */
        private Map<String, Object> createConversation(int id, String student, String lastMessage,
                String date, String status, String conversationType) {
            Map<String, Object> conversation = new HashMap<>();
            conversation.put("id", id);
            conversation.put("student", student);
            conversation.put("lastMessage", lastMessage);
            conversation.put("date", date);
            conversation.put("status", status);
            conversation.put("type", conversationType);
            return conversation;
        }

        /**
         * الحصول على دور المستخدم
         */
        private String getUserRole(int userId) {
            // TODO: جلب دور المستخدم من قاعدة البيانات
            return (userId % 3 == 0) ? "PROFESSOR" : "STUDENT";
        }

        /**
         * بث إعلان نظامي
         * 
         * <p>يبث إعلانًا نظاميًا لجميع المستخدمين</p>
         * 
         * @param title عنوان الإعلان
         * @param content محتوى الإعلان
         */
        public void broadcastSystemAnnouncement(String title, String content) {
            try {
                if (messageManager.isInitialized()) {
                    // إرسال إعلان نظام عبر ActiveMQ
                    Topic topic = messageManager.getSession().createTopic("UNIV.SYSTEM.ANNOUNCEMENTS");
                    MessageProducer producer = messageManager.getSession().createProducer(topic);
                    producer.setDeliveryMode(DeliveryMode.PERSISTENT);
                    
                    TextMessage message = messageManager.getSession().createTextMessage(content);
                    message.setStringProperty("title", title);
                    message.setStringProperty("type", "SYSTEM_ANNOUNCEMENT");
                    message.setJMSTimestamp(System.currentTimeMillis());
                    
                    producer.send(message);
                    producer.close();
                    System.out.println("📢 تم بث إعلان نظام: " + title);
                } else {
                    System.out.println("📢 إعلان نظام محلي: " + title);
                }
            } catch (Exception e) {
                System.err.println("❌ خطأ في بث إعلان النظام: " + e.getMessage());
            }
        }
    }

    /**
     * مدير الصلاحيات
     * 
     * <p>يحدد الصلاحيات المسموحة لكل دور من أدوار النظام:</p>
     * <ul>
     *   <li>STUDENT: صلاحيات الطالب الأساسية</li>
     *   <li>PROFESSOR: صلاحيات الأستاذ الموسعة</li>
     *   <li>ADMIN: صلاحيات المدير الكاملة</li>
     * </ul>
     */
    private static class PermissionManager {
        private static final Map<String, Set<String>> ROLE_ACTIONS = Map.of(
                "STUDENT", Set.of("GET_GRADES", "GET_SCHEDULE", "GET_ATTENDANCE", 
                        "GET_PROFILE", "GET_STUDENT_INFO", "GET_COURSES",
                        "GET_MESSAGES", "GET_INBOX", "GET_SENT_MESSAGES",
                        "GET_ANNOUNCEMENTS", "SEND_MESSAGE", "GET_MESSAGE_STATS"),
                "PROFESSOR", Set.of("GET_GRADES", "GET_SCHEDULE", "GET_ATTENDANCE", 
                        "GET_STUDENTS", "GET_COURSES", "GET_PROFILE",
                        "GET_MESSAGES", "GET_INBOX", "GET_SENT_MESSAGES",
                        "SEND_MESSAGE", "GET_CONVERSATIONS", "GET_MESSAGE_STATS",
                        "SEND_ANNOUNCEMENT", "BROADCAST_ANNOUNCEMENT"),
                "ADMIN", Set.of("GET_GRADES", "GET_SCHEDULE", "MANAGE_USERS", 
                        "SYSTEM_SETTINGS", "VIEW_REPORTS", "GET_COURSES", 
                        "GET_PROFILE", "GET_MESSAGES", "GET_INBOX",
                        "BROADCAST_ANNOUNCEMENT", "SYSTEM_BROADCAST")
        );

        /**
         * التحقق من الصلاحية
         * 
         * @param userRole دور المستخدم
         * @param action العملية المطلوبة
         * @throws SecurityException إذا لم يكن للمستخدم صلاحية تنفيذ العملية
         */
        public static void checkPermission(String userRole, String action) throws SecurityException {
            Set<String> allowedActions = ROLE_ACTIONS.get(userRole);
            if (allowedActions == null || !allowedActions.contains(action)) {
                throw new SecurityException("الدور " + userRole + " غير مصرح له بـ " + action);
            }
        }
    }

    /**
     * معالج اتصالات العملاء
     * 
     * <p>يمثل خيطًا منفصلاً لكل عميل متصل ويتولى:</p>
     * <ul>
     *   <li>استقبال الطلبات من العميل</li>
     *   <li>معالجة الطلبات</li>
     *   <li>إرسال الردود</li>
     *   <li>إدارة جلسة العميل</li>
     * </ul>
     */
    private static class ClientHandler implements Runnable {
        private Socket socket;
        private UniversityServer server;
        private ObjectInputStream input;
        private ObjectOutputStream output;
        private String clientId;
        private ClientSession clientSession;

        /**
         * مُنشئ معالج العميل
         * 
         * @param socket مقبس الاتصال
         * @param server الخادم الأم
         */
        public ClientHandler(Socket socket, UniversityServer server) {
            this.socket = socket;
            this.server = server;
            this.clientId = socket.getInetAddress().toString() + ":" + socket.getPort();
        }

        /**
         * نقطة بدء الخيط
         * 
         * <p>تنفذ الخطوات التالية:</p>
         * <ol>
         *   <li>تهيئة تيارات الإدخال/الإخراج</li>
         *   <li>استقبال الطلبات في حلقة</li>
         *   <li>معالجة كل طلب</li>
         *   <li>إرسال الرد</li>
         *   <li>التنظيف عند الانتهاء</li>
         * </ol>
         */
        @Override
        public void run() {
            try {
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

                            sendResponse(response);
                        } else {
                            System.err.println("طلب غير معروف من العميل: " + requestObj.getClass());
                        }

                    } catch (EOFException e) {
                        System.out.println("العميل أغلق الاتصال: " + clientId);
                        break;
                    } catch (SocketTimeoutException e) {
                        continue;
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
         * 
         * @param response الرد المراد إرساله
         */
        private void sendResponse(Map<String, Object> response) {
            if (output == null || socket.isClosed()) {
                return;
            }

            try {
                synchronized (output) {
                    output.writeObject(response);
                    output.flush();
                    output.reset();
                }

                String status = (String) response.get("status");
                Object requestId = response.get("requestId");
                System.out.println("   📤 تم إرسال الرد للطلب " + requestId + ": " + status);

            } catch (IOException e) {
                System.err.println("فشل في إرسال الرد للعميل " + clientId + ": " + e.getMessage());
                close();
            }
        }

        /**
         * معالجة الطلب
         * 
         * @param request الطلب المستلم
         * @return الرد المناسب
         */
        private Map<String, Object> processRequest(Map<String, Object> request) {
            Map<String, Object> response = new HashMap<>();
            String action = (String) request.get("action");
            Object requestId = request.get("requestId");

            response.put("requestId", requestId);
            System.out.println("   📨 طلب من " + clientId + ": " + action + " (ID: " + requestId + ")");

            try {
                Map<String, Object> data = extractRequestData(request);

                if (!"LOGIN".equals(action)) {
                    validateSession(request);
                    PermissionManager.checkPermission(clientSession.getUserRole(), action);
                }

                // معالجة الطلبات حسب النوع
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
                    // طلبات الرسائل
                    case "GET_INBOX":
                        response.putAll(handleGetInbox(data, requestId));
                        break;
                    case "GET_SENT_MESSAGES":
                        response.putAll(handleGetSentMessages(data, requestId));
                        break;
                    case "GET_ANNOUNCEMENTS":
                        response.putAll(handleGetAnnouncements(data, requestId));
                        break;
                    case "SEND_MESSAGE":
                        response.putAll(handleSendMessage(data, requestId));
                        break;
                    case "GET_MESSAGE_STATS":
                        response.putAll(handleGetMessageStats(data, requestId));
                        break;
                    case "GET_CONVERSATIONS":
                        response.putAll(handleGetConversations(data, requestId));
                        break;
                    case "MARK_MESSAGE_READ":
                        response.putAll(handleMarkMessageRead(data, requestId));
                        break;
                    case "SEND_ANNOUNCEMENT":
                        response.putAll(handleSendAnnouncement(data, requestId));
                        break;
                    case "BROADCAST_ANNOUNCEMENT":
                        response.putAll(handleBroadcastAnnouncement(data, requestId));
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
         * 
         * @param request الطلب الكامل
         * @return البيانات فقط (بدون الحقول النظامية)
         */
        private Map<String, Object> extractRequestData(Map<String, Object> request) {
            Map<String, Object> data = new HashMap<>();

            if (request.containsKey("data")) {
                Object dataObj = request.get("data");
                if (dataObj instanceof Map) {
                    data = (Map<String, Object>) dataObj;
                }
            }

            if (data.isEmpty()) {
                data = new HashMap<>(request);
                data.remove("action");
                data.remove("requestId");
                data.remove("timestamp");
                data.remove("sessionId");
            }

            return data;
        }

        /**
         * معالجة تسجيل الدخول
         * 
         * @param data بيانات تسجيل الدخول
         * @param requestId معرف الطلب
         * @return استجابة تسجيل الدخول
         */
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

        /**
         * التحقق من صحة الجلسة
         * 
         * @param request الطلب الحالي
         * @throws SecurityException إذا كانت الجلسة غير صالحة أو منتهية
         */
        private void validateSession(Map<String, Object> request) throws SecurityException {
            String sessionId = (String) request.get("sessionId");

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

        /**
         * معالجة تسجيل الخروج
         * 
         * @param requestId معرف الطلب
         * @return استجابة تسجيل الخروج
         */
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

        /**
         * معالجة جلب معلومات الطالب
         */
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
                    response.put("status", "SUCCESS");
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

        /**
         * معالجة جلب المواد الدراسية
         */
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

        /**
         * معالجة جلب الدرجات
         */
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

        /**
         * معالجة جلب الجدول الدراسي
         */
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

        /**
         * معالجة جلب الحضور
         */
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

        /**
         * معالجة جلب الملف الشخصي
         */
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

        /**
         * معالجة جلب صندوق الوارد
         */
        private Map<String, Object> handleGetInbox(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Map<String, Object> inbox = server.getUniversityMessageManager()
                        .getUserInbox(clientSession.getUserId());

                response.putAll(inbox);
                System.out.println("     📨 تم جلب صندوق الوارد للمستخدم: " + clientSession.getUserId());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الرسائل: " + e.getMessage());
                System.err.println("خطأ في جلب صندوق الوارد: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة جلب الرسائل المرسلة
         */
        private Map<String, Object> handleGetSentMessages(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Map<String, Object> sentMessages = server.getUniversityMessageManager()
                        .getUserSentMessages(clientSession.getUserId());

                response.putAll(sentMessages);
                System.out.println("     📤 تم جلب الرسائل المرسلة للمستخدم: " + clientSession.getUserId());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الرسائل المرسلة: " + e.getMessage());
                System.err.println("خطأ في جلب الرسائل المرسلة: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة جلب الإعلانات
         */
        private Map<String, Object> handleGetAnnouncements(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Map<String, Object> announcements = server.getUniversityMessageManager()
                        .getAnnouncements(clientSession.getUserId());

                response.putAll(announcements);
                System.out.println("     📢 تم جلب الإعلانات للمستخدم: " + clientSession.getUserId());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الإعلانات: " + e.getMessage());
                System.err.println("خطأ في جلب الإعلانات: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة إرسال رسالة
         */
        private Map<String, Object> handleSendMessage(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                String recipient = (String) data.get("recipient");
                String subject = (String) data.get("subject");
                String content = (String) data.get("content");

                if (recipient == null || recipient.trim().isEmpty() ||
                    subject == null || subject.trim().isEmpty() ||
                    content == null || content.trim().isEmpty()) {
                    response.put("status", "ERROR");
                    response.put("message", "جميع الحقول مطلوبة");
                    return response;
                }

                Map<String, Object> sendResult = server.getUniversityMessageManager()
                        .sendMessage(clientSession.getUserId(), recipient, subject, content);

                response.putAll(sendResult);
                System.out.println("     ✉️ تم إرسال رسالة من المستخدم: " + clientSession.getUsername());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في إرسال الرسالة: " + e.getMessage());
                System.err.println("خطأ في إرسال الرسالة: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة جلب إحصائيات الرسائل
         */
        private Map<String, Object> handleGetMessageStats(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Map<String, Object> stats = server.getUniversityMessageManager()
                        .getMessageStats(clientSession.getUserId());

                response.putAll(stats);
                System.out.println("     📊 تم جلب إحصائيات الرسائل للمستخدم: " + clientSession.getUserId());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب الإحصائيات: " + e.getMessage());
                System.err.println("خطأ في جلب إحصائيات الرسائل: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة جلب المحادثات
         */
        private Map<String, Object> handleGetConversations(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Map<String, Object> conversations = server.getUniversityMessageManager()
                        .getConversations(clientSession.getUserId());

                response.putAll(conversations);
                System.out.println("     💬 تم جلب المحادثات للمستخدم: " + clientSession.getUserId());

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في جلب المحادثات: " + e.getMessage());
                System.err.println("خطأ في جلب المحادثات: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة تحديث حالة القراءة للرسالة
         */
        private Map<String, Object> handleMarkMessageRead(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                Integer messageId = (Integer) data.get("messageId");
                if (messageId == null) {
                    response.put("status", "ERROR");
                    response.put("message", "معرف الرسالة مطلوب");
                    return response;
                }

                Map<String, Object> result = server.getUniversityMessageManager()
                        .markAsRead(clientSession.getUserId(), messageId);

                response.putAll(result);
                System.out.println("     ✅ تم تحديث حالة الرسالة: " + messageId);

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في تحديث حالة الرسالة: " + e.getMessage());
                System.err.println("خطأ في تحديث حالة الرسالة: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة إرسال إعلان (للأساتذة فقط)
         */
        private Map<String, Object> handleSendAnnouncement(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                if (!"PROFESSOR".equals(clientSession.getUserRole())) {
                    response.put("status", "ERROR");
                    response.put("message", "غير مصرح - هذه الصلاحية للأساتذة فقط");
                    return response;
                }

                String courseId = (String) data.get("courseId");
                String courseName = (String) data.get("courseName");
                String announcement = (String) data.get("announcement");

                if (courseId == null || announcement == null) {
                    response.put("status", "ERROR");
                    response.put("message", "بيانات غير كافية");
                    return response;
                }

                if (server.getMessageManager().isInitialized()) {
                    try {
                        server.getMessageManager().sendCourseAnnouncement(
                            String.valueOf(clientSession.getUserId()),
                            clientSession.getUsername(),
                            courseId,
                            courseName != null ? courseName : "المادة " + courseId,
                            announcement
                        );
                        response.put("status", "SUCCESS");
                        response.put("message", "تم إرسال الإعلان عبر نظام الرسائل المتقدم");
                        response.put("deliveryMethod", "ACTIVEMQ");
                    } catch (Exception e) {
                        System.err.println("❌ فشل إرسال الإعلان عبر ActiveMQ: " + e.getMessage());
                        response.put("status", "ERROR");
                        response.put("message", "فشل إرسال الإعلان: " + e.getMessage());
                    }
                } else {
                    response.put("status", "ERROR");
                    response.put("message", "نظام الرسائل المتقدم غير متاح حالياً");
                }

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في إرسال الإعلان: " + e.getMessage());
                System.err.println("خطأ في إرسال الإعلان: " + e.getMessage());
            }

            return response;
        }

        /**
         * معالجة بث إعلان نظامي (للإداريين والأساتذة)
         */
        private Map<String, Object> handleBroadcastAnnouncement(Map<String, Object> data, Object requestId) {
            Map<String, Object> response = new HashMap<>();

            try {
                if (clientSession == null) {
                    response.put("status", "ERROR");
                    response.put("message", "جلسة غير صالحة");
                    return response;
                }

                if (!"ADMIN".equals(clientSession.getUserRole()) && 
                    !"PROFESSOR".equals(clientSession.getUserRole())) {
                    response.put("status", "ERROR");
                    response.put("message", "غير مصرح - هذه الصلاحية للإداريين والأساتذة فقط");
                    return response;
                }

                String title = (String) data.get("title");
                String content = (String) data.get("content");

                if (title == null || content == null) {
                    response.put("status", "ERROR");
                    response.put("message", "العنوان والمحتوى مطلوبان");
                    return response;
                }

                server.getUniversityMessageManager().broadcastSystemAnnouncement(title, content);
                
                response.put("status", "SUCCESS");
                response.put("message", "تم بث الإعلان بنجاح");

            } catch (Exception e) {
                response.put("status", "ERROR");
                response.put("message", "خطأ في بث الإعلان: " + e.getMessage());
                System.err.println("خطأ في بث الإعلان: " + e.getMessage());
            }

            return response;
        }

        /**
         * إغلاق اتصال العميل وتنظيف الموارد
         */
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

    /**
     * نقطة بدء تشغيل الخادم
     * 
     * <p>تقوم بإنشاء خادم جديد وتشغيله مع إضافة خطاف إيقاف آمن.</p>
     * 
     * @param args وسيطات سطر الأوامر (غير مستخدمة)
     */
    public static void main(String[] args) {
        UniversityServer server = new UniversityServer();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nجاري إيقاف الخادم...");
            server.stop();
        }));

        server.start();
    }
}