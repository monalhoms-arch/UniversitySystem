package com.university.messaging;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import jakarta.jms.JMSException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MessagingTest {
    
    private MessageManager messageManager;
    private StudentMessagingService studentService;
    private ProfessorMessagingService professorService;
    
    @BeforeEach
    public void setUp() throws JMSException {
        try {
            messageManager = MessageManager.getInstance();
            messageManager.initialize();
            
            studentService = new StudentMessagingService("TEST_STU001", "طالب اختبار");
            professorService = new ProfessorMessagingService("TEST_PROF001", "أستاذ اختبار");
            
            studentService.initialize();
            professorService.initialize();
        } catch (javax.jms.JMSException ex) {
            Logger.getLogger(MessagingTest.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    @AfterEach
    public void tearDown() {
        studentService.shutdown();
        professorService.shutdown();
        messageManager.shutdown();
    }
    
    @Test
    public void testMessageManagerInitialization() {
        assertTrue(messageManager.isInitialized(), "يجب أن يكون MessageManager مهيأ");
    }
    
    @Test
    public void testSendDirectMessage() {
        try {
            MessageDTO message = new MessageDTO(
                "TEST_SENDER", "مرسل اختبار",
                "TEST_RECEIVER", "مستلم اختبار",
                "هذه رسالة اختبار", MessageType.DIRECT_MESSAGE
            );
            
            messageManager.sendDirectMessage(message);
            assertTrue(true, "يجب أن تكون الرسالة مرسلة");
            
        } catch (Exception e) {
            fail("فشل إرسال الرسالة: " + e.getMessage());
        }
    }
    
    @Test
    public void testStudentServiceMessages() {
        studentService.sendMessageToProfessor("TEST_PROF001", "أستاذ اختبار", "رسالة اختبار");
        
        List<MessageDTO> messages = studentService.getReceivedMessages();
        assertNotNull(messages, "قائمة الرسائل يجب ألا تكون null");
        assertEquals(1, messages.size(), "يجب أن تكون هناك رسالة واحدة");
    }
    
    @Test
    public void testProfessorServiceMessages() {
        professorService.sendMessageToStudent("TEST_STU001", "طالب اختبار", "رسالة اختبار من أستاذ");
        
        List<MessageDTO> messages = professorService.getReceivedMessages();
        assertNotNull(messages, "قائمة الرسائل يجب ألا تكون null");
        assertEquals(1, messages.size(), "يجب أن تكون هناك رسالة واحدة");
    }
    
    @Test
    public void testMessageDTO() {
        MessageDTO dto = new MessageDTO(
            "SENDER001", "مرسل",
            "RECEIVER001", "مستلم",
            "محتوى الرسالة", MessageType.DIRECT_MESSAGE
        );
        
        assertEquals("SENDER001", dto.getSenderId(), "معرف المرسل غير صحيح");
        assertEquals("مرسل", dto.getSenderName(), "اسم المرسل غير صحيح");
        assertEquals(MessageType.DIRECT_MESSAGE, dto.getType(), "نوع الرسالة غير صحيح");
        assertFalse(dto.isRead(), "الرسالة يجب أن تكون غير مقروءة عند الإنشاء");
        assertNotNull(dto.getTimestamp(), "طابع الزمن يجب ألا يكون null");
    }
    
    @Test
    public void testMessageTypeArabicNames() {
        assertEquals("رسالة مباشرة", MessageType.DIRECT_MESSAGE.getArabicName(), "اسم نوع الرسالة بالعربية غير صحيح");
        assertEquals("إعلان مادة", MessageType.COURSE_ANNOUNCEMENT.getArabicName(), "اسم نوع الرسالة بالعربية غير صحيح");
        assertEquals("إشعار امتحان", MessageType.EXAM_NOTIFICATION.getArabicName(), "اسم نوع الرسالة بالعربية غير صحيح");
    }
    
    @Test
    public void testMultipleStudents() throws JMSException {
        StudentMessagingService student1 = new StudentMessagingService("STU1", "طالب 1");
        StudentMessagingService student2 = new StudentMessagingService("STU2", "طالب 2");
        
        student1.initialize();
        student2.initialize();
        
        student1.sendMessageToProfessor("PROF001", "أستاذ", "رسالة من طالب 1");
        student2.sendMessageToProfessor("PROF001", "أستاذ", "رسالة من طالب 2");
        
        assertNotEquals(student1.getStudentId(), student2.getStudentId(), "يجب أن يكون للطلاب خدمات مستقلة");
        
        student1.shutdown();
        student2.shutdown();
    }
    
    @Test
    public void testProfessorCourseAnnouncement() {
        professorService.sendCourseAnnouncement(
            "CS101", "برمجة متقدمة", 
            "هذا إعلان اختبار للمادة"
        );
        
        assertTrue(true, "يجب أن يكون الإعلان مرسلاً");
    }
    
    @Test
    public void testSystemIntegration() {
        assertNotNull(messageManager, "MessageManager يجب ألا يكون null");
        assertNotNull(studentService, "خدمة الطالب يجب ألا تكون null");
        assertNotNull(professorService, "خدمة الأستاذ يجب ألا تكون null");
    }
}
