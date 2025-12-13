@echo off
chcp 65001 > nul
title ActiveMQ Broker - جامعة ابن خلدون
color 0A
echo.

echo ================================================
echo   تشغيل ActiveMQ Broker للنظام الجامعي
echo   جامعة ابن خلدون - تيارت
echo   %date% %time%
echo ================================================
echo.

set ACTIVEMQ_HOME=C:\apache-activemq-6.1.3

if not exist "%ACTIVEMQ_HOME%\bin\activemq.bat" (
    echo ❌ لم يتم العثور على ActiveMQ في: %ACTIVEMQ_HOME%
    echo.
    echo خطوات التثبيت:
    echo   1. حمل ActiveMQ 6.1.3
    echo   2. فك الضغط في C:\
    echo   3. تأكد من المسار: C:\apache-activemq-6.1.3
    echo.
    pause
    exit /b 1
)

echo ✅ تم العثور على ActiveMQ في: %ACTIVEMQ_HOME%
echo.

:MENU
echo ================================================
echo قائمة التحكم في ActiveMQ Broker:
echo ================================================
echo.
echo    1. ▶️  تشغيل Broker
echo    2. ⏸️  إيقاف Broker مؤقتاً
echo    3. ⏹️  إيقاف Broker نهائياً
echo    4. 🔄  إعادة تشغيل Broker
echo    5. 📊  عرض حالة Broker
echo    6. 🌐  فتح واجهة الإدارة (Web Console)
echo    7. 📝  عرض سجلات Broker
echo    8. 🧹  تنظيف بيانات Broker
echo    9. ⚙️  عرض إعدادات النظام
echo    0. 🚪  خروج
echo.
set /p choice="اختر خياراً [0-9]: "

if "%choice%"=="1" goto START_BROKER
if "%choice%"=="2" goto PAUSE_BROKER
if "%choice%"=="3" goto STOP_BROKER
if "%choice%"=="4" goto RESTART_BROKER
if "%choice%"=="5" goto STATUS_BROKER
if "%choice%"=="6" goto OPEN_CONSOLE
if "%choice%"=="7" goto VIEW_LOGS
if "%choice%"=="8" goto CLEAN_DATA
if "%choice%"=="9" goto SYSTEM_INFO
if "%choice%"=="0" goto EXIT

echo ❌ خيار غير صحيح
goto MENU

:START_BROKER
echo.
echo 🔧 جاري تشغيل ActiveMQ Broker...
echo.
"%ACTIVEMQ_HOME%\bin\activemq" start
timeout /t 5 /nobreak > nul
echo.
goto CHECK_STATUS

:PAUSE_BROKER
echo.
echo ⏸️ جاري إيقاف Broker مؤقتاً...
"%ACTIVEMQ_HOME%\bin\activemq" pause
echo.
goto CHECK_STATUS

:STOP_BROKER
echo.
echo ⏹️ جاري إيقاف Broker...
"%ACTIVEMQ_HOME%\bin\activemq" stop
timeout /t 3 /nobreak > nul
echo.
goto CHECK_STATUS

:RESTART_BROKER
echo.
echo 🔄 جاري إعادة تشغيل Broker...
"%ACTIVEMQ_HOME%\bin\activemq" stop
timeout /t 3 /nobreak > nul
"%ACTIVEMQ_HOME%\bin\activemq" start
timeout /t 5 /nobreak > nul
echo.
goto CHECK_STATUS

:STATUS_BROKER
echo.
echo 📊 حالة ActiveMQ Broker:
echo.
goto CHECK_STATUS

:OPEN_CONSOLE
echo.
echo 🌐 فتح واجهة إدارة ActiveMQ...
start "" "http://localhost:8161/admin"
echo معلومات الدخول:
echo    المستخدم: admin
echo    كلمة المرور: admin
echo.
goto MENU

:VIEW_LOGS
echo.
echo 📝 عرض سجلات ActiveMQ:
echo.
if exist "%ACTIVEMQ_HOME%\data\activemq.log" (
    echo آخر 10 أسطر من السجل:
    echo ================================================
    powershell -Command "Get-Content '%ACTIVEMQ_HOME%\data\activemq.log' -Tail 10"
) else (
    echo ❌ لم يتم العثور على ملف السجلات
)
echo.
goto MENU

:CLEAN_DATA
echo.
echo ⚠️ تحذير: هذه العملية ستحذف جميع البيانات
echo.
set /p confirm="هل أنت متأكد؟ اكتب 'نعم' للمواصلة: "
if not "%confirm%"=="نعم" (
    echo ❌ تم الإلغاء
    goto MENU
)
echo.
echo 🧹 جاري تنظيف بيانات Broker...
if exist "%ACTIVEMQ_HOME%\data\kahadb" (
    rmdir /s /q "%ACTIVEMQ_HOME%\data\kahadb"
    echo ✅ تم حذف مجلد kahadb
)
if exist "%ACTIVEMQ_HOME%\data\activemq.log" (
    del "%ACTIVEMQ_HOME%\data\activemq.log"
    echo ✅ تم حذف ملف السجلات
)
echo.
echo 📋 للبدء من جديد، قم بإعادة تشغيل Broker
echo.
goto MENU

:SYSTEM_INFO
echo.
echo ⚙️ إعدادات النظام:
echo ================================================
echo.
echo مسار ActiveMQ: %ACTIVEMQ_HOME%
echo رابط الإدارة: http://localhost:8161
echo منفذ Broker: 61616
echo منفذ إضافي: 61617
echo مستخدم Admin: admin
echo كلمة مرور Admin: admin
echo.
echo الوجهات المخصصة للنظام:
echo   • UNIV.SYSTEM.ALERTS
echo   • UNIV.ADMIN.NOTIFICATIONS
echo   • UNIV.PROFESSOR.BROADCAST
echo   • UNIV.ANNOUNCEMENTS.ALL
echo   • UNIV.COURSE.*.ANNOUNCEMENTS
echo.
goto MENU

:CHECK_STATUS
echo 📡 فحص منفذ 61616...
netstat -an | findstr ":61616" > nul
if %errorlevel% equ 0 (
    echo ✅ Broker يعمل على localhost:61616
    echo 🔗 يمكن الاتصال عبر: tcp://localhost:61616
) else (
    echo ❌ Broker غير نشط
)
echo.
echo 📡 فحص منفذ 8161 (الواجهة)...
netstat -an | findstr ":8161" > nul
if %errorlevel% equ 0 (
    echo ✅ واجهة الويب تعمل على http://localhost:8161
) else (
    echo ❌ واجهة الويب غير نشطة
)
goto MENU

:EXIT
echo.
echo شكراً لاستخدامك نظام الرسائل الجامعي
echo جامعة ابن خلدون - تيارت
echo.
pause
exit /b 0