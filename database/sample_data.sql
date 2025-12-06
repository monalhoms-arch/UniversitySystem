-- ═══════════════════════════════════════════════════════════
-- نظام إدارة الجامعة - قاعدة البيانات الكاملة
-- University Management System - Complete Database
-- Système de Gestion Universitaire - Base de Données Complète
-- ═══════════════════════════════════════════════════════════
-- الإصدار / Version: 2.0.0
-- التاريخ / Date: November 2025
-- ═══════════════════════════════════════════════════════════

-- إنشاء قاعدة البيانات إذا لم تكن موجودة
CREATE DATABASE IF NOT EXISTS university_db 
CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

USE university_db;

-- حذف الجداول الموجودة
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS exam_scores;
DROP TABLE IF EXISTS exams;
DROP TABLE IF EXISTS attendance;
DROP TABLE IF EXISTS schedules;
DROP TABLE IF EXISTS enrollments;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS professors;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- ═══════════════════════════════════════════════════════════
-- 1. جدول المستخدمين / Users Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL COMMENT 'SHA-256 encrypted',
    email VARCHAR(100),
    full_name VARCHAR(100) NOT NULL,
    role ENUM('ADMIN', 'PROFESSOR', 'STUDENT') NOT NULL,
    language_preference ENUM('ar', 'fr', 'en') DEFAULT 'ar',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP NULL,
    is_active BOOLEAN DEFAULT TRUE,
    INDEX idx_username (username),
    INDEX idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 2. جدول الطلاب / Students Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE students (
    student_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    registration_number VARCHAR(20) UNIQUE NOT NULL,
    birth_date DATE,
    birth_place VARCHAR(100),
    phone VARCHAR(20),
    address TEXT,
    department VARCHAR(100) NOT NULL,
    level INT NOT NULL COMMENT 'السنة الدراسية / Academic Year',
    status ENUM('ACTIVE', 'GRADUATED', 'SUSPENDED', 'WITHDRAWN') DEFAULT 'ACTIVE',
    admission_date DATE,
    expected_graduation DATE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_registration (registration_number),
    INDEX idx_department (department),
    INDEX idx_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 3. جدول الأساتذة / Professors Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE professors (
    professor_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    employee_number VARCHAR(20) UNIQUE NOT NULL,
    department VARCHAR(100) NOT NULL,
    specialization VARCHAR(100),
    phone VARCHAR(20),
    office_location VARCHAR(50),
    hire_date DATE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_employee_number (employee_number),
    INDEX idx_department (department)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 4. جدول المواد الدراسية / Courses Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE courses (
    course_id INT PRIMARY KEY AUTO_INCREMENT,
    course_code VARCHAR(20) UNIQUE NOT NULL,
    course_name_ar VARCHAR(150) NOT NULL,
    course_name_fr VARCHAR(150),
    course_name_en VARCHAR(150),
    credits INT NOT NULL DEFAULT 6,
    department VARCHAR(100) NOT NULL,
    semester INT NOT NULL COMMENT '1-6 للثلاث سنوات',
    description_ar TEXT,
    description_fr TEXT,
    description_en TEXT,
    is_mandatory BOOLEAN DEFAULT TRUE,
    INDEX idx_course_code (course_code),
    INDEX idx_department (department),
    INDEX idx_semester (semester)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 5. جدول التسجيل في المواد / Enrollments Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE enrollments (
    enrollment_id INT PRIMARY KEY AUTO_INCREMENT,
    student_id INT NOT NULL,
    course_id INT NOT NULL,
    semester VARCHAR(20) NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    grade DECIMAL(5,2) DEFAULT NULL COMMENT 'من 0 إلى 20',
    status ENUM('ENROLLED', 'COMPLETED', 'FAILED', 'WITHDRAWN') DEFAULT 'ENROLLED',
    enrollment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completion_date DATE NULL,
    FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE,
    FOREIGN KEY (course_id) REFERENCES courses(course_id) ON DELETE CASCADE,
    UNIQUE KEY unique_enrollment (student_id, course_id, academic_year, semester),
    INDEX idx_student (student_id),
    INDEX idx_course (course_id),
    INDEX idx_academic_year (academic_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 6. جدول الجداول الدراسية / Schedules Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE schedules (
    schedule_id INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL,
    professor_id INT NOT NULL,
    day_of_week ENUM('SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY') NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    room VARCHAR(20) NOT NULL,
    semester VARCHAR(20) NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    FOREIGN KEY (course_id) REFERENCES courses(course_id) ON DELETE CASCADE,
    FOREIGN KEY (professor_id) REFERENCES professors(professor_id) ON DELETE CASCADE,
    INDEX idx_day (day_of_week),
    INDEX idx_room (room),
    INDEX idx_professor (professor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 7. جدول الحضور / Attendance Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE attendance (
    attendance_id INT PRIMARY KEY AUTO_INCREMENT,
    enrollment_id INT NOT NULL,
    schedule_id INT NOT NULL,
    attendance_date DATE NOT NULL,
    status ENUM('PRESENT', 'ABSENT', 'LATE', 'EXCUSED') NOT NULL,
    notes TEXT,
    recorded_by INT COMMENT 'professor_id',
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (enrollment_id) REFERENCES enrollments(enrollment_id) ON DELETE CASCADE,
    FOREIGN KEY (schedule_id) REFERENCES schedules(schedule_id) ON DELETE CASCADE,
    UNIQUE KEY unique_attendance (enrollment_id, schedule_id, attendance_date),
    INDEX idx_date (attendance_date),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 8. جدول الامتحانات / Exams Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE exams (
    exam_id INT PRIMARY KEY AUTO_INCREMENT,
    course_id INT NOT NULL,
    exam_type ENUM('MIDTERM', 'FINAL', 'QUIZ', 'PROJECT', 'HOMEWORK') NOT NULL,
    exam_date DATE NOT NULL,
    start_time TIME,
    max_score DECIMAL(5,2) NOT NULL DEFAULT 20.00,
    duration_minutes INT,
    room VARCHAR(20),
    description TEXT,
    FOREIGN KEY (course_id) REFERENCES courses(course_id) ON DELETE CASCADE,
    INDEX idx_exam_date (exam_date),
    INDEX idx_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- 9. جدول درجات الامتحانات / Exam Scores Table
-- ═══════════════════════════════════════════════════════════

CREATE TABLE exam_scores (
    score_id INT PRIMARY KEY AUTO_INCREMENT,
    exam_id INT NOT NULL,
    student_id INT NOT NULL,
    score DECIMAL(5,2) NOT NULL,
    graded_by INT COMMENT 'professor_id',
    graded_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    comments TEXT,
    FOREIGN KEY (exam_id) REFERENCES exams(exam_id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE,
    UNIQUE KEY unique_exam_score (exam_id, student_id),
    INDEX idx_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ═══════════════════════════════════════════════════════════
-- إدخال البيانات التجريبية / Sample Data
-- ═══════════════════════════════════════════════════════════

-- المستخدمين / Users (كلمة المرور: SHA-256)
INSERT INTO users (username, password, email, full_name, role, language_preference) VALUES
-- Admin
('admin', SHA2('admin123', 256), 'admin@university.dz', 'محمد العربي بن أحمد', 'ADMIN', 'ar'),

-- Professors
('prof_ahmed', SHA2('prof123', 256), 'ahmed.prof@university.dz', 'أحمد بن محمد الأمين', 'PROFESSOR', 'ar'),
('prof_fatima', SHA2('prof123', 256), 'fatima.prof@university.dz', 'فاطمة الزهراء بنت علي', 'PROFESSOR', 'fr'),
('prof_karim', SHA2('prof123', 256), 'karim.prof@university.dz', 'كريم بن عبد الرحمن', 'PROFESSOR', 'en'),
('prof_samira', SHA2('prof123', 256), 'samira.prof@university.dz', 'سميرة بنت حسن الطاهر', 'PROFESSOR', 'ar'),

-- Students
('student001', SHA2('student123', 256), 'student001@university.dz', 'خالد بن عمر', 'STUDENT', 'ar'),
('student002', SHA2('student123', 256), 'student002@university.dz', 'سارة بنت محمد', 'STUDENT', 'fr'),
('student003', SHA2('student123', 256), 'student003@university.dz', 'يوسف بن إبراهيم', 'STUDENT', 'ar'),
('student004', SHA2('student123', 256), 'student004@university.dz', 'نور الهدى بنت أحمد', 'STUDENT', 'en'),
('student005', SHA2('student123', 256), 'student005@university.dz', 'عبد الرحمن بن سالم', 'STUDENT', 'ar'),
('student006', SHA2('student123', 256), 'student006@university.dz', 'هدى بنت عبد الله', 'STUDENT', 'ar'),
('student007', SHA2('student123', 256), 'student007@university.dz', 'عمر بن يوسف', 'STUDENT', 'fr'),
('student008', SHA2('student123', 256), 'student008@university.dz', 'آمنة بنت علي', 'STUDENT', 'ar'),
('student009', SHA2('student123', 256), 'student009@university.dz', 'محمود بن حسين', 'STUDENT', 'en'),
('student010', SHA2('student123', 256), 'student010@university.dz', 'ليلى بنت خالد', 'STUDENT', 'ar');

-- الطلاب / Students
INSERT INTO students (user_id, registration_number, birth_date, birth_place, phone, address, department, level, status, admission_date, expected_graduation) VALUES
(6, '2021-CS-001', '2002-03-15', 'الجزائر العاصمة', '0555123456', 'حي السلام، الجزائر', 'علوم الحاسوب', 3, 'ACTIVE', '2021-09-01', '2024-06-30'),
(7, '2021-CS-002', '2002-07-22', 'وهران', '0555234567', 'حي النصر، وهران', 'علوم الحاسوب', 3, 'ACTIVE', '2021-09-01', '2024-06-30'),
(8, '2022-CS-003', '2003-01-10', 'قسنطينة', '0555345678', 'حي الزيتون، قسنطينة', 'علوم الحاسوب', 2, 'ACTIVE', '2022-09-01', '2025-06-30'),
(9, '2022-CS-004', '2003-05-18', 'عنابة', '0555456789', 'حي المستقبل، عنابة', 'علوم الحاسوب', 2, 'ACTIVE', '2022-09-01', '2025-06-30'),
(10, '2023-CS-005', '2004-09-25', 'سطيف', '0555567890', 'حي البستان، سطيف', 'علوم الحاسوب', 1, 'ACTIVE', '2023-09-01', '2026-06-30'),
(11, '2023-CS-006', '2004-11-30', 'تيزي وزو', '0555678901', 'حي الأمل، تيزي وزو', 'علوم الحاسوب', 1, 'ACTIVE', '2023-09-01', '2026-06-30'),
(12, '2021-CS-007', '2002-02-14', 'بجاية', '0555789012', 'حي السعادة، بجاية', 'علوم الحاسوب', 3, 'ACTIVE', '2021-09-01', '2024-06-30'),
(13, '2022-CS-008', '2003-08-08', 'الشلف', '0555890123', 'حي الفتح، الشلف', 'علوم الحاسوب', 2, 'ACTIVE', '2022-09-01', '2025-06-30'),
(14, '2023-CS-009', '2004-04-20', 'بسكرة', '0555901234', 'حي الحرية، بسكرة', 'علوم الحاسوب', 1, 'ACTIVE', '2023-09-01', '2026-06-30'),
(15, '2022-CS-010', '2003-12-12', 'بليدة', '0555012345', 'حي الورود، بليدة', 'علوم الحاسوب', 2, 'ACTIVE', '2022-09-01', '2025-06-30');

-- الأساتذة / Professors
INSERT INTO professors (user_id, employee_number, department, specialization, phone, office_location, hire_date) VALUES
(2, 'PROF-2015-001', 'علوم الحاسوب', 'هندسة البرمجيات', '0666123456', 'مكتب A201', '2015-09-01'),
(3, 'PROF-2017-002', 'علوم الحاسوب', 'قواعد البيانات', '0666234567', 'مكتب A202', '2017-09-01'),
(4, 'PROF-2018-003', 'علوم الحاسوب', 'الذكاء الاصطناعي', '0666345678', 'مكتب A203', '2018-09-01'),
(5, 'PROF-2019-004', 'علوم الحاسوب', 'أمن المعلومات', '0666456789', 'مكتب A204', '2019-09-01');

-- المواد الدراسية / Courses (متعددة اللغات)
INSERT INTO courses (course_code, course_name_ar, course_name_fr, course_name_en, credits, department, semester, description_ar, description_fr, description_en, is_mandatory) VALUES
-- السنة الثالثة / 3rd Year
('CS301', 'هندسة البرمجيات', 'Génie Logiciel', 'Software Engineering', 6, 'علوم الحاسوب', 5, 'مبادئ وأساليب تطوير البرمجيات الحديثة', 'Principes et méthodes modernes de développement logiciel', 'Modern software development principles and methods', TRUE),
('CS302', 'قواعد البيانات المتقدمة', 'Bases de Données Avancées', 'Advanced Databases', 6, 'علوم الحاسوب', 5, 'تصميم وإدارة قواعد البيانات المعقدة', 'Conception et gestion de bases de données complexes', 'Design and management of complex databases', TRUE),
('CS303', 'الذكاء الاصطناعي', 'Intelligence Artificielle', 'Artificial Intelligence', 5, 'علوم الحاسوب', 5, 'مقدمة في الذكاء الاصطناعي والتعلم الآلي', 'Introduction à l intelligence artificielle et l apprentissage automatique', 'Introduction to AI and machine learning', TRUE),
('CS304', 'أمن الشبكات', 'Sécurité des Réseaux', 'Network Security', 5, 'علوم الحاسوب', 5, 'مبادئ أمن المعلومات والشبكات', 'Principes de sécurité de l information et des réseaux', 'Information and network security principles', TRUE),
('CS305', 'تطوير تطبيقات الويب', 'Développement Web', 'Web Development', 4, 'علوم الحاسوب', 5, 'بناء تطبيقات الويب الحديثة', 'Construction d applications web modernes', 'Building modern web applications', TRUE),

-- السنة الثانية / 2nd Year
('CS201', 'البرمجة الموجهة بالكائنات', 'Programmation Orientée Objet', 'Object-Oriented Programming', 6, 'علوم الحاسوب', 3, 'مبادئ OOP باستخدام Java', 'Principes de POO avec Java', 'OOP principles using Java', TRUE),
('CS202', 'هياكل البيانات', 'Structures de Données', 'Data Structures', 6, 'علوم الحاسوب', 3, 'دراسة الهياكل الأساسية', 'Étude des structures fondamentales', 'Study of fundamental structures', TRUE),
('CS203', 'قواعد البيانات', 'Bases de Données', 'Databases', 5, 'علوم الحاسوب', 3, 'مقدمة في قواعد البيانات', 'Introduction aux bases de données', 'Introduction to databases', TRUE),
('CS204', 'نظم التشغيل', 'Systèmes d Exploitation', 'Operating Systems', 5, 'علوم الحاسوب', 3, 'مبادئ وآليات نظم التشغيل', 'Principes et mécanismes des OS', 'Operating systems principles', TRUE),

-- السنة الأولى / 1st Year
('CS101', 'مقدمة في علوم الحاسوب', 'Introduction à l Informatique', 'Introduction to Computer Science', 6, 'علوم الحاسوب', 1, 'المفاهيم الأساسية', 'Concepts fondamentaux', 'Fundamental concepts', TRUE),
('CS102', 'البرمجة 1', 'Programmation 1', 'Programming 1', 6, 'علوم الحاسوب', 1, 'أساسيات البرمجة بلغة C', 'Bases de programmation en C', 'Programming basics in C', TRUE),
('CS103', 'الرياضيات المنفصلة', 'Mathématiques Discrètes', 'Discrete Mathematics', 5, 'علوم الحاسوب', 1, 'المفاهيم الرياضية في الحاسوب', 'Concepts mathématiques en informatique', 'Mathematical concepts in CS', TRUE),
('CS104', 'مبادئ الخوارزميات', 'Principes des Algorithmes', 'Algorithm Principles', 5, 'علوم الحاسوب', 1, 'تصميم وتحليل الخوارزميات', 'Conception et analyse d algorithmes', 'Algorithm design and analysis', TRUE);

-- التسجيل في المواد / Enrollments
INSERT INTO enrollments (student_id, course_id, semester, academic_year, grade, status) VALUES
-- خالد - السنة الثالثة
(1, 1, 'الفصل الأول', '2024-2025', 15.5, 'COMPLETED'),
(1, 2, 'الفصل الأول', '2024-2025', 14.0, 'COMPLETED'),
(1, 3, 'الفصل الأول', '2024-2025', 16.0, 'ENROLLED'),
(1, 4, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED'),
(1, 5, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED'),

-- سارة - السنة الثالثة
(2, 1, 'الفصل الأول', '2024-2025', 17.0, 'COMPLETED'),
(2, 2, 'الفصل الأول', '2024-2025', 16.5, 'COMPLETED'),
(2, 3, 'الفصل الأول', '2024-2025', 15.0, 'ENROLLED'),
(2, 4, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED'),
(2, 5, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED'),

-- يوسف - السنة الثانية
(3, 6, 'الفصل الأول', '2024-2025', 15.0, 'COMPLETED'),
(3, 7, 'الفصل الأول', '2024-2025', 14.0, 'ENROLLED'),
(3, 8, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED'),
(3, 9, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED'),

-- نور - السنة الثانية
(4, 6, 'الفصل الأول', '2024-2025', 16.5, 'COMPLETED'),
(4, 7, 'الفصل الأول', '2024-2025', 15.5, 'ENROLLED'),
(4, 8, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED'),
(4, 9, 'الفصل الأول', '2024-2025', NULL, 'ENROLLED');

-- الجداول الدراسية / Schedules
INSERT INTO schedules (course_id, professor_id, day_of_week, start_time, end_time, room, semester, academic_year) VALUES
-- هندسة البرمجيات
(1, 1, 'SUNDAY', '08:00:00', '10:00:00', 'A101', 'الفصل الأول', '2024-2025'),
(1, 1, 'TUESDAY', '08:00:00', '10:00:00', 'A101', 'الفصل الأول', '2024-2025'),
(1, 1, 'THURSDAY', '08:00:00', '10:00:00', 'A101', 'الفصل الأول', '2024-2025'),

-- قواعد البيانات المتقدمة
(2, 2, 'SUNDAY', '10:30:00', '12:30:00', 'B202', 'الفصل الأول', '2024-2025'),
(2, 2, 'WEDNESDAY', '10:30:00', '12:30:00', 'B202', 'الفصل الأول', '2024-2025'),
(2, 2, 'THURSDAY', '10:30:00', '12:30:00', 'B202', 'الفصل الأول', '2024-2025'),

-- الذكاء الاصطناعي
(3, 3, 'MONDAY', '13:00:00', '15:00:00', 'C303', 'الفصل الأول', '2024-2025'),
(3, 3, 'WEDNESDAY', '13:00:00', '15:00:00', 'C303', 'الفصل الأول', '2024-2025');

-- الامتحانات / Exams
INSERT INTO exams (course_id, exam_type, exam_date, start_time, max_score, duration_minutes, room, description) VALUES
(1, 'MIDTERM', '2024-11-10', '08:00:00', 20, 90, 'Hall A', 'امتحان منتصف الفصل'),
(1, 'FINAL', '2025-01-15', '08:00:00', 20, 120, 'Hall A', 'الامتحان النهائي'),
(2, 'MIDTERM', '2024-11-12', '08:00:00', 20, 90, 'Hall B', 'امتحان منتصف الفصل'),
(2, 'FINAL', '2025-01-17', '08:00:00', 20, 120, 'Hall B', 'الامتحان النهائي'),
(3, 'MIDTERM', '2024-11-14', '08:00:00', 20, 90, 'Hall C', 'امتحان منتصف الفصل'),
(6, 'MIDTERM', '2024-11-11', '08:00:00', 20, 90, 'Hall D', 'امتحان منتصف الفصل');

-- درجات الامتحانات / Exam Scores
INSERT INTO exam_scores (exam_id, student_id, score, graded_by, comments) VALUES
(1, 1, 15.5, 1, 'أداء جيد جداً'),
(1, 2, 17.0, 1, 'ممتاز'),
(3, 1, 14.0, 2, 'جيد'),
(3, 2, 16.5, 2, 'ممتاز'),
(6, 3, 15.0, 1, 'جيد جداً'),
(6, 4, 16.5, 1, 'ممتاز');

-- الحضور / Attendance (عينة)
INSERT INTO attendance (enrollment_id, schedule_id, attendance_date, status, notes) VALUES
(1, 1, '2024-10-20', 'PRESENT', NULL),
(1, 2, '2024-10-22', 'PRESENT', NULL),
(1, 3, '2024-10-24', 'LATE', 'تأخر 10 دقائق'),
(6, 1, '2024-10-20', 'PRESENT', NULL),
(6, 2, '2024-10-22', 'PRESENT', NULL),
(6, 3, '2024-10-24', 'PRESENT', NULL);

-- ═══════════════════════════════════════════════════════════
-- عرض ملخص البيانات / Data Summary
-- ═══════════════════════════════════════════════════════════

SELECT '════════════════════════════════════════' AS '';
SELECT 'ملخص البيانات - Data Summary' AS '';
SELECT '════════════════════════════════════════' AS '';
SELECT COUNT(*) AS 'عدد المستخدمين / Total Users' FROM users;
SELECT COUNT(*) AS 'عدد الطلاب / Total Students' FROM students;
SELECT COUNT(*) AS 'عدد الأساتذة / Total Professors' FROM professors;
SELECT COUNT(*) AS 'عدد المواد / Total Courses' FROM courses;
SELECT COUNT(*) AS 'عدد التسجيلات / Total Enrollments' FROM enrollments;
SELECT COUNT(*) AS 'عدد الحصص / Total Schedules' FROM schedules;
SELECT COUNT(*) AS 'عدد الامتحانات / Total Exams' FROM exams;

SELECT '════════════════════════════════════════' AS '';
SELECT 'بيانات تسجيل الدخول - Login Credentials' AS '';
SELECT '════════════════════════════════════════' AS '';

SELECT 'المدير / Admin' AS 'الدور / Role', 
       'admin' AS 'اسم المستخدم / Username', 
       'admin123' AS 'كلمة المرور / Password';

SELECT 'أستاذ / Professor' AS 'الدور / Role', 
       'prof_ahmed' AS 'اسم المستخدم / Username', 
       'prof123' AS 'كلمة المرور / Password';

SELECT 'طالب / Student' AS 'الدور / Role', 
       'student001' AS 'اسم المستخدم / Username', 
       'student123' AS 'كلمة المرور / Password';

SELECT '════════════════════════════════════════' AS '';
SELECT '✓ تم إنشاء قاعدة البيانات بنجاح' AS '';
SELECT '✓ Database created successfully' AS '';
SELECT '✓ Base de données créée avec succès' AS '';
SELECT '════════════════════════════════════════' AS '';