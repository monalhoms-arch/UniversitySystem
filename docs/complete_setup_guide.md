# 🎓 دليل الإعداد الكامل - نظام إدارة الجامعة متعدد اللغات

## ✨ الميزات الجديدة

- ✅ **دعم 3 لغات**: العربية، الفرنسية، الإنجليزية
- ✅ **توليد كشف النقاط PDF** مع دعم اللغات الثلاث
- ✅ **واجهة قابلة للتطوير** بسهولة
- ✅ **معمارية Client-Server** محكمة
- ✅ **دعم RTL** للعربية

---

## 📋 المتطلبات الأساسية

### 1. البرمجيات المطلوبة

| البرنامج | الرابط | الملاحظات |
|---------|--------|-----------|
| **XAMPP** | https://www.apachefriends.org/ | لقاعدة البيانات MySQL |
| **NetBeans** | https://netbeans.apache.org/ | IDE للتطوير |
| **JDK 11+** | https://www.oracle.com/java/technologies/downloads/ | مضمن مع NetBeans |

### 2. المكتبات المطلوبة

```xml
<!-- Maven Dependencies -->
<dependencies>
    <!-- MySQL Connector -->
    <dependency>
        <groupId>mysql</groupId>
        <artifactId>mysql-connector-java</artifactId>
        <version>8.0.33</version>
    </dependency>
    
    <!-- iText PDF (لتوليد PDF) -->
    <dependency>
        <groupId>com.itextpdf</groupId>
        <artifactId>itextpdf</artifactId>
        <version>5.5.13.3</version>
    </dependency>
</dependencies>
```

**تحميل المكتبات يدوياً:**
- MySQL Connector: https://dev.mysql.com/downloads/connector/j/
- iText PDF: https://repo1.maven.org/maven2/com/itextpdf/itextpdf/5.5.13.3/

---

## 🗂️ هيكل المشروع الكامل

```
UniversitySystem/
│
├── src/
│   ├── com/university/
│   │   ├── config/
│   │   │   ├── Config.java                 # الإعدادات المركزية
│   │   │   └── TestConnection.java         # اختبار الاتصال
│   │   │
│   │   ├── i18n/
│   │   │   └── LanguageManager.java        # نظام اللغات المتعددة
│   │   │
│   │   ├── server/
│   │   │   ├── UniversityServer.java       # الخادم الرئيسي
│   │   │   └── database/
│   │   │       └── DatabaseManager.java    # إدارة قاعدة البيانات
│   │   │
│   │   ├── client/
│   │   │   └── UniversityClientMultilingual.java  # العميل متعدد اللغات
│   │   │
│   │   ├── models/
│   │   │   ├── User.java                   # نموذج المستخدم
│   │   │   ├── Student.java                # نموذج الطالب
│   │   │   ├── Course.java                 # نموذج المادة
│   │   │   └── Grade.java                  # نموذج الدرجة
│   │   │
│   │   └── utils/
│   │       └── PDFGenerator.java           # مولد ملفات PDF
│   │
│   └── fonts/                               # خطوط للـ PDF
│       └── arial.ttf                        # خط Arial لدعم العربية
│
├── lib/
│   ├── mysql-connector-java-8.x.xx.jar
│   └── itextpdf-5.5.13.3.jar
│
├── database/
│   └── schema_with_data.sql                 # قاعدة البيانات + البيانات
│
└── README.md
```

---

## 🚀 خطوات الإعداد

### المرحلة 1: إعداد قاعدة البيانات (5 دقائق)

#### 1. تشغيل XAMPP
```
1. افتح XAMPP Control Panel
2. Start → MySQL (انتظر حتى يصبح أخضر ✅)
```

#### 2. إنشاء قاعدة البيانات
```
1. افتح المتصفح → http://localhost/phpmyadmin
2. New → اسم قاعدة البيانات: university_db
3. Collation: utf8mb4_unicode_ci
4. Create
```

#### 3. استيراد البيانات
```
1. اختر university_db
2. Import → Choose File
3. اختر ملف schema_with_data.sql
4. Go → انتظر رسالة النجاح ✅
```

---

### المرحلة 2: إعداد المشروع في NetBeans (10 دقائق)

#### 1. إنشاء المشروع

```
File → New Project → Java Application
Project Name: UniversitySystem
✅ Create Main Class: com.university.Main
Finish
```

#### 2. إضافة المكتبات

**الطريقة الأولى (Maven) - موصى بها:**
```xml
1. انقر بالزر الأيمن على المشروع
2. Properties → Build → Compile
3. Add JAR/Folder
4. اختر mysql-connector و itextpdf
5. OK
```

