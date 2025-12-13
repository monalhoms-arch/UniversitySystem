package com.university.models;


import java.time.LocalDateTime;

public class Message {
    private String id;
    private String senderId;
    private String senderType; // "STUDENT", "PROFESSOR", "ADMIN"
    private String receiverId;
    private String receiverType;
    private String subject;
    private String content;
    private LocalDateTime sentAt;
    private LocalDateTime readAt;
    private boolean isRead;
    private String messageType; // "DIRECT", "ANNOUNCEMENT", "SYSTEM"
    private String status; // "SENT", "DELIVERED", "READ"
    
    public Message() {
        this.id = java.util.UUID.randomUUID().toString();
        this.sentAt = LocalDateTime.now();
        this.status = "SENT";
        this.isRead = false;
    }
    
    public Message(String senderId, String senderType, String receiverId, 
                   String receiverType, String subject, String content, String messageType) {
        this();
        this.senderId = senderId;
        this.senderType = senderType;
        this.receiverId = receiverId;
        this.receiverType = receiverType;
        this.subject = subject;
        this.content = content;
        this.messageType = messageType;
    }
    
    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    
    public String getSenderType() { return senderType; }
    public void setSenderType(String senderType) { this.senderType = senderType; }
    
    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    
    public String getReceiverType() { return receiverType; }
    public void setReceiverType(String receiverType) { this.receiverType = receiverType; }
    
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
    
    public LocalDateTime getReadAt() { return readAt; }
    public void setReadAt(LocalDateTime readAt) { this.readAt = readAt; }
    
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { 
        this.isRead = read;
        if (read && this.readAt == null) {
            this.readAt = LocalDateTime.now();
            this.status = "READ";
        }
    }
    
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public void markAsDelivered() {
        this.status = "DELIVERED";
    }
    
    @Override
    public String toString() {
        return String.format("Message{id='%s', sender='%s', receiver='%s', subject='%s', sentAt=%s, status='%s'}",
            id, senderId, receiverId, subject, sentAt, status);
    }
}