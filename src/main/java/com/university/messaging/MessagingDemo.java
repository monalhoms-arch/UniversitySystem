package com.university.messaging;

import com.university.controller.MessageController;
import jakarta.jms.JMSException;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MessagingDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("🚀 بدء تشغيل نظام الرسائل الجامعي");
        System.out.println("=".repeat(70));
        
        try {
            // 1. اختبار MessageManager
            testMessageManager();
            
            // 2. اختبار خدمات الطلاب
            testStudentServices();
            
            // 3. اختبار خدمات الأساتذة
            testProfessorServices();
            
            // 4. اختبار MessageController
            testMessageController();
            
            System.out.println("\n" + "✅".repeat(35));
            System.out.println("✅ جميع الاختبارات نجحت!");
            System.out.println("✅".repeat(35));
            
        } catch (Exception e) {
            System.err.println("\n❌ فشل الاختبار: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // تنظيف
            MessageManager.getInstance().shutdown();
        }
    }
    
    private static void testMessageManager() throws JMSException {
        try {
            System.out.println("\n🔧 1. اختبار MessageManager:");
            
            MessageManager manager = MessageManager.getInstance();
            
            // التهيئة
            manager.initialize();
            System.out.println("   ✓ تم تهيئة MessageManager");
            
            // اختبار الجلسة
            if (manager.getSession() != null) {
                System.out.println("   ✓ جلسة JMS نشطة");
            }
            
            System.out.println("   ✅ اختبار MessageManager اكتمل");
        } catch (javax.jms.JMSException ex) {
            Logger.getLogger(MessagingDemo.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private static void testStudentServices() throws JMSException {
        System.out.println("\n👨‍🎓 2. اختبار خدمات الطلاب:");
        
        // إنشاء خدمة طالب
        StudentMessagingService studentService = new StudentMessagingService("STU001", "أحمد محمد");
        studentService.initialize();
        System.out.println("   ✓ تم تهيئة خدمة الطالب");
        
        // الاشتراك في مادة
        studentService.subscribeToCourse("CS101");
        System.out.println("   ✓ تم الاشتراك في إعلانات المادة CS101");
        
        // إرسال رسالة لأستاذ
        studentService.sendMessageToProfessor("PROF001", "د. محمد أحمد", 
            "مرحباً أستاذ، عندي استفسار حول الواجب الثاني");
        System.out.println("   ✓ تم إرسال رسالة للأستاذ");
        
        // عرض الرسائل
        studentService.showMessages();
        
        System.out.println("   ✅ اختبار خدمات الطلاب اكتمل");
    }
    
    private static void testProfessorServices() throws JMSException {
        System.out.println("\n👨‍🏫 3. اختبار خدمات الأساتذة:");
        
        // إنشاء خدمة أستاذ
        ProfessorMessagingService professorService = new ProfessorMessagingService("PROF001", "د. محمد أحمد");
        professorService.initialize();
        System.out.println("   ✓ تم تهيئة خدمة الأستاذ");
        
        // إرسال رسالة لطالب
        professorService.sendMessageToStudent("STU001", "أحمد محمد", 
            "الواجب الثاني ممتاز، حصلت على 18/20");
        System.out.println("   ✓ تم إرسال رسالة للطالب");
        
        // إرسال إعلان مادة
        professorService.sendCourseAnnouncement("CS101", "برمجة متقدمة", 
            "تم تأجيل المحاضرة القادمة إلى يوم الخميس الساعة 10 صباحاً");
        System.out.println("   ✓ تم نشر إعلان للمادة");
        
        // إرسال جماعي
        List<ProfessorMessagingService.StudentInfo> students = Arrays.asList(
            new ProfessorMessagingService.StudentInfo("STU001", "أحمد محمد"),
            new ProfessorMessagingService.StudentInfo("STU002", "فاطمة علي"),
            new ProfessorMessagingService.StudentInfo("STU003", "خالد سالم")
        );
        
        professorService.sendMessageToStudents(students, 
            "تذكير: موعد الامتحان النهائي يوم الأحد القادم");
        System.out.println("   ✓ تم إرسال رسالة جماعية لـ 3 طلاب");
        
        // عرض الرسائل
        professorService.showMessages();
        
        System.out.println("   ✅ اختبار خدمات الأساتذة اكتمل");
    }
    
    private static void testMessageController() {
        System.out.println("\n🎮 4. اختبار MessageController:");
        
        MessageController controller = new MessageController();
        controller.initializeSystem();
        System.out.println("   ✓ تم تهيئة MessageController");
        
        // إرسال رسالة مباشرة
        controller.sendDirectMessage(
            "PROF001", "PROFESSOR", "د. محمد أحمد",
            "STU001", "STUDENT", "أحمد محمد",
            "نتيجة الامتحان", "مبروك، لقد نجحت في المادة بعلامة 85/100"
        );
        System.out.println("   ✓ تم إرسال رسالة مباشرة عبر Controller");
        
        // إرسال إعلان مادة
        controller.sendCourseAnnouncement(
            "PROF001", "د. محمد أحمد",
            "CS101", "برمجة متقدمة",
            "سيتم نشر نموذج الإجابة على النظام غداً"
        );
        System.out.println("   ✓ تم نشر إعلان مادة عبر Controller");
        
        // عرض رسائل الطالب
        controller.showUserMessages("STU001", "STUDENT", "أحمد محمد");
        System.out.println("   ✓ تم عرض رسائل الطالب");
        
        // عرض إحصائيات النظام
        controller.showSystemStats();
        System.out.println("   ✓ تم عرض إحصائيات النظام");
        
        // محادثة
        controller.showConversation("PROF001", "STU001");
        System.out.println("   ✓ تم عرض المحادثة");
        
        System.out.println("   ✅ اختبار MessageController اكتمل");
    }
}