**الطريقة الثانية (يدوي):**
```
1. انقر بالزر الأيمن على Libraries
2. Add JAR/Folder
3. اختر mysql-connector-java-8.x.xx.jar
4. كرر للملف itextpdf-5.5.13.3.jar
```

#### 3. إنشاء الحزم

انقر بالزر الأيمن على **Source Packages** → **New** → **Java Package**

أنشئ الحزم التالية:
```
✅ com.university.config
✅ com.university.i18n
✅ com.university.server
✅ com.university.server.database
✅ com.university.client
✅ com.university.models
✅ com.university.utils
```

#### 4. إضافة ملفات الكود

انسخ كل ملف من الـ Artifacts إلى الحزمة المناسبة:

| الملف | الحزمة |
|------|--------|
| Config.java | com.university.config |
| LanguageManager.java | com.university.i18n |
| DatabaseManager.java | com.university.server.database |
| UniversityServer.java | com.university.server |
| UniversityClientMultilingual.java | com.university.client |
| PDFGenerator.java | com.university.utils |

**كيفية إضافة ملف:**
```
1. انقر بالزر الأيمن على الحزمة
2. New → Java Class
3. اسم الملف (بدون .java)
4. Finish
5. احذف المحتوى والصق الكود من الـ Artifact
```

#### 5. إضافة الخطوط للـ PDF

```
1. أنشئ مجلد fonts في src/
2. ضع ملف arial.ttf (خط عربي)
3. يمكن تحميله من: https://www.wfonts.com/font/arial
```

---

### المرحلة 3: الإعدادات (2 دقيقة)

#### 1. تحديث Config.java

افتح `Config.java` وتحقق من:

```java
// إعدادات قاعدة البيانات
public static final String DB_HOST = "localhost";
public static final int DB_PORT = 3306;
public static final String DB_NAME = "university_db";
public static final String DB_USER = "root";
public static final String DB_PASSWORD = "";  // فارغ في XAMPP

// إعدادات الخادم
public static final String SERVER_HOST = "localhost";
public static final int SERVER_PORT = 5000;
```

---

## ✅ اختبار المشروع

### اختبار 1: قاعدة البيانات

```java
// شغّل TestConnection.java
Run File (Shift+F6)

// يجب أن ترى:
✓ تم الاتصال بقاعدة البيانات بنجاح
✓ قاعدة البيانات: university_db
```

### اختبار 2: الخادم

```java
// شغّل UniversityServer.java
Run File (Shift+F6)

// يجب أن ترى:
═══════════════════════════════════════
   نظام إدارة الجامعة - الخادم
═══════════════════════════════════════
✓ الخادم يعمل على المنفذ: 5000
✓ في انتظار اتصال العملاء...
```

### اختبار 3: العميل

```java
// شغّل UniversityClientMultilingual.java
Run File (Shift+F6)

// يجب أن تظهر:
نافذة تسجيل الدخول مع شريط اختيار اللغة
```

---

## 🎮 التشغيل الكامل

### الترتيب الصحيح:

```
1. تشغيل MySQL في XAMPP ✅
2. تشغيل UniversityServer.java ✅
3. تشغيل UniversityClientMultilingual.java ✅
```

### بيانات تسجيل الدخول:

| الدور | Username | Password |
|------|----------|----------|
| طالب | student001 | student123 |
| أستاذ | prof_ahmed | prof123 |
| مدير | admin | admin123 |

---

## 🌍 اختبار اللغات المتعددة

### 1. تغيير اللغة

```
في شاشة تسجيل الدخول:
✅ اختر اللغة من القائمة العلوية
✅ ستتحدث الواجهة تلقائياً
✅ اتجاه النص سيتغير للعربية (RTL)
```

### 2. اللغات المتوفرة

- 🇩🇿 **العربية** - الافتراضية (RTL)
- 🇫🇷 **Français** - الفرنسية (LTR)
- 🇬🇧 **English** - الإنجليزية (LTR)

---

## 📄 توليد كشف النقاط PDF

### الخطوات:

```
1. سجل الدخول كطالب
2. اذهب إلى قائمة "الدرجات" / "Notes" / "Grades"
3. اضغط على زر "تحميل كشف النقاط PDF"
4. اختر مكان الحفظ
5. سيتم توليد PDF باللغة المختارة ✅
```

### محتويات الـ PDF:

- ✅ معلومات الطالب
- ✅ جدول الدرجات التفصيلي
- ✅ المعدل الفصلي والتراكمي
- ✅ التاريخ والتوقيع
- ✅ يدعم العربية والفرنسية والإنجليزية

---

## 🔧 التخصيص والتطوير

