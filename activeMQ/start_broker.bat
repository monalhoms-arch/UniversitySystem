@echo off
REM ================================================
REM سكريبت تشغيل ActiveMQ Broker للنظام الجامعي
REM جامعة ابن خلدون - تيارت
REM ================================================

title ActiveMQ Broker - جامعة ابن خلدون
color 0A
echo.

echo ================================================
echo   🚀  تشغيل ActiveMQ Broker للنظام الجامعي
echo   📍  جامعة ابن خلدون - تيارت
echo   📅  %date% %time%
echo ================================================
echo.

REM التحقق من تثبيت ActiveMQ
set ACTIVEMQ_HOME=C:\apache-activemq-6.1.3

if not exist "%ACTIVEMQ_HOME%\bin\activemq.bat" (
    echo ❌  لم يتم العثور على ActiveMQ في المسار: %ACTIVEMQ_HOME%
    echo.
    echo 📋  خطوات التثبيت:
    echo    1. حمل ActiveMQ 6.1.3 من: https://activemq.apache.org/
    echo    2. فك الضغط في C:\
    echo    3. تأكد من أن المسار هو: C:\apache-activemq-6.1.3
    echo.
    pause
    exit /b 1
)

echo ✅  تم العثور على ActiveMQ في: %ACTIVEMQ_HOME%
echo.

REM التحقق من تشغيل Broker
echo 🔍  التحقق من حالة Broker...
netstat -an | findstr ":61616" > nul
if %errorlevel% equ 0 (
    echo ⚠️  Broker يعمل بالفعل على المنفذ 61616
    echo.
    goto :MENU
) else (
    echo ✅  Broker غير نشط، يمكن البدء
    echo.
)

REM القائمة الرئيسية
:MENU
echo ================================================
echo 📋  قائمة التحكم في ActiveMQ Broker:
echo ================================================
echo.
echo    1. ▶️   تشغيل Broker
echo    2. ⏸️   إيقاف Broker مؤقتاً
echo    3. ⏹️   إيقاف Broker نهائياً
echo    4. 🔄   إعادة تشغيل Broker
echo    5. 📊   عرض حالة Broker
echo    6. 🌐   فتح واجهة الإدارة (Web Console)
echo    7. 📝   عرض سجلات Broker
echo    8. 🧹   تنظيف بيانات Broker
echo    9. ⚙️   عرض إعدادات النظام
echo    0. 🚪   خروج
echo.
set /p choice="📝  اختر خياراً [0-9]: "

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

echo ❌  خيار غير صحيح، حاول مرة أخرى
echo.
goto MENU

REM ================================================
REM تشغيل Broker
REM ================================================
:START_BROKER
echo.
echo 🔧  جاري تشغيل ActiveMQ Broker...
echo.

REM استخدام ملف الإعدادات المخصص
set ACTIVEMQ_CONFIG=%CD%\activemq.xml
if exist "%ACTIVEMQ_CONFIG%" (
    echo 📁  استخدام ملف الإعدادات المخصص: %ACTIVEMQ_CONFIG%
    copy "%ACTIVEMQ_CONFIG%" "%ACTIVEMQ_HOME%\conf\activemq-university.xml" > nul
    "%ACTIVEMQ_HOME%\bin\activemq" start xbean:"%ACTIVEMQ_HOME%\conf\activemq-university.xml"
) else (
    echo ℹ️   استخدام الإعدادات الافتراضية
    "%ACTIVEMQ_HOME%\bin\activemq" start
)

timeout /t 10 /nobreak > nul
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM إيقاف Broker مؤقتاً
REM ================================================
:PAUSE_BROKER
echo.
echo ⏸️  جاري إيقاف Broker مؤقتاً...
"%ACTIVEMQ_HOME%\bin\activemq" pause
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM إيقاف Broker نهائياً
REM ================================================
:STOP_BROKER
echo.
echo ⏹️  جاري إيقاف Broker...
"%ACTIVEMQ_HOME%\bin\activemq" stop
timeout /t 5 /nobreak > nul
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM إعادة تشغيل Broker
REM ================================================
:RESTART_BROKER
echo.
echo 🔄  جاري إعادة تشغيل Broker...
"%ACTIVEMQ_HOME%\bin\activemq" stop
timeout /t 3 /nobreak > nul
"%ACTIVEMQ_HOME%\bin\activemq" start
timeout /t 10 /nobreak > nul
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM عرض حالة Broker
REM ================================================
:STATUS_BROKER
echo.
echo 📊  حالة ActiveMQ Broker:
echo.
call :CHECK_STATUS
echo.
goto MENU

