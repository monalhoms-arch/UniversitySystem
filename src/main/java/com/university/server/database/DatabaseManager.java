package com.university.server.database;

import com.university.config.Config;
import java.sql.*;
import java.util.*;

/**
 * مدير قاعدة البيانات المحسن
 */
public class DatabaseManager implements AutoCloseable {

    private static DatabaseManager instance;
    private Connection connection;
    private volatile boolean initialized = false;
    private final Object connectionLock = new Object();

    // إعدادات إعادة المحاولة
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 2000;

    private DatabaseManager() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                closeConnection();
            } catch (Exception e) {
                System.err.println("خطأ أثناء shutdown hook: " + e.getMessage());
            }
        }));

        initializeDatabaseConnection();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    /**
     * تهيئة اتصال قاعدة البيانات مع إعادة المحاولة
     */
    private void initializeDatabaseConnection() {
        int attempts = 0;
        while (attempts < MAX_RETRY_ATTEMPTS) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                Properties props = new Properties();
                props.setProperty("user", Config.getDBUser());
                props.setProperty("password", Config.getDBPassword());
                props.setProperty("useSSL", "false");
                props.setProperty("serverTimezone", "UTC");
                props.setProperty("characterEncoding", "UTF-8");
                props.setProperty("useUnicode", "true");
                props.setProperty("autoReconnect", "true");
                props.setProperty("maxReconnects", "3");

                connection = DriverManager.getConnection(Config.getDBUrl(), props);

                // اختبار الاتصال
                testConnection();

                // تهيئة الجداول
                initializeDatabase();

                initialized = true;
                System.out.println("✓ تم الاتصال بقاعدة البيانات بنجاح: " + Config.getDBUrl());
                return;

            } catch (ClassNotFoundException e) {
                System.err.println("❌ مشغل قاعدة البيانات غير موجود: " + e.getMessage());
                break;
            } catch (SQLException e) {
                attempts++;
                System.err.println("⚠ فشل محاولة الاتصال بقاعدة البيانات (" + attempts + "/" + MAX_RETRY_ATTEMPTS + "): " + e.getMessage());

                if (attempts < MAX_RETRY_ATTEMPTS) {
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                } else {
                    System.err.println("❌ فشل جميع محاولات الاتصال بقاعدة البيانات");
                }
            } catch (Exception e) {
                System.err.println("❌ خطأ غير متوقع في تهيئة قاعدة البيانات: " + e.getMessage());
                break;
            }
        }

        initialized = false;
    }

    /**
     * اختبار اتصال قاعدة البيانات
     */
    private void testConnection() throws SQLException {
        try (Statement stmt = connection.createStatement(); 
             ResultSet rs = stmt.executeQuery("SELECT 1")) {
            // الاختبار ناجح إذا لم تكن هناك استثناءات
        }
    }

    public Connection getConnection() throws SQLException {
        synchronized (connectionLock) {
            if (connection == null || connection.isClosed() || !isConnectionValid()) {
                reconnect();
            }
            return connection;
        }
    }

    /**
     * التحقق من صحة الاتصال
     */
    private boolean isConnectionValid() {
        try {
            return connection != null
                    && !connection.isClosed()
                    && connection.isValid(5);
        } catch (SQLException e) {
            System.err.println("⚠ الاتصال بقاعدة البيانات غير صالح: " + e.getMessage());
            return false;
        }
    }

    /**
     * إعادة الاتصال بقاعدة البيانات
     */
    private void reconnect() throws SQLException {
        closeConnection();

        int attempts = 0;
        while (attempts < MAX_RETRY_ATTEMPTS) {
            try {
                Properties props = new Properties();
                props.setProperty("user", Config.getDBUser());
                props.setProperty("password", Config.getDBPassword());
                props.setProperty("useSSL", "false");
                props.setProperty("serverTimezone", "UTC");

                connection = DriverManager.getConnection(Config.getDBUrl(), props);

                if (isConnectionValid()) {
                    System.out.println("✓ تم إعادة الاتصال بقاعدة البيانات بنجاح");
                    return;
                }

            } catch (SQLException e) {
                attempts++;
                System.err.println("⚠ فشل إعادة الاتصال (" + attempts + "/" + MAX_RETRY_ATTEMPTS + "): " + e.getMessage());

                if (attempts >= MAX_RETRY_ATTEMPTS) {
                    throw new SQLException("❌ فشل جميع محاولات إعادة الاتصال بقاعدة البيانات", e);
                }

                try {
                    Thread.sleep(RETRY_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new SQLException("تم مقاطعة إعادة الاتصال", ie);
                }
            }
        }
    }

    /**
     * إنشاء جداول قاعدة البيانات
     */
    private void initializeDatabase() {
        if (initialized) {
            return;
        }

        try (Statement stmt = connection.createStatement()) {

            // جدول المستخدمين
            String usersTable = "CREATE TABLE IF NOT EXISTS users ("
                    + "user_id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "username VARCHAR(50) UNIQUE NOT NULL,"
                    + "password VARCHAR(255) NOT NULL,"
                    + "email VARCHAR(100) UNIQUE,"
                    + "full_name VARCHAR(100) NOT NULL,"
                    + "role ENUM('ADMIN', 'PROFESSOR', 'STUDENT') NOT NULL,"
                    + "phone VARCHAR(20),"
                    + "address TEXT,"
                    + "is_active BOOLEAN DEFAULT TRUE,"
                    + "last_login TIMESTAMP NULL,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

            // جدول الطلاب
            String studentsTable = "CREATE TABLE IF NOT EXISTS students ("
                    + "student_id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "user_id INT UNIQUE NOT NULL,"
                    + "registration_number VARCHAR(20) UNIQUE NOT NULL,"
                    + "department VARCHAR(100) NOT NULL,"
                    + "level INT NOT NULL,"
                    + "status ENUM('ACTIVE', 'GRADUATED', 'SUSPENDED') DEFAULT 'ACTIVE',"
                    + "admission_date DATE,"
                    + "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

            // جدول الأساتذة
            String professorsTable = "CREATE TABLE IF NOT EXISTS professors ("
                    + "professor_id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "user_id INT UNIQUE NOT NULL,"
                    + "employee_number VARCHAR(20) UNIQUE NOT NULL,"
                    + "department VARCHAR(100) NOT NULL,"
                    + "specialization VARCHAR(100),"
                    + "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

            // جدول المواد
            String coursesTable = "CREATE TABLE IF NOT EXISTS courses ("
                    + "course_id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "course_code VARCHAR(20) UNIQUE NOT NULL,"
                    + "course_name_ar VARCHAR(100) NOT NULL,"
                    + "course_name_en VARCHAR(100),"
                    + "credits INT NOT NULL DEFAULT 6,"
                    + "department VARCHAR(100) NOT NULL,"
                    + "semester INT NOT NULL,"
                    + "professor_id INT,"
                    + "FOREIGN KEY (professor_id) REFERENCES professors(professor_id) ON DELETE SET NULL"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

            // جدول التسجيلات
            String enrollmentsTable = "CREATE TABLE IF NOT EXISTS enrollments ("
                    + "enrollment_id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "student_id INT NOT NULL,"
                    + "course_id INT NOT NULL,"
                    + "semester VARCHAR(20) NOT NULL,"
                    + "academic_year VARCHAR(20) NOT NULL,"
                    + "midterm_score DECIMAL(5,2) DEFAULT 0,"
                    + "final_score DECIMAL(5,2) DEFAULT 0,"
                    + "grade DECIMAL(5,2) DEFAULT 0,"
                    + "status ENUM('ENROLLED', 'COMPLETED', 'FAILED') DEFAULT 'ENROLLED',"
                    + "FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE,"
                    + "FOREIGN KEY (course_id) REFERENCES courses(course_id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

            // جدول الجدول الدراسي
            String schedulesTable = "CREATE TABLE IF NOT EXISTS schedules ("
                    + "schedule_id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "course_id INT NOT NULL,"
                    + "day VARCHAR(20) NOT NULL,"
                    + "start_time TIME NOT NULL,"
                    + "end_time TIME NOT NULL,"
                    + "room VARCHAR(20) NOT NULL,"
                    + "semester VARCHAR(20) NOT NULL,"
                    + "FOREIGN KEY (course_id) REFERENCES courses(course_id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

            // جدول الحضور
            String attendanceTable = "CREATE TABLE IF NOT EXISTS attendance ("
                    + "attendance_id INT PRIMARY KEY AUTO_INCREMENT,"
                    + "student_id INT NOT NULL,"
                    + "course_id INT NOT NULL,"
                    + "attendance_date DATE NOT NULL,"
                    + "status ENUM('PRESENT', 'ABSENT', 'LATE') NOT NULL,"
                    + "notes TEXT,"
                    + "FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE,"
                    + "FOREIGN KEY (course_id) REFERENCES courses(course_id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

            // تنفيذ إنشاء الجداول
            stmt.execute(usersTable);
            stmt.execute(studentsTable);
            stmt.execute(professorsTable);
            stmt.execute(coursesTable);
            stmt.execute(enrollmentsTable);
            stmt.execute(schedulesTable);
            stmt.execute(attendanceTable);

            // إدراج البيانات الأولية
            insertInitialData();

            initialized = true;
            System.out.println("✓ تم إنشاء وتهيئة جداول قاعدة البيانات بنجاح");

        } catch (SQLException e) {
            System.err.println("❌ خطأ في إنشاء جداول قاعدة البيانات: " + e.getMessage());
            throw new RuntimeException("فشل في تهيئة قاعدة البيانات", e);
        }
    }

    /**
     * إدراج البيانات الأولية
     */
    private void insertInitialData() {
        try (Statement stmt = connection.createStatement(); 
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {

            int userCount = 0;
            if (rs.next()) {
                userCount = rs.getInt(1);
            }

            if (userCount == 0) {
                // إدراج مستخدمين افتراضيين
                String[] initialData = {
                    "INSERT INTO users (username, password, email, full_name, role, phone) VALUES ('admin', SHA2('admin123', 256), 'admin@university.dz', 'مدير النظام', 'ADMIN', '0550000001')",
                    "INSERT INTO users (username, password, email, full_name, role, phone) VALUES ('professor', SHA2('prof123', 256), 'professor@university.dz', 'أستاذ المادة', 'PROFESSOR', '0550000002')",
                    "INSERT INTO users (username, password, email, full_name, role, phone) VALUES ('student', SHA2('student123', 256), 'student@university.dz', 'طالب النظام', 'STUDENT', '0550000003')",
                    
                    "INSERT INTO professors (user_id, employee_number, department, specialization) VALUES (2, 'PROF001', 'علوم الحاسوب', 'هندسة البرمجيات')",
                    
                    "INSERT INTO students (user_id, registration_number, department, level, admission_date) VALUES (3, '2024-CS-001', 'علوم الحاسوب', 3, '2022-09-01')",
                    
                    "INSERT INTO courses (course_code, course_name_ar, course_name_en, credits, department, semester, professor_id) VALUES ('CS301', 'هندسة البرمجيات', 'Software Engineering', 6, 'علوم الحاسوب', 1, 1)",
                    "INSERT INTO courses (course_code, course_name_ar, course_name_en, credits, department, semester, professor_id) VALUES ('CS302', 'قواعد البيانات المتقدمة', 'Advanced Databases', 6, 'علوم الحاسوب', 1, 1)",
                    "INSERT INTO courses (course_code, course_name_ar, course_name_en, credits, department, semester, professor_id) VALUES ('CS303', 'الذكاء الاصطناعي', 'Artificial Intelligence', 5, 'علوم الحاسوب', 1, 1)",
                    
                    "INSERT INTO enrollments (student_id, course_id, semester, academic_year, midterm_score, final_score, grade, status) VALUES (1, 1, 'الفصل الأول', '2024-2025', 15.5, 16.0, 15.75, 'COMPLETED')",
                    "INSERT INTO enrollments (student_id, course_id, semester, academic_year, midterm_score, final_score, grade, status) VALUES (1, 2, 'الفصل الأول', '2024-2025', 14.0, 15.5, 14.75, 'COMPLETED')",
                    "INSERT INTO enrollments (student_id, course_id, semester, academic_year, status) VALUES (1, 3, 'الفصل الأول', '2024-2025', 'ENROLLED')",
                    
                    "INSERT INTO schedules (course_id, day, start_time, end_time, room, semester) VALUES (1, 'SUNDAY', '08:00:00', '10:00:00', 'A101', 'الفصل الأول')",
                    "INSERT INTO schedules (course_id, day, start_time, end_time, room, semester) VALUES (2, 'SUNDAY', '10:30:00', '12:30:00', 'B202', 'الفصل الأول')",
                    "INSERT INTO schedules (course_id, day, start_time, end_time, room, semester) VALUES (3, 'MONDAY', '13:00:00', '15:00:00', 'C303', 'الفصل الأول')",
                    
                    "INSERT INTO attendance (student_id, course_id, attendance_date, status) VALUES (1, 1, '2024-10-20', 'PRESENT')",
                    "INSERT INTO attendance (student_id, course_id, attendance_date, status) VALUES (1, 1, '2024-10-22', 'PRESENT')",
                    "INSERT INTO attendance (student_id, course_id, attendance_date, status) VALUES (1, 1, '2024-10-24', 'LATE')",
                    "INSERT INTO attendance (student_id, course_id, attendance_date, status) VALUES (1, 2, '2024-10-20', 'PRESENT')"
                };

                for (String sql : initialData) {
                    stmt.executeUpdate(sql);
                }

                System.out.println("✓ تم إدراج البيانات الأولية بنجاح");
            }

        } catch (SQLException e) {
            System.err.println("⚠ فشل في إدراج البيانات الأولية: " + e.getMessage());
        }
    }

    /**
     * مصادقة المستخدم
     */
    public Map<String, Object> authenticateUser(String username, String password) {
        Map<String, Object> user = new HashMap<>();
        String sql = "SELECT u.user_id, u.username, u.full_name, u.role, u.email, " +
                     "s.student_id, p.professor_id " +
                     "FROM users u " +
                     "LEFT JOIN students s ON u.user_id = s.user_id " +
                     "LEFT JOIN professors p ON u.user_id = p.user_id " +
                     "WHERE u.username = ? AND u.password = SHA2(?, 256) AND u.is_active = TRUE";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                user.put("userId", rs.getInt("user_id"));
                user.put("username", rs.getString("username"));
                user.put("fullName", rs.getString("full_name"));
                user.put("role", rs.getString("role"));
                user.put("email", rs.getString("email"));
                
                // إضافة معرف إضافي بناءً على الدور
                if ("STUDENT".equals(rs.getString("role")) && rs.getInt("student_id") > 0) {
                    user.put("studentId", rs.getInt("student_id"));
                } else if ("PROFESSOR".equals(rs.getString("role")) && rs.getInt("professor_id") > 0) {
                    user.put("professorId", rs.getInt("professor_id"));
                }
                
                // تحديث وقت آخر تسجيل دخول
                updateLastLogin(rs.getInt("user_id"));
                
                return user;
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في مصادقة المستخدم: " + e.getMessage());
        }

        return null;
    }

    /**
     * تحديث وقت آخر تسجيل دخول
     */
    private void updateLastLogin(int userId) {
        String sql = "UPDATE users SET last_login = CURRENT_TIMESTAMP WHERE user_id = ?";
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("⚠ خطأ في تحديث وقت التسجيل: " + e.getMessage());
        }
    }

    /**
     * الحصول على معلومات الطالب
     */
    public Map<String, Object> getStudentInfo(int userId) {
        Map<String, Object> studentInfo = new HashMap<>();
        String sql = "SELECT s.registration_number, s.department, s.level, " +
                     "s.status, s.admission_date, u.full_name, u.email, u.phone, u.address " +
                     "FROM students s " +
                     "JOIN users u ON s.user_id = u.user_id " +
                     "WHERE s.user_id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                studentInfo.put("name", rs.getString("full_name"));
                studentInfo.put("registrationNumber", rs.getString("registration_number"));
                studentInfo.put("department", rs.getString("department"));
                studentInfo.put("level", rs.getInt("level"));
                studentInfo.put("email", rs.getString("email"));
                studentInfo.put("phone", rs.getString("phone"));
                studentInfo.put("address", rs.getString("address"));
                studentInfo.put("status", rs.getString("status"));
                studentInfo.put("admissionDate", rs.getString("admission_date"));
                
                // حساب المعدل التراكمي
                Double gpa = calculateGPA(userId);
                studentInfo.put("gpa", gpa != null ? String.format("%.2f", gpa) : "0.00");
                
                // حساب الساعات المعتمدة
                int totalCredits = calculateTotalCredits(userId);
                studentInfo.put("totalCredits", totalCredits);
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في جلب معلومات الطالب: " + e.getMessage());
        }

        return studentInfo;
    }

    /**
     * حساب المعدل التراكمي للطالب
     */
    private Double calculateGPA(int userId) {
        String sql = "SELECT AVG(e.grade) as gpa " +
                     "FROM enrollments e " +
                     "JOIN students s ON e.student_id = s.student_id " +
                     "WHERE s.user_id = ? AND e.status = 'COMPLETED' AND e.grade > 0";
        
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getDouble("gpa");
            }
        } catch (SQLException e) {
            System.err.println("⚠ خطأ في حساب المعدل: " + e.getMessage());
        }
        
        return null;
    }

    /**
     * حساب الساعات المعتمدة
     */
    private int calculateTotalCredits(int userId) {
        String sql = "SELECT SUM(c.credits) as total_credits " +
                     "FROM enrollments e " +
                     "JOIN students s ON e.student_id = s.student_id " +
                     "JOIN courses c ON e.course_id = c.course_id " +
                     "WHERE s.user_id = ? AND e.status = 'COMPLETED'";
        
        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("total_credits");
            }
        } catch (SQLException e) {
            System.err.println("⚠ خطأ في حساب الساعات المعتمدة: " + e.getMessage());
        }
        
        return 0;
    }

    /**
     * الحصول على مواد الطالب
     */
    public List<Map<String, Object>> getStudentCourses(int userId) {
        List<Map<String, Object>> courses = new ArrayList<>();
        String sql = "SELECT c.course_code, c.course_name_ar, c.course_name_en, " +
                     "c.credits, u.full_name as professor, e.status, e.grade " +
                     "FROM enrollments e " +
                     "JOIN students s ON e.student_id = s.student_id " +
                     "JOIN courses c ON e.course_id = c.course_id " +
                     "LEFT JOIN professors p ON c.professor_id = p.professor_id " +
                     "LEFT JOIN users u ON p.user_id = u.user_id " +
                     "WHERE s.user_id = ? AND e.semester = 'الفصل الأول' AND e.academic_year = '2024-2025'";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> course = new HashMap<>();
                course.put("code", rs.getString("course_code"));
                course.put("name", rs.getString("course_name_ar"));
                course.put("credits", rs.getInt("credits"));
                course.put("professor", rs.getString("professor"));
                course.put("status", rs.getString("status"));
                course.put("grade", rs.getDouble("grade"));
                courses.add(course);
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في جلب مواد الطالب: " + e.getMessage());
        }

        return courses;
    }

    /**
     * الحصول على درجات الطالب
     */
    public List<Map<String, Object>> getStudentGrades(int userId) {
        List<Map<String, Object>> grades = new ArrayList<>();
        String sql = "SELECT c.course_name_ar as course, e.midterm_score, e.final_score, e.grade, e.status " +
                     "FROM enrollments e " +
                     "JOIN students s ON e.student_id = s.student_id " +
                     "JOIN courses c ON e.course_id = c.course_id " +
                     "WHERE s.user_id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> grade = new HashMap<>();
                grade.put("course", rs.getString("course"));
                grade.put("midterm", rs.getDouble("midterm_score"));
                grade.put("final", rs.getDouble("final_score"));
                grade.put("total", rs.getDouble("grade"));
                grade.put("status", rs.getString("status"));
                grades.add(grade);
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في جلب درجات الطالب: " + e.getMessage());
        }

        return grades;
    }

    /**
     * الحصول على الجدول الدراسي للطالب
     */
    public List<Map<String, Object>> getStudentSchedule(int userId) {
        List<Map<String, Object>> schedule = new ArrayList<>();
        String sql = "SELECT sc.day, sc.start_time, sc.end_time, c.course_name_ar as course, " +
                     "sc.room, u.full_name as professor " +
                     "FROM schedules sc " +
                     "JOIN courses c ON sc.course_id = c.course_id " +
                     "JOIN enrollments e ON c.course_id = e.course_id " +
                     "JOIN students s ON e.student_id = s.student_id " +
                     "LEFT JOIN professors p ON c.professor_id = p.professor_id " +
                     "LEFT JOIN users u ON p.user_id = u.user_id " +
                     "WHERE s.user_id = ? AND sc.semester = 'الفصل الأول' " +
                     "ORDER BY FIELD(sc.day, 'SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'), sc.start_time";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> scheduleItem = new HashMap<>();
                
                // تحويل اليوم إلى العربية
                String day = convertDayToArabic(rs.getString("day"));
                String time = rs.getString("start_time").substring(0, 5) + " - " + rs.getString("end_time").substring(0, 5);
                
                scheduleItem.put("day", day);
                scheduleItem.put("time", time);
                scheduleItem.put("course", rs.getString("course"));
                scheduleItem.put("room", rs.getString("room"));
                scheduleItem.put("professor", rs.getString("professor"));
                schedule.add(scheduleItem);
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في جلب الجدول الدراسي: " + e.getMessage());
        }

        return schedule;
    }

    /**
     * تحويل اليوم إلى العربية
     */
    private String convertDayToArabic(String day) {
        switch (day.toUpperCase()) {
            case "SUNDAY": return "الأحد";
            case "MONDAY": return "الإثنين";
            case "TUESDAY": return "الثلاثاء";
            case "WEDNESDAY": return "الأربعاء";
            case "THURSDAY": return "الخميس";
            case "FRIDAY": return "الجمعة";
            case "SATURDAY": return "السبت";
            default: return day;
        }
    }

    /**
     * الحصول على سجل الحضور
     */
    public List<Map<String, Object>> getStudentAttendance(int userId) {
        List<Map<String, Object>> attendance = new ArrayList<>();
        String sql = "SELECT c.course_name_ar as course, a.attendance_date, a.status, a.notes " +
                     "FROM attendance a " +
                     "JOIN courses c ON a.course_id = c.course_id " +
                     "JOIN students s ON a.student_id = s.student_id " +
                     "WHERE s.user_id = ? ORDER BY a.attendance_date DESC";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Map<String, Object> attendanceRecord = new HashMap<>();
                attendanceRecord.put("course", rs.getString("course"));
                attendanceRecord.put("date", rs.getString("attendance_date"));
                attendanceRecord.put("status", convertStatusToArabic(rs.getString("status")));
                attendanceRecord.put("notes", rs.getString("notes"));
                attendance.add(attendanceRecord);
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في جلب سجل الحضور: " + e.getMessage());
        }

        return attendance;
    }

    /**
     * تحويل حالة الحضور إلى العربية
     */
    private String convertStatusToArabic(String status) {
        switch (status.toUpperCase()) {
            case "PRESENT": return "حاضر";
            case "ABSENT": return "غائب";
            case "LATE": return "متأخر";
            default: return status;
        }
    }

    /**
     * الحصول على إحصائيات الحضور
     */
    public Map<String, Object> getAttendanceStats(int userId) {
        Map<String, Object> stats = new HashMap<>();
        String sql = "SELECT COUNT(*) as total, " +
                     "SUM(CASE WHEN status = 'PRESENT' THEN 1 ELSE 0 END) as present, " +
                     "SUM(CASE WHEN status = 'ABSENT' THEN 1 ELSE 0 END) as absent, " +
                     "SUM(CASE WHEN status = 'LATE' THEN 1 ELSE 0 END) as late " +
                     "FROM attendance a " +
                     "JOIN students s ON a.student_id = s.student_id " +
                     "WHERE s.user_id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int total = rs.getInt("total");
                int present = rs.getInt("present");
                int absent = rs.getInt("absent");
                int late = rs.getInt("late");
                double rate = total > 0 ? (present * 100.0 / total) : 0;

                stats.put("total", total);
                stats.put("present", present);
                stats.put("absent", absent);
                stats.put("late", late);
                stats.put("rate", String.format("%.1f%%", rate));
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في جلب إحصائيات الحضور: " + e.getMessage());
        }

        return stats;
    }

    /**
     * الحصول على الملف الشخصي للمستخدم
     */
    public Map<String, Object> getUserProfile(int userId) {
        Map<String, Object> profile = new HashMap<>();
        String sql = "SELECT u.full_name, u.email, u.phone, u.address, " +
                     "s.registration_number, s.department, s.level " +
                     "FROM users u " +
                     "LEFT JOIN students s ON u.user_id = s.user_id " +
                     "WHERE u.user_id = ?";

        try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                profile.put("name", rs.getString("full_name"));
                profile.put("email", rs.getString("email"));
                profile.put("phone", rs.getString("phone"));
                profile.put("address", rs.getString("address"));
                profile.put("registrationNumber", rs.getString("registration_number"));
                profile.put("department", rs.getString("department"));
                profile.put("level", rs.getInt("level"));
            }
        } catch (SQLException e) {
            System.err.println("❌ خطأ في جلب الملف الشخصي: " + e.getMessage());
        }

        return profile;
    }

    /**
     * التحقق من اتصال قاعدة البيانات
     */
    public boolean isConnected() {
        try {
            return connection != null
                    && !connection.isClosed()
                    && connection.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * إغلاق اتصال قاعدة البيانات بشكل آمن
     */
    public void closeConnection() {
        synchronized (connectionLock) {
            if (connection != null) {
                try {
                    if (!connection.isClosed()) {
                        connection.close();
                        System.out.println("✓ تم إغلاق الاتصال بقاعدة البيانات");
                    }
                } catch (SQLException e) {
                    System.err.println("❌ خطأ في إغلاق اتصال قاعدة البيانات: " + e.getMessage());
                } finally {
                    connection = null;
                    initialized = false;
                }
            }
        }
    }

    @Override
    public void close() {
        closeConnection();
    }
}