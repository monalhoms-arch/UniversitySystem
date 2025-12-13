package com.university.repository;

import com.university.models.Message;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class MessageRepository {
    private static MessageRepository instance;
    private Map<String, Message> messagesStorage;
    private Map<String, List<String>> userMessages; // userId -> list of messageIds
    
    private MessageRepository() {
        messagesStorage = new ConcurrentHashMap<>();
        userMessages = new ConcurrentHashMap<>();
    }
    
    public static synchronized MessageRepository getInstance() {
        if (instance == null) {
            instance = new MessageRepository();
        }
        return instance;
    }
    
    public void save(Message message) {
        messagesStorage.put(message.getId(), message);
        
        // إضافة للمرسل
        addMessageToUser(message.getSenderId(), message.getId());
        
        // إضافة للمستلم
        addMessageToUser(message.getReceiverId(), message.getId());
        
        System.out.println("💾 تم حفظ الرسالة: " + message.getId());
    }
    
    private void addMessageToUser(String userId, String messageId) {
        userMessages.computeIfAbsent(userId, k -> new ArrayList<>()).add(messageId);
    }
    
    public Optional<Message> findById(String id) {
        return Optional.ofNullable(messagesStorage.get(id));
    }
    
    public List<Message> findBySenderId(String senderId) {
        List<String> messageIds = userMessages.getOrDefault(senderId, new ArrayList<>());
        return messageIds.stream()
            .map(messagesStorage::get)
            .filter(msg -> msg != null && msg.getSenderId().equals(senderId))
            .sorted(Comparator.comparing(Message::getSentAt).reversed())
            .collect(Collectors.toList());
    }
    
    public List<Message> findByReceiverId(String receiverId) {
        List<String> messageIds = userMessages.getOrDefault(receiverId, new ArrayList<>());
        return messageIds.stream()
            .map(messagesStorage::get)
            .filter(msg -> msg != null && msg.getReceiverId().equals(receiverId))
            .sorted(Comparator.comparing(Message::getSentAt).reversed())
            .collect(Collectors.toList());
    }
    
    public List<Message> findUnreadByReceiverId(String receiverId) {
        return findByReceiverId(receiverId).stream()
            .filter(msg -> !msg.isRead())
            .collect(Collectors.toList());
    }
    
    public List<Message> findConversation(String user1Id, String user2Id) {
        List<Message> allMessages = new ArrayList<>();
        allMessages.addAll(findBySenderId(user1Id).stream()
            .filter(msg -> msg.getReceiverId().equals(user2Id))
            .collect(Collectors.toList()));
        allMessages.addAll(findBySenderId(user2Id).stream()
            .filter(msg -> msg.getReceiverId().equals(user1Id))
            .collect(Collectors.toList()));
        
        return allMessages.stream()
            .sorted(Comparator.comparing(Message::getSentAt))
            .collect(Collectors.toList());
    }
    
    public List<Message> findByType(String messageType) {
        return messagesStorage.values().stream()
            .filter(msg -> msg.getMessageType().equals(messageType))
            .sorted(Comparator.comparing(Message::getSentAt).reversed())
            .collect(Collectors.toList());
    }
    
    public long countUnreadMessages(String userId) {
        return findUnreadByReceiverId(userId).size();
    }
    
    public void markAsRead(String messageId) {
        findById(messageId).ifPresent(message -> {
            message.setRead(true);
            System.out.println("👁️ تم تعليم الرسالة كمقروءة: " + messageId);
        });
    }
    
    public void markAllAsRead(String userId) {
        findUnreadByReceiverId(userId).forEach(msg -> msg.setRead(true));
        System.out.println("✅ تم تعليم جميع رسائل المستخدم كمقروءة: " + userId);
    }
    
    public boolean delete(String messageId) {
        Message message = messagesStorage.remove(messageId);
        if (message != null) {
            // إزالة من قوائم المستخدمين
            removeMessageFromUser(message.getSenderId(), messageId);
            removeMessageFromUser(message.getReceiverId(), messageId);
            System.out.println("🗑️ تم حذف الرسالة: " + messageId);
            return true;
        }
        return false;
    }
    
    private void removeMessageFromUser(String userId, String messageId) {
        List<String> messages = userMessages.get(userId);
        if (messages != null) {
            messages.remove(messageId);
            if (messages.isEmpty()) {
                userMessages.remove(userId);
            }
        }
    }
    
    public void clearAll() {
        messagesStorage.clear();
        userMessages.clear();
        System.out.println("🧹 تم مسح جميع الرسائل");
    }
    
    public int getTotalMessages() {
        return messagesStorage.size();
    }
    
    public Map<String, Integer> getMessageStats() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("total", getTotalMessages());
        
        long unreadCount = messagesStorage.values().stream()
            .filter(msg -> !msg.isRead())
            .count();
        stats.put("unread", (int) unreadCount);
        
        long deliveredCount = messagesStorage.values().stream()
            .filter(msg -> msg.getStatus().equals("DELIVERED"))
            .count();
        stats.put("delivered", (int) deliveredCount);
        
        long readCount = messagesStorage.values().stream()
            .filter(msg -> msg.isRead())
            .count();
        stats.put("read", (int) readCount);
        
        return stats;
    }
}