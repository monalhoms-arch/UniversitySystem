package com.university.messaging;

import jakarta.jms.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ProfessorMessagingService {
    private String professorId;
    private String professorName;
    private List<String> taughtCourses;
    private MessageManager messageManager;
    private List<MessageDTO> receivedMessages;
    private List<MessageConsumer> activeConsumers;
    
    public ProfessorMessagingService(String professorId, String professorName) {
        this.professorId = professorId;
        this.professorName = professorName;
        this.taughtCourses = new ArrayList<>();
        this.messageManager = MessageManager.getInstance();
        this.receivedMessages = new ArrayList<>();
        this.activeConsumers = new ArrayList<>();
    }
    
    public void initialize() throws JMSException {
        try {
            messageManager.initialize();
            startListening();
        } catch (javax.jms.JMSException ex) {
            Logger.getLogger(ProfessorMessagingService.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void startListening() throws JMSException {
        // الاستماع للرسائل الشخصية
        MessageConsumer personalConsumer = messageManager.createPersonalConsumer(professorId);
        personalConsumer.setMessageListener(message -> handlePersonalMessage(message));
        activeConsumers.add(personalConsumer);
        
        System.out.println("🎧 الأستاذ " + professorName + " بدأ استقبال الرسائل");
    }
    
    public void addTaughtCourse(String courseId) {
        taughtCourses.add(courseId);
    }
    
    private void handlePersonalMessage(Message message) {
        try {
            if (message instanceof TextMessage) {
                TextMessage textMessage = (TextMessage) message;
                
                MessageDTO messageDTO = new MessageDTO();
                messageDTO.setId(message.getStringProperty("messageId"));
                messageDTO.setSenderId(message.getStringProperty("senderId"));
                messageDTO.setSenderName(message.getStringProperty("senderName"));
                messageDTO.setReceiverId(professorId);
                messageDTO.setReceiverName(professorName);
                messageDTO.setContent(textMessage.getText());
                messageDTO.setType(MessageType.valueOf(message.getStringProperty("type")));
                messageDTO.setTimestamp(new java.sql.Timestamp(message.getJMSTimestamp()).toLocalDateTime());
                
                receivedMessages.add(messageDTO);
                
                showNotification("رسالة جديدة من " + messageDTO.getSenderName(), messageDTO.getContent());
            }
        } catch (JMSException e) {
            System.err.println("❌ خطأ في معالجة الرسالة: " + e.getMessage());
        }
    }
    
    public void sendMessageToStudent(String studentId, String studentName, String messageContent) {
        try {
            MessageDTO messageDTO = new MessageDTO(
                professorId,
                professorName,
                studentId,
                studentName,
                messageContent,
                MessageType.DIRECT_MESSAGE
            );
            
            messageManager.sendDirectMessage(messageDTO);
            System.out.println("✅ تم إرسال الرسالة للطالب " + studentName);
            
        } catch (JMSException e) {
            System.err.println("❌ فشل إرسال الرسالة: " + e.getMessage());
        }
    }
    
    public void sendMessageToStudents(List<StudentInfo> students, String messageContent) {
        int successCount = 0;
        int failCount = 0;
        
        System.out.println("\n📤 جاري إرسال الرسائل لـ " + students.size() + " طالب...");
        
        for (StudentInfo student : students) {
            try {
                sendMessageToStudent(student.getId(), student.getName(), messageContent);
                successCount++;
                Thread.sleep(100); // تأخير بسيط لتجنب الحمل الزائد
            } catch (Exception e) {
                failCount++;
                System.err.println("❌ فشل إرسال للطالب " + student.getName() + ": " + e.getMessage());
            }
        }
        
        System.out.println("\n📊 نتيجة الإرسال الجماعي:");
        System.out.println("   ✅ ناجح: " + successCount);
        System.out.println("   ❌ فاشل: " + failCount);
        System.out.println("   📈 نسبة النجاح: " + 
            (students.size() > 0 ? (successCount * 100 / students.size()) : 0) + "%");
    }
    
    public void sendCourseAnnouncement(String courseId, String courseName, String announcement) {
        try {
            messageManager.sendCourseAnnouncement(
                professorId,
                professorName,
                courseId,
                courseName,
                announcement
            );
            
            System.out.println("✅ تم نشر إعلان لمادة " + courseName);
            System.out.println("   📝 المحتوى: " + 
                (announcement.length() > 50 ? announcement.substring(0, 50) + "..." : announcement));
            
        } catch (JMSException e) {
            System.err.println("❌ فشل نشر الإعلان: " + e.getMessage());
        }
    }
    
    public void showMessages() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("📨 رسائل الأستاذ: " + professorName);
        System.out.println("=".repeat(60));
        
        if (receivedMessages.isEmpty()) {
            System.out.println("لا توجد رسائل");
            return;
        }
        
        // ترتيب الرسائل من الأحدث إلى الأقدم
        receivedMessages.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));
        
        int unreadCount = 0;
        System.out.println("📊 تصنيف الرسائل حسب النوع:");
        Map<MessageType, Integer> typeCount = new HashMap<>();
        
        for (int i = 0; i < receivedMessages.size(); i++) {
            MessageDTO msg = receivedMessages.get(i);
            String status = msg.isRead() ? "✅" : "🔴";
            
            // عد الرسائل حسب النوع
            typeCount.put(msg.getType(), typeCount.getOrDefault(msg.getType(), 0) + 1);
            
            System.out.printf("%d. %s [%s] من: %s\n", 
                i + 1, status, msg.getType().getArabicName(), msg.getSenderName());
            System.out.println("   📝 " + 
                (msg.getContent().length() > 60 ? 
                 msg.getContent().substring(0, 60) + "..." : msg.getContent()));
            System.out.println("   🕒 " + msg.getTimestamp());
            System.out.println();
            
            if (!msg.isRead()) {
                unreadCount++;
                msg.setRead(true);
            }
        }
        
        System.out.println("\n📊 الإحصائيات:");
        System.out.println("   • إجمالي الرسائل: " + receivedMessages.size());
        System.out.println("   • الرسائل غير المقروءة: " + unreadCount);
        System.out.println("\n📋 توزيع الرسائل:");
        for (Map.Entry<MessageType, Integer> entry : typeCount.entrySet()) {
            System.out.printf("   • %s: %d رسالة\n", 
                entry.getKey().getArabicName(), entry.getValue());
        }
        System.out.println("=".repeat(60));
    }
    
    private void showNotification(String title, String content) {
        System.out.println("\n" + "📬".repeat(20));
        System.out.println("📬 " + title);
        System.out.println("📬".repeat(20));
        System.out.println(content);
        System.out.println("📬".repeat(20) + "\n");
    }
    
    public void shutdown() {
        try {
            for (MessageConsumer consumer : activeConsumers) {
                consumer.close();
            }
            System.out.println("⏹️ تم إيقاف خدمة الرسائل للأستاذ " + professorName);
        } catch (JMSException e) {
            System.err.println("❌ خطأ في إيقاف خدمة الرسائل: " + e.getMessage());
        }
    }
    
    // فئة مساعدة لمعلومات الطالب
    public static class StudentInfo {
        private String id;
        private String name;
        
        public StudentInfo(String id, String name) {
            this.id = id;
            this.name = name;
        }
        
        public String getId() { return id; }
        public String getName() { return name; }
    }
    
    // Getters
    public List<MessageDTO> getReceivedMessages() { return receivedMessages; }
    public String getProfessorId() { return professorId; }
    public String getProfessorName() { return professorName; }
    public List<String> getTaughtCourses() { return taughtCourses; }
}