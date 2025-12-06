# 🎓 نظام إدارة الجامعة - University Management System

<div align="center">

![Version](https://img.shields.io/badge/version-2.0.0-blue.svg)
![Java](https://img.shields.io/badge/Java-11+-orange.svg)
![License](https://img.shields.io/badge/license-MIT-green.svg)
![Languages](https://img.shields.io/badge/languages-3-red.svg)

**نظام إدارة جامعي شامل متعدد اللغات مع إمكانية توليد تقارير PDF**

[العربية](#ar) • [Français](#fr) • [English](#en)

</div>

---

## <a id="ar"></a>🇩🇿 النسخة العربية

### 📖 نظرة عامة

نظام إدارة جامعي متكامل يدعم **ثلاث لغات** (العربية، الفرنسية، الإنجليزية) مبني بمعمارية **Client-Server** باستخدام Java. يوفر النظام إدارة شاملة للطلاب، الأساتذة، المواد الدراسية، الدرجات، والحضور مع إمكانية **توليد كشوف النقاط بصيغة PDF**.

### ✨ الميزات الرئيسية

#### 🌍 دعم اللغات المتعددة
- ✅ **العربية** - مع دعم RTL كامل
- ✅ **الفرنسية** - واجهة فرنسية كاملة
- ✅ **الإنجليزية** - واجهة إنجليزية كاملة
- ✅ تبديل فوري بين اللغات دون إعادة تشغيل

#### 📄 توليد التقارير PDF
- كشوف النقاط الرسمية
- دعم الخط العربي
- تصميم احترافي متعدد اللغات
- معلومات شاملة (الدرجات، المعدل، الساعات)

#### 👥 إدارة المستخدمين
- **الطلاب**: عرض الدرجات، الجدول، المواد، الحضور
- **الأساتذة**: إدارة الدرجات، تسجيل الحضور، عرض الطلاب
- **الإدارة**: إدارة كاملة للنظام

#### 🔐 الأمان
- نظام مصادقة آمن
- تشفير كلمات المرور (SHA-256)
- إدارة الجلسات
- صلاحيات حسب الدور

### 🛠️ التقنيات المستخدمة

```
💻 لغة البرمجة: Java 11+
🗄️ قاعدة البيانات: MySQL 8.0
🎨 الواجهة الرسومية: Java Swing
📄 توليد PDF: iText 5.5.13
🌐 الاتصال: Java Sockets
```

### 📦 المتطلبات

- **JDK 11** أو أحدث
- **MySQL 8.0** (XAMPP موصى به)
- **NetBeans IDE** أو أي IDE Java
- **مكتبات**:
  - MySQL Connector/J 8.0+
  - iText PDF 5.5.13

### 🚀 التثبيت السريع

```bash
# 1. استنساخ المشروع
git clone https://github.com/yourusername/university-system.git

# 2. استيراد قاعدة البيانات
mysql -u root -p < database/schema_with_data.sql

# 3. تحديث إعدادات الاتصال في Config.java
DB_HOST = "localhost"
DB_USER = "root"
DB_PASSWORD = ""

# 4. إضافة المكتبات في NetBeans
Libraries → Add JAR → mysql-connector & itextpdf

# 5. تشغيل الخادم
Run UniversityServer.java

# 6. تشغيل العميل
Run UniversityClientMultilingual.java
```

### 👤 بيانات تسجيل الدخول التجريبية

| الدور | اسم المستخدم | كلمة المرور |
|------|--------------|-------------|
| طالب | student001 | student123 |
| أستاذ | prof_ahmed | prof123 |
| مدير | admin | admin123 |

### 📂 هيكل المشروع

```
UniversitySystem/
├── src/com/university/
│   ├── config/          # الإعدادات
│   ├── i18n/            # نظام اللغات
│   ├── server/          # الخادم
│   ├── client/          # العميل
│   ├── models/          # نماذج البيانات
│   └── utils/           # الأدوات المساعدة
├── lib/                 # المكتبات
├── database/            # قاعدة البيانات
└── fonts/               # الخطوط للـ PDF
```

### 📸 لقطات الشاشة

```
[شاشة تسجيل الدخول - Login Screen]
[لوحة الطالب - Student Dashboard]
[كشف النقاط PDF - PDF Transcript]
```

### 🔧 التطوير

#### إضافة لغة جديدة:

```java
// في LanguageManager.java
private void loadSpanishTranslations() {
    Map<String, String> es = new HashMap<>();
    es.put("app.name", "Sistema de Gestión Universitaria");
    // أضف الترجمات...
    translations.put("es", es);
}
```

#### تخصيص PDF:

```java
// في PDFGenerator.java
// غيّر الألوان، الخطوط، التصميم
BaseColor headerColor = new BaseColor(41, 128, 185);
Font titleFont = new Font(arabicFont, 24, Font.BOLD);
```

### 📚 التوثيق

- [دليل الإعداد الكامل](docs/setup-guide.md)
- [دليل المستخدم](docs/user-guide.md)
- [دليل المطور](docs/developer-guide.md)
- [API Documentation](docs/api-docs.md)

### 🤝 المساهمة

نرحب بمساهماتكم! يرجى:
1. Fork المشروع
2. إنشاء branch جديد (`git checkout -b feature/AmazingFeature`)
3. Commit التغييرات (`git commit -m 'Add AmazingFeature'`)
4. Push للـ branch (`git push origin feature/AmazingFeature`)
5. فتح Pull Request

### 📝 الترخيص

هذا المشروع مرخص تحت **MIT License** - انظر ملف [LICENSE](LICENSE) للتفاصيل.

### 👨‍💻 المطور

**فريق تطوير نظام إدارة الجامعة**
- GitHub: [@yourusername](https://github.com/yourusername)
- Email: dev@university-system.dz

### 🙏 شكر وتقدير

- مجتمع Java
- مكتبة iText
- مجتمع المطورين الجزائريين

---

## <a id="fr"></a>🇫🇷 Version Française

### 📖 Aperçu

Système de gestion universitaire complet supportant **trois langues** (arabe, français, anglais) construit avec une architecture **Client-Serveur** en Java. Le système offre une gestion complète des étudiants, professeurs, cours, notes et présence avec la possibilité de **générer des relevés de notes en PDF**.

### ✨ Fonctionnalités Principales

- 🌍 **Support multilingue** (AR/FR/EN)
- 📄 **Génération de PDF** professionnels
- 👥 **Gestion des utilisateurs** (Étudiants/Professeurs/Admin)
- 🔐 **Sécurité avancée**
- 📊 **Rapports détaillés**

### 🚀 Installation Rapide

```bash
# 1. Cloner le projet
git clone https://github.com/yourusername/university-system.git

# 2. Importer la base de données
mysql -u root -p < database/schema_with_data.sql

# 3. Configurer dans Config.java
DB_HOST = "localhost"
DB_USER = "root"
DB_PASSWORD = ""

# 4. Exécuter le serveur
Run UniversityServer.java

# 5. Exécuter le client
Run UniversityClientMultilingual.java
```

### 👤 Identifiants de Test

| Rôle | Nom d'utilisateur | Mot de passe |
|------|-------------------|--------------|
| Étudiant | student001 | student123 |
| Professeur | prof_ahmed | prof123 |
| Admin | admin | admin123 |

---

## <a id="en"></a>🇬🇧 English Version

### 📖 Overview

Comprehensive university management system supporting **three languages** (Arabic, French, English) built with **Client-Server** architecture using Java. The system provides complete management of students, professors, courses, grades, and attendance with the ability to **generate PDF transcripts**.

### ✨ Key Features

- 🌍 **Multilingual Support** (AR/FR/EN)
- 📄 **Professional PDF Generation**
- 👥 **User Management** (Students/Professors/Admin)
- 🔐 **Advanced Security**
- 📊 **Detailed Reports**

### 🚀 Quick Setup

```bash
# 1. Clone the project
git clone https://github.com/yourusername/university-system.git

# 2. Import database
mysql -u root -p < database/schema_with_data.sql

# 3. Configure in Config.java
DB_HOST = "localhost"
DB_USER = "root"
DB_PASSWORD = ""

# 4. Run server
Run UniversityServer.java

# 5. Run client
Run UniversityClientMultilingual.java
```

### 👤 Test Credentials

| Role | Username | Password |
|------|----------|----------|
| Student | student001 | student123 |
| Professor | prof_ahmed | prof123 |
| Admin | admin | admin123 |

---

## 🌟 المميزات التقنية / Technical Highlights

### Architecture
```
Client Layer (Swing GUI)
    ↕️
Network Layer (Socket Communication)
    ↕️
Server Layer (Business Logic)
    ↕️
Data Layer (MySQL Database)
```

### Security Features
- ✅ Password encryption (SHA-256)
- ✅ Role-based access control
- ✅ Session management
- ✅ SQL injection prevention

### Performance
- ⚡ Multi-threaded server
- ⚡ Connection pooling
- ⚡ Efficient database queries
- ⚡ Lazy loading

---

## 📊 الإحصائيات / Statistics

```
📁 Total Files: 15+
💻 Lines of Code: 5000+
🌍 Languages Supported: 3
📄 PDF Templates: Customizable
👥 User Roles: 3
📚 Database Tables: 9
```

---

## 🎯 خريطة الطريق / Roadmap

### Version 2.1 (قريباً / Soon)
- [ ] Web interface
- [ ] Mobile app (Android/iOS)
- [ ] Advanced analytics
- [ ] Email notifications

### Version 3.0 (مستقبلاً / Future)
- [ ] AI-powered insights
- [ ] Video conferencing
- [ ] E-learning integration
- [ ] Payment gateway

---

## 📞 الدعم / Support

### للإبلاغ عن مشكلة / Report an Issue
https://github.com/yourusername/university-system/issues

### للأسئلة / Questions
- Discord: [Join Server](#)
- Email: support@university-system.dz

---

## ⭐ إذا أعجبك المشروع / Star this Project

إذا وجدت هذا المشروع مفيداً، يرجى إعطائه نجمة ⭐

If you find this project useful, please give it a star ⭐

---

<div align="center">

**صُنع بـ ❤️ في الجزائر / Made with ❤️ in Algeria**

[الموقع](#) • [التوثيق](#) • [API](#) • [الدعم](#)

</div>
