package com.university.messaging;

import jakarta.jms.*;
import org.apache.activemq.ActiveMQConnectionFactory;
import java.util.Properties;
import java.io.InputStream;
import java.io.IOException;
import java.lang.IllegalStateException;

public class MessageManager {
    private static MessageManager instance;
    private Connection connection;
    private Session session;
    private String brokerUrl;
    private boolean initialized = false;
    
    private MessageManager() {
        // Private constructor for singleton
    }
    
    public static synchronized MessageManager getInstance() {
        if (instance == null) {
            instance = new MessageManager();
        }
        return instance;
    }
    
    public void initialize() throws JMSException, javax.jms.JMSException {
        if (initialized) {
            return;
        }
        
        loadConfig();
        System.out.println("🚀 بدء تهيئة نظام الرسائل...");
        System.out.println("📡 الاتصال بـ ActiveMQ على: " + brokerUrl);
        
        try {
            ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory(brokerUrl);
            factory.setTrustAllPackages(true);
            
            this.connection = (Connection) factory.createConnection();
            this.connection.start();
            this.session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
            
            initialized = true;
            System.out.println("✅ تم الاتصال بنجاح بـ ActiveMQ");
            
        } catch (JMSException e) {
            System.err.println("❌ فشل الاتصال بـ ActiveMQ: " + e.getMessage());
            throw e;
        }
    }
    
    private void loadConfig() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            Properties prop = new Properties();
            
            if (input != null) {
                prop.load(input);
                brokerUrl = prop.getProperty("activemq.broker.url", "tcp://localhost:61616");
            } else {
                brokerUrl = "tcp://localhost:61616";
                System.out.println("⚠️ ملف application.properties غير موجود، استخدام الإعدادات الافتراضية");
            }
        } catch (IOException e) {
            brokerUrl = "tcp://localhost:61616";
            System.out.println("⚠️ استخدام الإعدادات الافتراضية: " + brokerUrl);
        }
    }
    
    public void sendDirectMessage(MessageDTO messageDTO) throws JMSException {
        checkInitialization();
        
        String queueName = "UNIV.DIRECT." + messageDTO.getReceiverId();
        Queue queue = session.createQueue(queueName);
        MessageProducer producer = session.createProducer(queue);
        producer.setDeliveryMode(DeliveryMode.PERSISTENT);
        
        TextMessage message = session.createTextMessage(messageDTO.getContent());
        
        // خصائص الرسالة
        message.setStringProperty("messageId", java.util.UUID.randomUUID().toString());
        message.setStringProperty("senderId", messageDTO.getSenderId());
        message.setStringProperty("senderName", messageDTO.getSenderName());
        message.setStringProperty("receiverId", messageDTO.getReceiverId());
        message.setStringProperty("receiverName", messageDTO.getReceiverName());
        message.setStringProperty("type", messageDTO.getType().name());
        message.setJMSTimestamp(System.currentTimeMillis());
        
        producer.send(message);
        producer.close();
        
        System.out.println("📩 تم إرسال رسالة من " + messageDTO.getSenderName() + 
                          " إلى " + messageDTO.getReceiverName());
    }
    
    public void sendCourseAnnouncement(String professorId, String professorName, 
                                      String courseId, String courseName, String announcement) throws JMSException {
        checkInitialization();
        
        Topic topic = session.createTopic("UNIV.COURSE." + courseId + ".ANNOUNCEMENTS");
        MessageProducer producer = session.createProducer(topic);
        producer.setDeliveryMode(DeliveryMode.PERSISTENT);
        
        TextMessage message = session.createTextMessage(announcement);
        message.setStringProperty("professorId", professorId);
        message.setStringProperty("professorName", professorName);
        message.setStringProperty("courseId", courseId);
        message.setStringProperty("courseName", courseName);
        message.setStringProperty("type", MessageType.COURSE_ANNOUNCEMENT.name());
        
        producer.send(message);
        producer.close();
        
        System.out.println("📢 إعلان مادة " + courseName + " من الأستاذ " + professorName);
    }
    
    public MessageConsumer createPersonalConsumer(String userId) throws JMSException {
        checkInitialization();
        String queueName = "UNIV.DIRECT." + userId;
        Queue queue = session.createQueue(queueName);
        return session.createConsumer(queue);
    }
    
    public MessageConsumer subscribeToCourse(String courseId) throws JMSException {
        checkInitialization();
        Topic topic = session.createTopic("UNIV.COURSE." + courseId + ".ANNOUNCEMENTS");
        return session.createConsumer(topic);
    }
    
    public MessageConsumer createDurableSubscriber(String clientId, String subscriptionName, String topicName) throws JMSException {
        checkInitialization();
        connection.setClientID(clientId);
        Topic topic = session.createTopic(topicName);
        return session.createDurableConsumer(topic, subscriptionName);
    }
    
    private void checkInitialization() {
        if (!initialized) {
            throw new IllegalStateException("MessageManager غير مهيئ. قم باستدعاء initialize() أولاً.");
        }
    }
    
    public void shutdown() {
        try {
            if (session != null) session.close();
            if (connection != null) connection.close();
            initialized = false;
            System.out.println("👋 تم إغلاق اتصال ActiveMQ");
        } catch (JMSException e) {
            System.err.println("❌ خطأ أثناء إغلاق الاتصال: " + e.getMessage());
        }
    }
    
    public Session getSession() {
        return session;
    }
    
    public boolean isInitialized() {
        return initialized;
    }
}