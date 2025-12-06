package com.university.utils;

import javax.swing.*;

public class ErrorHandler {
    
    public static void handleNetworkError(Throwable throwable, Runnable retryAction) {
        Logger.error("خطأ في الشبكة", throwable);
        int choice = JOptionPane.showConfirmDialog(null,
            "فشل الاتصال بالخادم: " + throwable.getMessage() + "\n\nهل تريد المحاولة مرة أخرى؟",
            "خطأ في الاتصال",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.ERROR_MESSAGE);
            
        if (choice == JOptionPane.YES_OPTION && retryAction != null) {
            retryAction.run();
        }
    }
    
    public static void handleDatabaseError(Throwable throwable) {
        Logger.error("خطأ في قاعدة البيانات", throwable);
        showUserMessage("خطأ في النظام", 
            "حدث خطأ في النظام. يرجى:\n" +
            "• التحقق من اتصال قاعدة البيانات\n" +
            "• المحاولة لاحقاً\n" +
            "• الاتصال بالدعم الفني إذا استمر الخطأ");
    }
    
    public static void handleSecurityError(String operation) {
        Logger.warn("محاولة وصول غير مصرح: " + operation);
        showUserMessage("غير مصرح", 
            "ليس لديك الصلاحيات الكافية لهذه العملية: " + operation + "\n\n" +
            "يرجى التواصل مع المسؤول إذا كنت تعتقد أن هذا خطأ.");
    }
    
    public static void handleValidationError(String field, String message) {
        Logger.warn("خطأ في التحقق: " + field + " - " + message);
        showUserMessage("بيانات غير صالحة", 
            "يرجى تصحيح البيانات في: " + field + "\n\n" + message);
    }
    
    public static void handleUnexpectedError(Throwable throwable) {
        Logger.error("خطأ غير متوقع", throwable);
        showUserMessage("خطأ غير متوقع", 
            "حدث خطأ غير متوقع في النظام.\n\n" +
            "يرجى:\n" +
            "• إعادة تشغيل التطبيق\n" +
            "• حفظ عملك بشكل دوري\n" +
            "• الاتصال بالدعم الفني إذا تكرر الخطأ");
    }
    
    private static void showUserMessage(String title, String message) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(null, message, title, JOptionPane.ERROR_MESSAGE);
        });
    }
}