REM ================================================
REM فتح واجهة الإدارة
REM ================================================
:OPEN_CONSOLE
echo.
echo 🌐  فتح واجهة إدارة ActiveMQ...
start "" "http://localhost:8161/admin"
echo 📋  معلومات الدخول:
echo     👤  اسم المستخدم: admin
echo     🔑  كلمة المرور: admin
echo.
goto MENU

REM ================================================
REM عرض السجلات
REM ================================================
:VIEW_LOGS
echo.
echo 📝  عرض سجلات ActiveMQ:
echo.
if exist "%ACTIVEMQ_HOME%\data\activemq.log" (
    echo 📁  الملف: %ACTIVEMQ_HOME%\data\activemq.log
    echo.
    echo آخر 20 سطراً من السجل:
    echo ================================================
    tail -n 20 "%ACTIVEMQ_HOME%\data\activemq.log"
) else (
    echo ❌  لم يتم العثور على ملف السجلات
)
echo.
echo.
goto MENU

REM ================================================
REM تنظيف بيانات Broker
REM ================================================
:CLEAN_DATA
echo.
echo ⚠️  ⚠️  ⚠️  تحذير: هذه العملية ستحذف جميع البيانات
echo.
set /p confirm="هل أنت متأكد؟ اكتب 'نعم' للمواصلة: "
if not "%confirm%"=="نعم" (
    echo ❌  تم الإلغاء
    goto MENU
)

echo.
echo 🧹  جاري تنظيف بيانات Broker...
if exist "%ACTIVEMQ_HOME%\data\kahadb" (
    rmdir /s /q "%ACTIVEMQ_HOME%\data\kahadb"
    echo ✅  تم حذف مجلد kahadb
)
if exist "%ACTIVEMQ_HOME%\data\activemq.log" (
    del "%ACTIVEMQ_HOME%\data\activemq.log"
    echo ✅  تم حذف ملف السجلات
)
echo.
echo 📋  للبدء من جديد، قم بإعادة تشغيل Broker
echo.
goto MENU

REM ================================================
REM عرض إعدادات النظام
REM ================================================
:SYSTEM_INFO
echo.
echo ⚙️  إعدادات النظام:
echo ================================================
echo.
echo 📍  مسار ActiveMQ: %ACTIVEMQ_HOME%
echo 🌐  رابط الإدارة: http://localhost:8161
echo 🔌  منفذ Broker: 61616
echo 🔌  منفذ إضافي: 61617
echo 👤  مستخدم Admin: admin
echo 🔑  كلمة مرور Admin: admin
echo.
echo 📁  الوجهات المخصصة للنظام:
echo    • UNIV.SYSTEM.ALERTS
echo    • UNIV.ADMIN.NOTIFICATIONS
echo    • UNIV.PROFESSOR.BROADCAST
echo    • UNIV.ANNOUNCEMENTS.ALL
echo    • UNIV.COURSE.*.ANNOUNCEMENTS
echo.
goto MENU

REM ================================================
REM فحص حالة Broker
REM ================================================
:CHECK_STATUS
echo 📡  فحص منفذ 61616...
netstat -an | findstr ":61616" > nul
if %errorlevel% equ 0 (
    echo ✅  Broker يعمل على localhost:61616
    echo 🔗  يمكن الاتصال عبر: tcp://localhost:61616
) else (
    echo ❌  Broker غير نشط
)
echo.
echo 📡  فحص منفذ 8161 (الواجهة)...
netstat -an | findstr ":8161" > nul
if %errorlevel% equ 0 (
    echo ✅  واجهة الويب تعمل على http://localhost:8161
) else (
    echo ❌  واجهة الويب غير نشطة
)
goto :EOF

REM ================================================
REM الخروج
REM ================================================
:EXIT
echo.
echo شكراً لاستخدامك نظام الرسائل الجامعي
echo جامعة ابن خلدون - تيارت
echo.
pause
exit /b 0