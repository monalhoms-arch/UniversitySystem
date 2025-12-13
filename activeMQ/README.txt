============================================
دليل تشغيل ActiveMQ للنظام الجامعي
جامعة ابن خلدون - تيارت
============================================

📁 هيكل الملفات:
activeMQ/
├── activemq.xml          # ملف الإعدادات الرئيسي
├── start_broker.bat      # سكريبت التشغيل (Windows)
├── start_broker.sh       # سكريبت التشغيل (Linux/Mac)
└── README.txt           # هذا الملف

🚀 خطوات التشغيل:

1. تشغيل ActiveMQ Broker:
   ---------------------------------
   Windows:
     > cd C:\apache-activemq-6.1.3\bin
     > activemq start
   
   Linux/Mac:
     $ cd /opt/apache-activemq-6.1.3/bin
     $ ./activemq start

2. التحقق من التشغيل:
   - افتح المتصفح: http://localhost:8161
   - اسم المستخدم: admin
   - كلمة المرور: admin
   
3. إدارة الوجهات (Queues/Topics):
   - اذهب إلى: http://localhost:8161/admin/queues.jsp
   - أو: http://localhost:8161/admin/topics.jsp

4. مراقبة النظام:
   - الإحصائيات: http://localhost:8161/admin/statistics.jsp
   - المستهلكون: http://localhost:8161/admin/subscribers.jsp

⚙️ إعدادات النظام الجامعي:

1. Queues المخصصة:
   - UNIV.DIRECT.*          # الرسائل المباشرة
   - UNIV.PROFESSOR.*       # رسائل الأساتذة
   - UNIV.SYSTEM.*          # رسائل النظام

2. Topics المخصصة:
   - UNIV.COURSE.*.ANNOUNCEMENTS  # إعلانات المواد
   - UNIV.DEPARTMENT.*.NEWS       # أخبار الأقسام
   - UNIV.UNIVERSITY.ALERTS       # تنبيهات الجامعة

🔧 استكشاف الأخطاء وإصلاحها:

1. إذا لم يعمل Broker:
   - تحقق من منفذ 61616: netstat -an | findstr 61616
   - تحقق من السجلات: data/activemq.log

2. إذا فشل الاتصال من التطبيق:
   - تحقق من URL: يجب أن يكون tcp://localhost:61616
   - تحقق من أذونات الجدار الناري

3. لتنظيف Queues:
   - من الواجهة: اضغط على Delete للـ Queue المراد تنظيفه
   - أو من السطر: java -jar activemq-admin.jar purge [queue-name]

📊 نصائح الأداء:

1. لعدد كبير من المستخدمين:
   - زد memoryUsage في activemq.xml
   - استخدم موصلات متعددة

2. للرسائل المهمة:
   - استخدم DeliveryMode.PERSISTENT
   - استخدم المعاملات (Transactions)

3. للنسخ الاحتياطي:
   - احفظ مجلد data/kahadb بانتظام
   - استخدم أدوات النسخ الاحتياطي المضمنة

📞 الدعم:
- قسم الحوسبة: ext 1234
- البريد: support@univ-tiaret.dz
- وقت العمل: 8:00 - 16:00 (من الأحد إلى الخميس)

============================================
آخر تحديث: ديسمبر 2024
============================================