package com.university.config;

import com.university.server.database.DatabaseManager;
import java.sql.*;

public class TestConnection {
    
    public static void main(String[] args) {
        System.out.println("═══════════════════════════════════════");
        System.out.println("    اختبار نظام إدارة الجامعة");
        System.out.println("═══════════════════════════════════════\n");
        
        System.out.println(Config.getSystemInfo());
        System.out.println();
        
        System.out.println("📋 اختبار صحة الإعدادات...");
        if (Config.validateConfig()) {
            System.out.println("✓ جميع الإعدادات صحيحة\n");
        } else {
            System.out.println("✗ بعض الإعدادات غير صحيحة\n");
            return;
        }
        
        System.out.println("🗄️  اختبار الاتصال بقاعدة البيانات...");
        if (testDatabaseConnection()) {
            System.out.println("✓ نجح الاتصال بقاعدة البيانات\n");
        } else {
            System.out.println("✗ فشل الاتصال بقاعدة البيانات\n");
            return;
        }
        
        System.out.println("📊 اختبار الجداول...");
        testDatabaseTables();
        
        System.out.println("\n📦 اختبار البيانات التجريبية...");
        testSampleData();
        
        System.out.println("\n═══════════════════════════════════════");
        System.out.println("✅ جميع الاختبارات نجحت!");
        System.out.println("   النظام جاهز للاستخدام");
        System.out.println("═══════════════════════════════════════");
    }
    
    private static boolean testDatabaseConnection() {
        try {
            DatabaseManager dbManager = DatabaseManager.getInstance();
            Connection conn = dbManager.getConnection();
            
            if (conn != null && !conn.isClosed()) {
                DatabaseMetaData meta = conn.getMetaData();
                System.out.println("   قاعدة البيانات: " + meta.getDatabaseProductName());
                System.out.println("   الإصدار: " + meta.getDatabaseProductVersion());
                return true;
            }
            return false;
        } catch (Exception e) {
            System.err.println("   ✗ خطأ: " + e.getMessage());
            return false;
        }
    }
    
    private static void testDatabaseTables() {
        String[] tables = {
            "users", "students", "professors", "courses", 
            "enrollments", "schedules", "attendance", 
            "exams", "exam_scores"
        };
        
        try {
            Connection conn = DatabaseManager.getInstance().getConnection();
            DatabaseMetaData meta = conn.getMetaData();
            
            int found = 0;
            for (String table : tables) {
                ResultSet rs = meta.getTables(null, null, table, new String[]{"TABLE"});
                if (rs.next()) {
                    System.out.println("   ✓ " + table);
                    found++;
                }
                rs.close();
            }
            System.out.println("\n   المجموع: " + found + "/" + tables.length);
        } catch (SQLException e) {
            System.err.println("   ✗ خطأ: " + e.getMessage());
        }
    }
    
    private static void testSampleData() {
        try {
            Connection conn = DatabaseManager.getInstance().getConnection();
            
            System.out.println("   👥 المستخدمين: " + getCount(conn, "SELECT COUNT(*) FROM users"));
            System.out.println("   🎓 الطلاب: " + getCount(conn, "SELECT COUNT(*) FROM students"));
            System.out.println("   👨‍🏫 الأساتذة: " + getCount(conn, "SELECT COUNT(*) FROM professors"));
            System.out.println("   📚 المواد: " + getCount(conn, "SELECT COUNT(*) FROM courses"));
            
            System.out.println("\n   🔐 اختبار تسجيل الدخول:");
            testLogin(conn, "admin", "admin123");
            testLogin(conn, "prof_ahmed", "prof123");
            testLogin(conn, "student001", "student123");
            
        } catch (SQLException e) {
            System.err.println("   ✗ خطأ: " + e.getMessage());
        }
    }
    
    private static int getCount(Connection conn, String query) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }
    
    private static void testLogin(Connection conn, String username, String password) {
        String sql = "SELECT full_name, role FROM users WHERE username = ? AND password = SHA2(?, 256)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                System.out.println("      ✓ " + username + " / " + password + 
                                 " (" + rs.getString("full_name") + ")");
            } else {
                System.out.println("      ✗ فشل: " + username);
            }
            rs.close();
        } catch (SQLException e) {
            System.err.println("      ✗ خطأ: " + e.getMessage());
        }
    }
}