### إضافة ترجمة جديدة:

```java
// في LanguageManager.java
private void loadYourLanguageTranslations() {
    Map<String, String> lang = new HashMap<>();
    lang.put("app.name", "Your Translation");
    // أضف المزيد...
    translations.put("xx", lang);
}
```

### إضافة حقول جديدة للـ PDF:

```java
// في PDFGenerator.java - StudentTranscriptData
public class StudentTranscriptData {
    public String newField; // أضف الحقل الجديد
    // ...
}

// في addStudentInfo()
addInfoCell(table, "Label", data.newField, labelFont, valueFont);
```

### تغيير تصميم PDF:

```java
// في PDFGenerator.java
// غيّر الألوان
BaseColor.BLUE → BaseColor.RED

// غيّر حجم الخط
Font titleFont = new Font(arabicFont, 24, Font.BOLD);

// أضف صورة/شعار
Image logo = Image.getInstance("logo.png");
document.add(logo);
```

---

## 🐛 حل المشاكل الشائعة

### مشكلة 1: الخط العربي لا يظهر في PDF

```
السبب: ملف arial.ttf غير موجود

الحل:
1. حمّل arial.ttf من: https://www.wfonts.com/font/arial
2. ضعه في مجلد src/fonts/
3. أو غيّر المسار في PDFGenerator.java:
   FONT_PATH + "arial.ttf"
```

### مشكلة 2: DocumentException عند توليد PDF

```
السبب: مكتبة iText غير مضافة

الحل:
1. تأكد من إضافة itextpdf-5.5.13.3.jar في Libraries
2. Clean and Build المشروع (Shift+F11)
```

### مشكلة 3: اللغة لا تتغير

```
السبب: updateUILanguage() لا يتم استدعاؤها

الحل:
تأكد من وجود:
languageSelector.addActionListener(e -> changeLanguage());
```

### مشكلة 4: الاتجاه العربي (RTL) لا يعمل

```
الحل:
أضف في changeLanguage():
ComponentOrientation orientation = langManager.isRTL() ? 
    ComponentOrientation.RIGHT_TO_LEFT : 
    ComponentOrientation.LEFT_TO_RIGHT;
mainPanel.applyComponentOrientation(orientation);
```

---

## 📚 التطويرات المستقبلية الممكنة

### مرحلة قصيرة المدى:
- [ ] إضافة المزيد من اللغات (إسبانية، ألمانية، إلخ)
- [ ] تحسين تصميم PDF (إضافة رسومات، جداول متقدمة)
- [ ] إضافة إحصائيات رسومية (Charts)
- [ ] نظام الإشعارات في الوقت الفعلي

### مرحلة متوسطة المدى:
- [ ] تطبيق ويب بدلاً من Desktop
- [ ] تطبيق موبايل (Android/iOS)
- [ ] نظام مراسلة بين الطلاب والأساتذة
- [ ] رفع وتحميل الملفات والمحاضرات

### مرحلة طويلة المدى:
- [ ] الذكاء الاصطناعي للتنبؤ بأداء الطلاب
- [ ] تكامل مع أنظمة الدفع الإلكتروني
- [ ] نظام امتحانات إلكترونية
- [ ] البث المباشر للمحاضرات

---

## 📞 الدعم الفني

### للحصول على المساعدة:

1. ✅ راجع قسم "حل المشاكل الشائعة"
2. ✅ تحقق من رسائل الخطأ في Output window
3. ✅ تأكد من تشغيل MySQL في XAMPP
4. ✅ جرّب TestConnection.java للتحقق من قاعدة البيانات

---

## 🎓 الخلاصة

الآن لديك نظام إدارة جامعي متكامل مع:
- ✅ دعم 3 لغات بسلاسة
- ✅ توليد كشوف نقاط PDF احترافية
- ✅ بنية قابلة للتوسع والتطوير
- ✅ واجهة سهلة الاستخدام

**وقت الإعداد الكلي:** ~15-20 دقيقة

---

## 📄 الملفات المرفقة

1. ✅ Config.java - الإعدادات المركزية
2. ✅ LanguageManager.java - نظام اللغات
3. ✅ DatabaseManager.java - إدارة قاعدة البيانات
4. ✅ UniversityServer.java - الخادم
5. ✅ UniversityClientMultilingual.java - العميل
6. ✅ PDFGenerator.java - مولد PDF
7. ✅ sample_data.sql - بيانات تجريبية

---

**🎉 مبروك! نظامك جاهز للاستخدام والتطوير!**

---

*آخر تحديث: نوفمبر 2025*
*الإصدار: 2.0.0 - Multi-language Edition*
