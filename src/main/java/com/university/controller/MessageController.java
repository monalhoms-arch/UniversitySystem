package com.university.controller;

import com.university.messaging.*;
import com.university.models.Message;
import com.university.repository.MessageRepository;
import javax.jms.JMSException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MessageController {
    private MessageRepository messageRepository;
    private MessageManager messageManager;
    
    public MessageController() {
        this.messageRepository = MessageRepository.getInstance();
        this.messageManager = MessageManager.getInstance();
    }
    
    public void initializeSystem() {
        try {
            try {
                messageManager.initialize();
            } catch (jakarta.jms.JMSException ex) {
                Logger.getLogger(MessageController.class.getName()).log(Level.SEVERE, null, ex);
            }
            System.out.println("✅ نظام الرسائل جاهز للعمل");
        } catch (JMSException e) {
            System.err.println("❌ فشل تهيئة نظام الرسائل: " + e.getMessage());
            System.out.println("⚠️  سيتم استخدام نظام رسائل محاكي");
        }
    }

    // إرسال رسالة مباشرة
    public void sendDirectMessage(String senderId, String senderType, String senderName,
            String receiverId, String receiverType, String receiverName,
            String subject, String content) {
        try {
            // إنشاء MessageDTO
            MessageDTO messageDTO = new MessageDTO(
                    senderId, senderName, receiverId, receiverName, content,
                    MessageType.DIRECT_MESSAGE
            );
            messageDTO.setSubject(subject);

            // إرسال عبر ActiveMQ
            messageManager.sendDirectMessage(messageDTO);

            // حفظ في قاعدة البيانات المحلية
            Message message = new Message(
                    senderId, senderType, receiverId, receiverType,
                    subject, content, "DIRECT"
            );
            message.markAsDelivered();
            messageRepository.save(message);

            System.out.println("✅ تم إرسال الرسالة بنجاح");

        } catch (Exception e) {
            System.err.println("❌ فشل إرسال الرسالة: " + e.getMessage());
            // حفظ الرسالة محلياً على الأقل
            Message message = new Message(
                    senderId, senderType, receiverId, receiverType,
                    subject, content, "DIRECT"
            );
            message.setStatus("FAILED");
            messageRepository.save(message);
        }
    }

    // إرسال إعلان مادة
    public void sendCourseAnnouncement(String professorId, String professorName,
            String courseId, String courseName, String announcement) {
        try {
            messageManager.sendCourseAnnouncement(
                    professorId, professorName, courseId, courseName, announcement
            );

            // حفظ الإعلان كرسالة نظامية
            Message message = new Message(
                    professorId, "PROFESSOR", "ALL_STUDENTS", "STUDENT",
                    "إعلان مادة: " + courseName, announcement, "ANNOUNCEMENT"
            );
            messageRepository.save(message);

            System.out.println("✅ تم نشر الإعلان بنجاح");

        } catch (Exception e) {
            System.err.println("❌ فشل نشر الإعلان: " + e.getMessage());
        }
    }

    // استعراض رسائل المستخدم
    public void showUserMessages(String userId, String userType, String userName) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println("📨 رسائل " + (userType.equals("STUDENT") ? "الطالب" : "الأستاذ") + ": " + userName);
        System.out.println("=".repeat(70));

        List<Message> receivedMessages = messageRepository.findByReceiverId(userId);
        List<Message> sentMessages = messageRepository.findBySenderId(userId);

        System.out.println("\n📥 الرسائل الواردة (" + receivedMessages.size() + "):");
        if (receivedMessages.isEmpty()) {
            System.out.println("   لا توجد رسائل واردة");
        } else {
            for (int i = 0; i < receivedMessages.size(); i++) {
                Message msg = receivedMessages.get(i);
                String status = msg.isRead() ? "✅ مقروءة" : "🔴 غير مقروءة";
                System.out.printf("%d. %s [%s] من: %s\n",
                        i + 1, status, msg.getSubject(), msg.getSenderId());
                System.out.println("   📝 "
                        + (msg.getContent().length() > 50
                        ? msg.getContent().substring(0, 50) + "..." : msg.getContent()));
                System.out.println("   🕒 " + msg.getSentAt());
                System.out.println();
            }
        }

        System.out.println("\n📤 الرسائل المرسلة (" + sentMessages.size() + "):");
        if (sentMessages.isEmpty()) {
            System.out.println("   لا توجد رسائل مرسلة");
        } else {
            for (int i = 0; i < sentMessages.size(); i++) {
                Message msg = sentMessages.get(i);
                System.out.printf("%d. إلى: %s [%s]\n",
                        i + 1, msg.getReceiverId(), msg.getSubject());
                System.out.println("   📝 "
                        + (msg.getContent().length() > 50
                        ? msg.getContent().substring(0, 50) + "..." : msg.getContent()));
                System.out.println("   🕒 " + msg.getSentAt());
                System.out.println("   📊 الحالة: " + msg.getStatus());
                System.out.println();
            }
        }

        long unreadCount = messageRepository.countUnreadMessages(userId);
        System.out.println("\n📊 الإحصائيات:");
        System.out.println("   • الرسائل الواردة: " + receivedMessages.size());
        System.out.println("   • الرسائل المرسلة: " + sentMessages.size());
        System.out.println("   • الرسائل غير المقروءة: " + unreadCount);
        System.out.println("=".repeat(70));
    }

    // قراءة رسالة محددة
    public void readMessage(String messageId) {
        messageRepository.findById(messageId).ifPresentOrElse(
                message -> {
                    System.out.println("\n" + "📖".repeat(35));
                    System.out.println("📖 تفاصيل الرسالة");
                    System.out.println("📖".repeat(35));
                    System.out.println("🔖 الموضوع: " + message.getSubject());
                    System.out.println("👤 المرسل: " + message.getSenderId()
                            + " (" + message.getSenderType() + ")");
                    System.out.println("👥 المستلم: " + message.getReceiverId()
                            + " (" + message.getReceiverType() + ")");
                    System.out.println("📅 تاريخ الإرسال: " + message.getSentAt());
                    if (message.isRead()) {
                        System.out.println("📅 تاريخ القراءة: " + message.getReadAt());
                    }
                    System.out.println("📊 الحالة: " + message.getStatus());
                    System.out.println("\n📝 المحتوى:");
                    System.out.println("-".repeat(50));
                    System.out.println(message.getContent());
                    System.out.println("-".repeat(50));

                    // تعليم كمقروءة
                    messageRepository.markAsRead(messageId);
                },
                () -> System.out.println("❌ الرسالة غير موجودة")
        );
    }

    // محادثة بين مستخدمين
    public void showConversation(String user1Id, String user2Id) {
        List<Message> conversation = messageRepository.findConversation(user1Id, user2Id);

        System.out.println("\n" + "💬".repeat(35));
        System.out.println("💬 المحادثة بين " + user1Id + " و " + user2Id);
        System.out.println("💬".repeat(35));

        if (conversation.isEmpty()) {
            System.out.println("لا توجد محادثات سابقة");
            return;
        }

        for (Message msg : conversation) {
            String sender = msg.getSenderId().equals(user1Id) ? user1Id : user2Id;
            String alignment = msg.getSenderId().equals(user1Id) ? "→" : "←";
            String time = msg.getSentAt().toLocalTime().toString();

            System.out.printf("[%s] %s %s:\n", time, alignment, sender);
            System.out.println("   " + msg.getContent());
            System.out.println();
        }

        // تعليم جميع الرسائل كمقروءة
        conversation.forEach(msg -> {
            if (msg.getReceiverId().equals(user1Id) && !msg.isRead()) {
                messageRepository.markAsRead(msg.getId());
            }
        });
    }

    // الإحصائيات العامة
    public void showSystemStats() {
        Map<String, Integer> stats = messageRepository.getMessageStats();

        System.out.println("\n" + "📈".repeat(35));
        System.out.println("📈 إحصائيات نظام الرسائل");
        System.out.println("📈".repeat(35));

        System.out.println("📊 إحصائيات الرسائل:");
        System.out.println("   • إجمالي الرسائل: " + stats.get("total"));
        System.out.println("   • الرسائل المقروءة: " + stats.get("read"));
        System.out.println("   • الرسائل غير المقروءة: " + stats.get("unread"));
        System.out.println("   • الرسائل المسلمة: " + stats.get("delivered"));

        System.out.println("\n🔧 حالة النظام:");
        System.out.println("   • ActiveMQ: "
                + (messageManager.isInitialized() ? "✅ متصل" : "❌ غير متصل"));
        System.out.println("   • قاعدة البيانات: "
                + (stats.get("total") >= 0 ? "✅ نشطة" : "❌ غير نشطة"));
        System.out.println("📈".repeat(35));
    }

    // إرسال رسالة جماعية
    public void sendBulkMessage(String senderId, String senderType, String senderName,
            List<String> receiverIds, String subject, String content) {
        System.out.println("\n📤 جاري إرسال رسالة جماعية لـ " + receiverIds.size() + " مستلم...");

        int success = 0;
        int failed = 0;

        for (String receiverId : receiverIds) {
            try {
                sendDirectMessage(senderId, senderType, senderName,
                        receiverId, "STUDENT", "طالب", subject, content);
                success++;
                Thread.sleep(50); // تأخير لتجنب الحمل الزائد
            } catch (Exception e) {
                failed++;
                System.err.println("❌ فشل إرسال لـ " + receiverId + ": " + e.getMessage());
            }
        }

        System.out.println("\n✅ اكتمل الإرسال الجماعي:");
        System.out.println("   • ناجح: " + success);
        System.out.println("   • فاشل: " + failed);
        System.out.println("   • النسبة: "
                + (receiverIds.size() > 0 ? (success * 100 / receiverIds.size()) : 0) + "%");
    }

    public void shutdown() {
        messageManager.shutdown();
        System.out.println("🛑 تم إيقاف نظام الرسائل");
    }
}
