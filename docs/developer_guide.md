# 👨‍💻 دليل المطور - Developer Guide

## 📚 جدول المحتويات

1. [البنية المعمارية](#architecture)
2. [إضافة ميزات جديدة](#new-features)
3. [إضافة لغة جديدة](#new-language)
4. [تخصيص PDF](#customize-pdf)
5. [إضافة تقارير جديدة](#new-reports)
6. [التكامل مع APIs خارجية](#api-integration)
7. [أفضل الممارسات](#best-practices)

---

## <a id="architecture"></a>🏗️ البنية المعمارية

### نموذج الطبقات

```
┌─────────────────────────────────────┐
│     Presentation Layer (Client)     │
│  - Swing GUI Components             │
│  - Language Management              │
│  - PDF Generation                   │
└──────────────┬──────────────────────┘
               │ Socket Communication
┌──────────────▼──────────────────────┐
│     Business Logic Layer (Server)   │
│  - Request Handling                 │
│  - Authentication                   │
│  - Business Rules                   │
└──────────────┬──────────────────────┘
               │ JDBC
┌──────────────▼──────────────────────┐
│     Data Access Layer               │
│  - DatabaseManager                  │
│  - SQL Queries                      │
└──────────────┬──────────────────────┘
               │
┌──────────────▼──────────────────────┐
│     Database (MySQL)                │
│  - 9 Tables                         │
│  - Relations & Constraints          │
└─────────────────────────────────────┘
```

### تدفق البيانات

```
Client Request → Server → Database → Server Response → Client
```

---

## <a id="new-features"></a>✨ إضافة ميزات جديدة

### 1. إضافة طلب جديد للخادم

#### الخطوة 1: تعريف الطلب في العميل

```java
// في UniversityClientMultilingual.java
private void handleNewFeature() {
    Map<String, Object> request = new HashMap<>();
    request.put("action", "NEW_FEATURE");
    request.put("param1", "value1");
    request.put("param2", "value2");
    
    Map<String, Object> response = sendRequest(request);
    
    if ("SUCCESS".equals(response.get("status"))) {
        // معالجة الاستجابة الناجحة
        JOptionPane.showMessageDialog(this, 
            response.get("message"));
    } else {
        // معالجة الخطأ
        JOptionPane.showMessageDialog(this, 
            response.get("message"), 
            "Error", 
            JOptionPane.ERROR_MESSAGE);
    }
}
```

#### الخطوة 2: معالجة الطلب في الخادم

```java
// في UniversityServer.java - ClientHandler
private Map<String, Object> processRequest(Map<String, Object> request) {
    String action = (String) request.get("action");
    
    switch (action) {
        case "NEW_FEATURE":
            return handleNewFeature(request);
        // ... الطلبات الأخرى
    }
}

private Map<String, Object> handleNewFeature(Map<String, Object> request) {
    Map<String, Object> response = new HashMap<>();
    
    try {
        // منطق العمل هنا
        String param1 = (String) request.get("param1");
        String param2 = (String) request.get("param2");
        
        // تنفيذ العملية
        boolean success = performOperation(param1, param2);
        
        if (success) {
            response.put("status", "SUCCESS");
            response.put("message", "تمت العملية بنجاح");
            response.put("data", resultData);
        } else {
            response.put("status", "ERROR");
            response.put("message", "فشلت العملية");
        }
        
    } catch (Exception e) {
        response.put("status", "ERROR");
        response.put("message", e.getMessage());
    }
    
    return response;
}
```

#### الخطوة 3: إضافة استعلام قاعدة البيانات

```java
// في DatabaseManager.java أو كلاس DAO منفصل
public boolean performOperation(String param1, String param2) {
    String sql = "INSERT INTO table_name (col1, col2) VALUES (?, ?)";
    
    try (PreparedStatement stmt = connection.prepareStatement(sql)) {
        stmt.setString(1, param1);
        stmt.setString(2, param2);
        
        int rows = stmt.executeUpdate();
        return rows > 0;
        
    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}
```

---

## <a id="new-language"></a>🌍 إضافة لغة جديدة

### مثال: إضافة اللغة الإسبانية

```java
// في LanguageManager.java

public enum Language {
    ARABIC("ar", "العربية", true),
    FRENCH("fr", "Français", false),
    ENGLISH("en", "English", false),
    SPANISH("es", "Español", false);  // لغة جديدة ✨
    
    // ...
}

private void loadSpanishTranslations() {
    Map<String, String> es = new HashMap<>();
    
    // الترجمات الأساسية
    es.put("app.name", "Sistema de Gestión Universitaria");
    es.put("app.welcome", "Bienvenido");
    es.put("app.logout", "Cerrar sesión");
    
    // تسجيل الدخول
    es.put("login.title", "Iniciar sesión");
    es.put("login.username", "Nombre de usuario");
    es.put("login.password", "Contraseña");
    es.put("login.button", "Entrar");
    
    // القوائم
    es.put("menu.home", "Inicio");
    es.put("menu.courses", "Cursos");
    es.put("menu.schedule", "Horario");
    es.put("menu.grades", "Calificaciones");
    
    // الدرجات
    es.put("grade.midterm", "Examen parcial");
    es.put("grade.final", "Examen final");
    es.put("grade.passed", "Aprobado");
    es.put("grade.failed", "Reprobado");
    
    // ... أضف المزيد من الترجمات
    
    translations.put("es", es);
}

// تحديث loadTranslations()
private void loadTranslations() {
    loadArabicTranslations();
    loadFrenchTranslations();
    loadEnglishTranslations();
    loadSpanishTranslations();  // ✨ إضافة اللغة الجديدة
}
```

### تحديث واجهة اختيار اللغة

```java
// في UniversityClientMultilingual.java
String[] languages = {
    langManager.get("language.arabic"),
    langManager.get("language.french"),
    langManager.get("language.english"),
    langManager.get("language.spanish")  // ✨ اللغة الجديدة
};

private void changeLanguage() {
    int index = languageSelector.getSelectedIndex();
    Language[] langs = {
        Language.ARABIC, 
        Language.FRENCH, 
        Language.ENGLISH,
        Language.SPANISH  // ✨ اللغة الجديدة
    };
    langManager.setLanguage(langs[index]);
    updateUILanguage();
}
```

---

## <a id="customize-pdf"></a>📄 تخصيص PDF

### 1. تغيير تصميم الترويسة

```java
// في PDFGenerator.java
private void addHeader(Document document) throws DocumentException {
    // إضافة صورة/شعار
    try {
        Image logo = Image.getInstance("src/images/university_logo.png");
        logo.scaleToFit(100, 100);
        logo.setAlignment(Element.ALIGN_CENTER);
        document.add(logo);
    } catch (IOException e) {
        e.printStackTrace();
    }
    
    // تغيير الألوان
    Font titleFont = new Font(arabicFont, 24, Font.BOLD, BaseColor.BLUE);
    
    // إضافة معلومات إضافية
    Paragraph info = new Paragraph();
    info.add(new Chunk("البريد الإلكتروني: info@university.dz\n", subtitleFont));
    info.add(new Chunk("الهاتف: +213 21 00 00 00\n", subtitleFont));
    info.setAlignment(Element.ALIGN_CENTER);
    document.add(info);
}
```

### 2. إضافة رسوم بيانية

```java
// استخدام مكتبة JFreeChart
private void addGradeChart(Document document, StudentTranscriptData data) 
    throws DocumentException {
    
    DefaultCategoryDataset dataset = new DefaultCategoryDataset();
    
    for (CourseGrade grade : data.grades) {
        dataset.addValue(grade.total, "الدرجات", grade.courseName);
    }
    
    JFreeChart chart = ChartFactory.createBarChart(
        "توزيع الدرجات",
        "المواد",
        "الدرجة",
        dataset
    );
    
    // تحويل الرسم إلى صورة
    BufferedImage bufferedImage = chart.createBufferedImage(500, 300);
    Image chartImage = Image.getInstance(bufferedImage, null);
    document.add(chartImage);
}
```

### 3. إضافة جدول مخصص

```java
private void addCustomTable(Document document) throws DocumentException {
    PdfPTable table = new PdfPTable(3);
    table.setWidthPercentage(100);
    
    // رؤوس ملونة
    PdfPCell header1 = new PdfPCell(new Phrase("العمود 1", headerFont));
    header1.setBackgroundColor(new BaseColor(52, 152, 219));
    header1.setHorizontalAlignment(Element.ALIGN_CENTER);
    table.addCell(header1);
    
    // إضافة صفوف بألوان متناوبة
    for (int i = 0; i < data.size(); i++) {
        PdfPCell cell = new PdfPCell(new Phrase(data.get(i), cellFont));
        
        if (i % 2 == 0) {
            cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        }
        
        table.addCell(cell);
    }
    
    document.add(table);
}
```

### 4. إضافة QR Code

```java
// استخدام مكتبة ZXing
import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;

private void addQRCode(Document document, String data) 
    throws DocumentException {
    
    try {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(
            data, 
            BarcodeFormat.QR_CODE, 
            200, 
            200
        );
        
        BufferedImage qrImage = MatrixToImageWriter.toBufferedImage(bitMatrix);
        Image qrCode = Image.getInstance(qrImage, null);
        qrCode.setAlignment(Element.ALIGN_RIGHT);
        document.add(qrCode);
        
    } catch (Exception e) {
        e.printStackTrace();
    }
}
```

---

## <a id="new-reports"></a>📊 إضافة تقارير جديدة

### 1. تقرير الحضور

```java
public class AttendanceReportGenerator extends PDFGenerator {
    
    public boolean generateAttendanceReport(
        AttendanceReportData data, 
        String outputPath) {
        
        Document document = new Document(PageSize.A4);
        
        try {
            PdfWriter writer = PdfWriter.getInstance(
                document, 
                new FileOutputStream(outputPath)
            );
            document.open();
            
            // العنوان
            addTitle(document, "تقرير الحضور والغياب");
            
            // معلومات الطالب
            addStudentInfo(document, data.studentInfo);
            
            // جدول الحضور
            addAttendanceTable(document, data.attendanceRecords);
            
            // الإحصائيات
            addAttendanceStatistics(document, data);
            
            document.close();
            return true;
            
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    
    private void addAttendanceStatistics(
        Document document, 
        AttendanceReportData data) throws DocumentException {
        
        int total = data.attendanceRecords.size();
        int present = data.getPresentCount();
        int absent = data.getAbsentCount();
        double percentage = (present * 100.0) / total;
        
        PdfPTable statsTable = new PdfPTable(2);
        statsTable.setWidthPercentage(50);
        
        addStatCell(statsTable, "مجموع الحصص", String.valueOf(total));
        addStatCell(statsTable, "الحضور", String.valueOf(present));
        addStatCell(statsTable, "الغياب", String.valueOf(absent));
        addStatCell(statsTable, "النسبة المئوية", 
                    String.format("%.2f%%", percentage));
        
        document.add(statsTable);
    }
}

// فئة البيانات
public class AttendanceReportData {
    public StudentInfo studentInfo;
    public List<AttendanceRecord> attendanceRecords;
    
    public int getPresentCount() {
        return (int) attendanceRecords.stream()
            .filter(r -> r.status.equals("PRESENT"))
            .count();
    }
    
    public int getAbsentCount() {
        return (int) attendanceRecords.stream()
            .filter(r -> r.status.equals("ABSENT"))
            .count();
    }
}
```

### 2. تقرير المعدلات الفصلية

```java
public boolean generateSemesterReport(
    SemesterReportData data, 
    String outputPath) {
    
    Document document = new Document(PageSize.A4, 36, 36, 54, 54);
    
    try {
        PdfWriter.getInstance(document, new FileOutputStream(outputPath));
        document.open();
        
        // ترويسة مخصصة
        addCustomHeader(document, "تقرير الأداء الفصلي");
        
        // معلومات الطالب والفصل
        addSemesterInfo(document, data);
        
        // جدول المواد والدرجات
        addCoursesTable(document, data.courses);
        
        // رسم بياني للأداء
        addPerformanceChart(document, data);
        
        // التوصيات
        addRecommendations(document, data);
        
        document.close();
        return true;
        
    } catch (Exception e) {
        e.printStackTrace();
        return false;
    }
}
```

---

## <a id="api-integration"></a>🔌 التكامل مع APIs خارجية

### 1. التكامل مع Email API

```java
public class EmailService {
    private static final String API_KEY = "your_api_key";
    
    public boolean sendTranscriptByEmail(
        String studentEmail, 
        String pdfPath) {
        
        try {
            // استخدام مكتبة مثل JavaMail
            Properties props = new Properties();
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.port", "587");
            props.put("mail.smtp.auth", "true");
            
            Session session = Session.getInstance(props, 
                new Authenticator() {
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(
                            "university@email.com", 
                            "password"
                        );
                    }
                });
            
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress("university@email.com"));
            message.setRecipients(
                Message.RecipientType.TO,
                InternetAddress.parse(studentEmail)
            );
            message.setSubject("كشف النقاط - Relevé de Notes");
            
            // إرفاق PDF
            MimeBodyPart messageBodyPart = new MimeBodyPart();
            messageBodyPart.setText("تجدون مرفقاً كشف نقاطكم...");
            
            MimeBodyPart attachPart = new MimeBodyPart();
            attachPart.attachFile(pdfPath);
            
            Multipart multipart = new MimeMultipart();
            multipart.addBodyPart(messageBodyPart);
            multipart.addBodyPart(attachPart);
            
            message.setContent(multipart);
            
            Transport.send(message);
            return true;
            
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
```

### 2. التكامل مع SMS API

```java
public class SMSService {
    
    public boolean sendGradeNotification(
        String phoneNumber, 
        String courseName, 
        double grade) {
        
        try {
            String message = String.format(
                "تم إضافة درجة جديدة: %s - %.2f/20",
                courseName, grade
            );
            
            // استخدام Twilio أو أي خدمة SMS
            URL url = new URL("https://api.sms-provider.com/send");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + API_KEY);
            
            // إرسال البيانات
            String jsonInputString = String.format(
                "{\"to\":\"%s\",\"message\":\"%s\"}",
                phoneNumber, message
            );
            
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInputString.getBytes("utf-8");
                os.write(input, 0, input.length);
            }
            
            int responseCode = conn.getResponseCode();
            return responseCode == 200;
            
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
```

---

## <a id="best-practices"></a>✅ أفضل الممارسات

### 1. إدارة الاستثناءات

```java
// ❌ سيء
public void method() {
    try {
        // code
    } catch (Exception e) {
        e.printStackTrace();
    }
}

// ✅ جيد
public void method() throws CustomException {
    try {
        // code
    } catch (SQLException e) {
        Config.error("Database error: " + e.getMessage());
        throw new DatabaseException("فشل في الوصول لقاعدة البيانات", e);
    } catch (IOException e) {
        Config.error("IO error: " + e.getMessage());
        throw new FileException("فشل في قراءة الملف", e);
    }
}
```

### 2. استخدام Connection Pool

```java
public class DatabaseConnectionPool {
    private static HikariDataSource dataSource;
    
    static {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(Config.DB_URL);
        config.setUsername(Config.DB_USER);
        config.setPassword(Config.DB_PASSWORD);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(5);
        
        dataSource = new HikariDataSource(config);
    }
    
    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}
```

### 3. استخدام DAO Pattern

```java
public interface StudentDAO {
    Student getById(int id);
    List<Student> getAll();
    boolean save(Student student);
    boolean update(Student student);
    boolean delete(int id);
}

public class StudentDAOImpl implements StudentDAO {
    private Connection connection;
    
    @Override
    public Student getById(int id) {
        String sql = "SELECT * FROM students WHERE student_id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToStudent(rs);
            }
        } catch (SQLException e) {
            Config.error("Error getting student: " + e.getMessage());
        }
        
        return null;
    }
    
    private Student mapResultSetToStudent(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setStudentId(rs.getInt("student_id"));
        student.setRegistrationNumber(rs.getString("registration_number"));
        student.setFullName(rs.getString("full_name"));
        // ... map other fields
        return student;
    }
}
```

### 4. التحقق من المدخلات

```java
public class ValidationUtils {
    
    public static boolean isValidEmail(String email) {
        String regex = "^[A-Za-z0-9+_.-]+@(.+)$";
        return email != null && email.matches(regex);
    }
    
    public static boolean isValidPhone(String phone) {
        String regex = "^0[5-7][0-9]{8}$"; // للجزائر
        return phone != null && phone.matches(regex);
    }
    
    public static boolean isValidGrade(double grade) {
        return grade >= 0 && grade <= 20;
    }
}

// الاستخدام
if (!ValidationUtils.isValidEmail(email)) {
    throw new ValidationException("البريد الإلكتروني غير صالح");
}
```

### 5. Logging محسّن

```java
import java.util.logging.*;

public class AppLogger {
    private static final Logger logger = Logger.getLogger("UniversitySystem");
    
    static {
        try {
            FileHandler fileHandler = new FileHandler("logs/app.log", true);
            fileHandler.setFormatter(new SimpleFormatter());
            logger.addHandler(fileHandler);
            logger.setLevel(Level.ALL);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    public static void info(String message) {
        logger.info(message);
    }
    
    public static void error(String message, Exception e) {
        logger.log(Level.SEVERE, message, e);
    }
    
    public static void debug(String message) {
        if (Config.DEBUG_MODE) {
            logger.fine(message);
        }
    }
}
```

---

## 🎯 الخلاصة

هذا الدليل يوفر لك الأساسيات لتطوير وتوسيع النظام. تذكر دائماً:

1. ✅ اختبر الكود قبل النشر
2. ✅ اتبع معايير الترميز
3. ✅ وثّق الكود الجديد
4. ✅ استخدم Git للتحكم في الإصدارات
5. ✅ راجع الكود مع الفريق

**Happy Coding! 🚀**

---

*لمزيد من المساعدة، راجع [التوثيق الكامل](README.md)*
