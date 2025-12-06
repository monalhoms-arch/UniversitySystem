# 🚀 دليل البدء السريع - نظام إدارة الجامعة

## ⚡ خطوات التشغيل السريع (5 دقائق)

### 1️⃣ تشغيل XAMPP
```
1. افتح XAMPP Control Panel
2. اضغط Start بجانب MySQL
3. انتظر حتى يتحول اللون إلى أخضر
```

### 2️⃣ إنشاء قاعدة البيانات
```
1. افتح المتصفح → http://localhost/phpmyadmin
2. اضغط "New" (جديد)
3. اسم قاعدة البيانات: university_db
4. Collation: utf8mb4_unicode_ci
5. اضغط "Create" (إنشاء)
```

### 3️⃣ استيراد البيانات
```
1. اختر قاعدة البيانات university_db
2. اضغط على تبويب "SQL"
3. الصق محتوى ملف sample_data.sql
4. اضغط "Go" (تنفيذ)
```

### 4️⃣ فتح المشروع في NetBeans
```
1. File → New Project
2. Java → Java Application
3. اسم المشروع: Un