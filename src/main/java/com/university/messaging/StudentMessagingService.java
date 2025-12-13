package com.university.messaging;

import jakarta.jms.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class StudentMessagingService {
    private String studentId;
    private String studentName;
    private MessageManager messageManager;
    private List<MessageDTO> receivedMessages;
    private List<MessageConsumer> activeConsumers;
    
    public StudentMessagingService(String studentId, String studentName) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.messageManager = MessageManager.getInstance();
        this.receivedMessages = new ArrayList<>();
        this.activeConsumers = new ArrayList<>();
    }
    
    public void initialize() throws JMSException {
        try {
            messageManager.initialize();
            startListening();
        } catch (javax.jms.JMSException ex) {
            Logger.getLogger(StudentMessagingService.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void startListening() throws JMSException {
        // الاستماع للرسائل الشخصية
        MessageConsumer personalConsumer = messageManager.createPersonalConsumer(studentId);
        personalConsumer.setMessageListener(message -> handlePersonalMessage(message));
        activeConsumers.add(personalConsumer);
        
        System.out.println("🎧 الطالب " + studentName + " بدأ استقبال الرسائل");
    }
    
    public void subscribeToCourse(String courseId) throws JMSException {
        MessageConsumer courseConsumer = messageManager.subscribeToCourse(courseId);
        courseConsumer.setMessageListener(message -> handleCourseAnnouncement(message, courseId));
        activeConsumers.add(courseConsumer);
        
        System.out.println("📚 الطالب " + studentName + " اشترك في إعلانات المادة: " + courseId);
    }
    
    private void handlePersonalMessage(Message message) {
        try {
            if (message instanceof TextMessage) {
                TextMessage textMessage = (TextMessage) message;
                
                MessageDTO messageDTO = new MessageDTO();
                messageDTO.setId(message.getStringProperty("messageId"));
                messageDTO.setSenderId(message.getStringProperty("senderId"));
                messageDTO.setSenderName(message.getStringProperty("senderName"));
                messageDTO.setReceiverId(studentId);
                messageDTO.setReceiverName(studentName);
                messageDTO.setContent(textMessage.getText());
                messageDTO.setType(MessageType.valueOf(message.getStringProperty("type")));
                messageDTO.setTimestamp(new java.sql.Timestamp(message.getJMSTimestamp()).toLocalDateTime());
                
                receivedMessages.add(messageDTO);
                
                // عرض إشعار
                showNotification("رسالة جديدة من " + messageDTO.getSenderName(), messageDTO.getContent());
            }
        } catch (JMSException e) {
            System.err.println("❌ خطأ في معالجة الرسالة: " + e.getMessage());
        }
    }
    
    private void handleCourseAnnouncement(Message message, String courseId) {
        try {
            if (message instanceof TextMessage) {
                TextMessage textMessage = (TextMessage) message;
                
                String professorName = message.getStringProperty("professorName");
                String courseName = message.getStringProperty("courseName");
                
                MessageDTO announcement = new MessageDTO();
                announcement.setSenderId(message.getStringProperty("professorId"));
                announcement.setSenderName(professorName);
                announcement.setContent("[إعلان مادة " + courseName + "] " + textMessage.getText());
                announcement.setType(MessageType.COURSE_ANNOUNCEMENT);
                
                receivedMessages.add(announcement);
                
                showNotification("إعلان جديد للمادة: " + courseName, 
                               "من: " + professorName + "\n" + textMessage.getText());
            }
        } catch (JMSException e) {
            System.err.println("❌ خطأ في معالجة إعلان المادة: " + e.getMessage());
        }
    }
    
    public void sendMessageToProfessor(String professorId, String professorName, String messageContent) {
        try {
            MessageDTO messageDTO = new MessageDTO(
                studentId,
                studentName,
                professorId,
                professorName,
                messageContent,
                MessageType.DIRECT_MESSAGE
            );
            
            messageManager.sendDirectMessage(messageDTO);
            System.out.println("✅ تم إرسال الرسالة للأستاذ " + professorName);
            
        } catch (JMSException e) {
            System.err.println("❌ فشل إرسال الرسالة: " + e.getMessage());
        }
    }
    
    public void showMessages() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("📨 رسائل الطالب: " + studentName);
        System.out.println("=".repeat(60));
        
        if (receivedMessages.isEmpty()) {
            System.out.println("لا توجد رسائل");
            return;
        }
        
        int unreadCount = 0;
        for (int i = 0; i < receivedMessages.size(); i++) {
            MessageDTO msg = receivedMessages.get(i);
            String status = msg.isRead() ? "✅" : "🔴";
            
            System.out.printf("%d. %s %s\n", i + 1, status, msg);
            if (!msg.isRead()) {
                unreadCount++;
                msg.setRead(true);
            }
        }
        
        System.out.println("\n📊 الإحصائيات:");
        System.out.println("   • إجمالي الرسائل: " + receivedMessages.size());
        System.out.println("   • الرسائل غير المقروءة: " + unreadCount);
        System.out.println("=".repeat(60));
    }
    
    private void showNotification(String title, String content) {
        System.out.println("\n" + "🔔".repeat(20));
        System.out.println("🔔 " + title);
        System.out.println("🔔".repeat(20));
        System.out.println(content);
        System.out.println("🔔".repeat(20) + "\n");
    }
    
    public void shutdown() {
        try {
            for (MessageConsumer consumer : activeConsumers) {
                consumer.close();
            }
            System.out.println("⏹️ تم إيقاف خدمة الرسائل للطالب " + studentName);
        } catch (JMSException e) {
            System.err.println("❌ خطأ في إيقاف خدمة الرسائل: " + e.getMessage());
        }
    }
    
    // Getters
    public List<MessageDTO> getReceivedMessages() { return receivedMessages; }
    public String getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
}