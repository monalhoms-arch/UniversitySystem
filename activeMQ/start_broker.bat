@echo off
chcp 65001 > nul
REM ================================================
REM ActiveMQ Broker Startup Script for University System
REM Ibn Khaldoun University - Tiaret
REM ================================================

title ActiveMQ Broker - University System
color 0A
echo.

echo ================================================
echo   🚀  Starting ActiveMQ Broker for University System
echo   📍  Ibn Khaldoun University - Tiaret
echo   📅  %date% %time%
echo ================================================
echo.

REM Check if ActiveMQ is installed
set ACTIVEMQ_HOME=C:\apache-activemq-6.1.3

if not exist "%ACTIVEMQ_HOME%\bin\activemq.bat" (
    echo ❌  ActiveMQ not found at: %ACTIVEMQ_HOME%
    echo.
    echo 📋  Installation Steps:
    echo    1. Download ActiveMQ 6.1.3 from: https://activemq.apache.org/
    echo    2. Extract to C:\
    echo    3. Make sure path is: C:\apache-activemq-6.1.3
    echo.
    pause
    exit /b 1
)

echo ✅  Found ActiveMQ at: %ACTIVEMQ_HOME%
echo.

REM Check if Broker is already running
echo 🔍  Checking Broker status...
netstat -an | findstr ":61616" > nul
if %errorlevel% equ 0 (
    echo ⚠️  Broker already running on port 61616
    echo.
    goto :MENU
) else (
    echo ✅  Broker is not active, ready to start
    echo.
)

REM Main Menu
:MENU
echo ================================================
echo 📋  ActiveMQ Broker Control Menu:
echo ================================================
echo.
echo    1. ▶️   Start Broker
echo    2. ⏸️   Pause Broker
echo    3. ⏹️   Stop Broker
echo    4. 🔄   Restart Broker
echo    5. 📊   Show Broker Status
echo    6. 🌐   Open Web Console
echo    7. 📝   View Logs
echo    8. 🧹   Clean Broker Data
echo    9. ⚙️   Show System Info
echo    0. 🚪   Exit
echo.
set /p choice="📝  Choose option [0-9]: "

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

echo ❌  Invalid option, try again
echo.
goto MENU

REM ================================================
REM Start Broker
REM ================================================
:START_BROKER
echo.
echo 🔧  Starting ActiveMQ Broker...
echo.

REM Use custom configuration file
set ACTIVEMQ_CONFIG=%CD%\activemq.xml
if exist "%ACTIVEMQ_CONFIG%" (
    echo 📁  Using custom configuration: %ACTIVEMQ_CONFIG%
    copy "%ACTIVEMQ_CONFIG%" "%ACTIVEMQ_HOME%\conf\activemq-university.xml" > nul
    "%ACTIVEMQ_HOME%\bin\activemq" start xbean:"%ACTIVEMQ_HOME%\conf\activemq-university.xml"
) else (
    echo ℹ️   Using default configuration
    "%ACTIVEMQ_HOME%\bin\activemq" start
)

timeout /t 10 /nobreak > nul
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM Pause Broker
REM ================================================
:PAUSE_BROKER
echo.
echo ⏸️  Pausing Broker...
"%ACTIVEMQ_HOME%\bin\activemq" pause
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM Stop Broker
REM ================================================
:STOP_BROKER
echo.
echo ⏹️  Stopping Broker...
"%ACTIVEMQ_HOME%\bin\activemq" stop
timeout /t 5 /nobreak > nul
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM Restart Broker
REM ================================================
:RESTART_BROKER
echo.
echo 🔄  Restarting Broker...
"%ACTIVEMQ_HOME%\bin\activemq" stop
timeout /t 3 /nobreak > nul
"%ACTIVEMQ_HOME%\bin\activemq" start
timeout /t 10 /nobreak > nul
echo.
call :CHECK_STATUS
goto MENU

REM ================================================
REM Show Broker Status
REM ================================================
:STATUS_BROKER
echo.
echo 📊  ActiveMQ Broker Status:
echo.
call :CHECK_STATUS
echo.
goto MENU

REM ================================================
REM Open Web Console
REM ================================================
:OPEN_CONSOLE
echo.
echo 🌐  Opening ActiveMQ Management Console...
start "" "http://localhost:8161/admin"
echo 📋  Login Information:
echo     👤  Username: admin
echo     🔑  Password: admin
echo.
goto MENU

REM ================================================
REM View Logs
REM ================================================
:VIEW_LOGS
echo.
echo 📝  Viewing ActiveMQ Logs:
echo.
if exist "%ACTIVEMQ_HOME%\data\activemq.log" (
    echo 📁  File: %ACTIVEMQ_HOME%\data\activemq.log
    echo.
    echo Last 20 lines of log:
    echo ================================================
    powershell -Command "Get-Content '%ACTIVEMQ_HOME%\data\activemq.log' -Tail 20"
) else (
    echo ❌  Log file not found
)
echo.
echo.
goto MENU

REM ================================================
REM Clean Broker Data
REM ================================================
:CLEAN_DATA
echo.
echo ⚠️  ⚠️  ⚠️  WARNING: This will delete all broker data
echo.
set /p confirm="Are you sure? Type 'yes' to continue: "
if not "%confirm%"=="yes" (
    echo ❌  Operation cancelled
    goto MENU
)

echo.
echo 🧹  Cleaning Broker data...
if exist "%ACTIVEMQ_HOME%\data\kahadb" (
    rmdir /s /q "%ACTIVEMQ_HOME%\data\kahadb"
    echo ✅  Deleted kahadb folder
)
if exist "%ACTIVEMQ_HOME%\data\activemq.log" (
    del "%ACTIVEMQ_HOME%\data\activemq.log"
    echo ✅  Deleted log file
)
echo.
echo 📋  Restart Broker to start fresh
echo.
goto MENU

REM ================================================
REM Show System Information
REM ================================================
:SYSTEM_INFO
echo.
echo ⚙️  System Information:
echo ================================================
echo.
echo 📍  ActiveMQ Path: %ACTIVEMQ_HOME%
echo 🌐  Management URL: http://localhost:8161
echo 🔌  Broker Port: 61616
echo 🔌  Additional Port: 61617
echo 👤  Admin User: admin
echo 🔑  Admin Password: admin
echo.
echo 📁  Custom Destinations for University System:
echo    • UNIV.SYSTEM.ALERTS
echo    • UNIV.ADMIN.NOTIFICATIONS
echo    • UNIV.PROFESSOR.BROADCAST
echo    • UNIV.ANNOUNCEMENTS.ALL
echo    • UNIV.COURSE.*.ANNOUNCEMENTS
echo.
goto MENU

REM ================================================
REM Check Broker Status
REM ================================================
:CHECK_STATUS
echo 📡  Checking port 61616...
netstat -an | findstr ":61616" > nul
if %errorlevel% equ 0 (
    echo ✅  Broker running on localhost:61616
    echo 🔗  Connect using: tcp://localhost:61616
) else (
    echo ❌  Broker not active
)
echo.
echo 📡  Checking port 8161 (Web Console)...
netstat -an | findstr ":8161" > nul
if %errorlevel% equ 0 (
    echo ✅  Web Console running on http://localhost:8161
) else (
    echo ❌  Web Console not active
)
goto :EOF

REM ================================================
REM Exit
REM ================================================
:EXIT
echo.
echo Thank you for using University Messaging System
echo Ibn Khaldoun University - Tiaret
echo.
pause
exit /b 0