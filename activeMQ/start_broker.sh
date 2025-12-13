#!/bin/bash
# ================================================
# سكريبت تشغيل ActiveMQ Broker للنظام الجامعي
# جامعة ابن خلدون - تيارت
# ================================================

# الألوان
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
MAGENTA='\033[0;35m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

# الدوال المساعدة
print_header() {
    clear
    echo -e "${CYAN}"
    echo "================================================"
    echo "   🚀  تشغيل ActiveMQ Broker للنظام الجامعي"
    echo "   📍  جامعة ابن خلدون - تيارت"
    echo "   📅  $(date)"
    echo "================================================"
    echo -e "${NC}"
}

print_success() {
    echo -e "${GREEN}✅  $1${NC}"
}

print_error() {
    echo -e "${RED}❌  $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠️   $1${NC}"
}

print_info() {
    echo -e "${BLUE}ℹ️   $1${NC}"
}

# التحقق من ActiveMQ
check_activemq() {
    echo -e "${CYAN}🔍  التحقق من تثبيت ActiveMQ...${NC}"
    
    # البحث عن ActiveMQ في المسارات الشائعة
    ACTIVEMQ_PATHS=(
        "/opt/apache-activemq-6.1.3"
        "/usr/local/apache-activemq-6.1.3"
        "$HOME/apache-activemq-6.1.3"
        "/c/apache-activemq-6.1.3"
    )
    
    for path in "${ACTIVEMQ_PATHS[@]}"; do
        if [ -f "$path/bin/activemq" ]; then
            ACTIVEMQ_HOME="$path"
            break
        fi
    done
    
    if [ -z "$ACTIVEMQ_HOME" ]; then
        print_error "لم يتم العثور على ActiveMQ"
        echo ""
        print_info "📋  خطوات التثبيت:"
        echo "    1. حمل ActiveMQ 6.1.3 من: https://activemq.apache.org/"
        echo "    2. فك الضغط: tar -xzf apache-activemq-6.1.3-bin.tar.gz"
        echo "    3. انقل للمسار: sudo mv apache-activemq-6.1.3 /opt/"
        echo "    4. أضف صلاحيات: sudo chmod +x /opt/apache-activemq-6.1.3/bin/activemq"
        echo ""
        return 1
    else
        print_success "تم العثور على ActiveMQ في: $ACTIVEMQ_HOME"
        export ACTIVEMQ_HOME
        return 0
    fi
}

# فحص حالة Broker
check_broker_status() {
    echo ""
    echo -e "${CYAN}📡  فحص حالة Broker...${NC}"
    
    # فحص المنفذ 61616
    if netstat -an 2>/dev/null | grep -q ":61616.*LISTEN"; then
        print_success "Broker يعمل على localhost:61616"
        echo "    🔗  يمكن الاتصال عبر: tcp://localhost:61616"
    else
        print_error "Broker غير نشط على المنفذ 61616"
    fi
    
    # فحص المنفذ 8161
    if netstat -an 2>/dev/null | grep -q ":8161.*LISTEN"; then
        print_success "واجهة الويب تعمل على http://localhost:8161"
    else
        print_warning "واجهة الويب غير نشطة على المنفذ 8161"
    fi
    
    # فحص عملية Java
    if pgrep -f "activemq" > /dev/null; then
        print_success "عملية ActiveMQ تعمل (PID: $(pgrep -f "activemq"))"
    fi
}

# تشغيل Broker
start_broker() {
    echo ""
    echo -e "${CYAN}🔧  جاري تشغيل ActiveMQ Broker...${NC}"
    
    # استخدام ملف الإعدادات المخصص إذا وجد
    CUSTOM_CONFIG="$(pwd)/activemq.xml"
    if [ -f "$CUSTOM_CONFIG" ]; then
        print_info "استخدام ملف الإعدادات المخصص: $CUSTOM_CONFIG"
        cp "$CUSTOM_CONFIG" "$ACTIVEMQ_HOME/conf/activemq-university.xml"
        "$ACTIVEMQ_HOME/bin/activemq" start xbean:"$ACTIVEMQ_HOME/conf/activemq-university.xml"
    else
        print_info "استخدام الإعدادات الافتراضية"
        "$ACTIVEMQ_HOME/bin/activemq" start
    fi
    
    # انتظار بدء التشغيل
    sleep 10
    check_broker_status
}

# إيقاف Broker
stop_broker() {
    echo ""
    echo -e "${CYAN}⏹️  جاري إيقاف Broker...${NC}"
    "$ACTIVEMQ_HOME/bin/activemq" stop
    sleep 5
    check_broker_status
}

# إعادة تشغيل Broker
restart_broker() {
    echo ""
    echo -e "${CYAN}🔄  جاري إعادة تشغيل Broker...${NC}"
    stop_broker
    start_broker
}

# عرض السجلات
show_logs() {
    echo ""
    echo -e "${CYAN}📝  عرض سجلات ActiveMQ...${NC}"
    
    LOG_FILE="$ACTIVEMQ_HOME/data/activemq.log"
    if [ -f "$LOG_FILE" ]; then
        print_info "الملف: $LOG_FILE"
        echo ""
        echo "================================================"
        tail -n 30 "$LOG_FILE"
        echo "================================================"
    else
        print_error "لم يتم العثور على ملف السجلات"
    fi
}

# تنظيف البيانات
clean_data() {
    echo ""
    echo -e "${RED}⚠️  ⚠️  ⚠️  تحذير: هذه العملية ستحذف جميع البيانات${NC}"
    echo ""
    read -p "هل أنت متأكد؟ اكتب 'نعم' للمواصلة: " confirm
    
    if [ "$confirm" != "نعم" ]; then
        print_error "تم الإلغاء"
        return
    fi
    
    echo ""
    echo -e "${CYAN}🧹  جاري تنظيف بيانات Broker...${NC}"
    
    if [ -d "$ACTIVEMQ_HOME/data/kahadb" ]; then
        rm -rf "$ACTIVEMQ_HOME/data/kahadb"
        print_success "تم حذف مجلد kahadb"
    fi
    
    if [ -f "$ACTIVEMQ_HOME/data/activemq.log" ]; then
        rm "$ACTIVEMQ_HOME/data/activemq.log"
        print_success "تم حذف ملف السجلات"
    fi
    
    print_info "للبدء من جديد، قم بإعادة تشغيل Broker"
}

# فتح واجهة الويب
open_web_console() {
    echo ""
    echo -e "${CYAN}🌐  فتح واجهة إدارة ActiveMQ...${NC}"
    
    # تحديد نظام التشغيل لفتح المتصفح
    case "$(uname -s)" in
        Linux*)     xdg-open "http://localhost:8161/admin" ;;
        Darwin*)    open "http://localhost:8161/admin" ;;
        CYGWIN*)    cygstart "http://localhost:8161/admin" ;;
        MINGW*)     start "http://localhost:8161/admin" ;;
        *)          print_info "افتح يدوياً: http://localhost:8161/admin" ;;
    esac
    
    echo ""
    print_info "معلومات الدخول:"
    echo "    👤  اسم المستخدم: admin"
    echo "    🔑  كلمة المرور: admin"
}

# عرض إحصائيات النظام
show_system_info() {
    echo ""
    echo -e "${CYAN}⚙️  إعدادات النظام:${NC}"
    echo "================================================"
    echo ""
    echo "📍  مسار ActiveMQ: $ACTIVEMQ_HOME"
    echo "🌐  رابط الإدارة: http://localhost:8161"
    echo "🔌  منفذ Broker: 61616"
    echo "🔌  منفذ إضافي: 61617"
    echo "👤  مستخدم Admin: admin"
    echo "🔑  كلمة مرور Admin: admin"
    echo ""
    echo -e "${YELLOW}📁  الوجهات المخصصة للنظام:${NC}"
    echo "    • UNIV.SYSTEM.ALERTS"
    echo "    • UNIV.ADMIN.NOTIFICATIONS"
    echo "    • UNIV.PROFESSOR.BROADCAST"
    echo "    • UNIV.ANNOUNCEMENTS.ALL"
    echo "    • UNIV.COURSE.*.ANNOUNCEMENTS"
    echo "    • UNIV.DIRECT.* (للرسائل المباشرة)"
    echo ""
    echo -e "${YELLOW}📊  إحصائيات الذاكرة:${NC}"
    free -h | awk 'NR==2{printf "    • الذاكرة: %s/%s (%.2f%%)\n", $3, $2, $3/$2*100}'
    echo ""
}

# القائمة الرئيسية
show_menu() {
    while true; do
        print_header
        check_broker_status
        echo ""
        echo -e "${MAGENTA}📋  قائمة التحكم في ActiveMQ Broker:${NC}"
        echo "================================================"
        echo ""
        echo "    1. ▶️   تشغيل Broker"
        echo "    2. ⏹️   إيقاف Broker"
        echo "    3. 🔄   إعادة تشغيل Broker"
        echo "    4. 📊   عرض حالة Broker"
        echo "    5. 🌐   فتح واجهة الإدارة"
        echo "    6. 📝   عرض السجلات"
        echo "    7. 📜   متابعة السجلات (tail -f)"
        echo "    8. 🧹   تنظيف بيانات Broker"
        echo "    9. ⚙️   عرض إعدادات النظام"
        echo "    10. 🐛  تشخيص المشاكل"
        echo "    0. 🚪  خروج"
        echo ""
        read -p "📝  اختر خياراً [0-10]: " choice
        
        case $choice in
            1) start_broker ;;
            2) stop_broker ;;
            3) restart_broker ;;
            4) check_broker_status ;;
            5) open_web_console ;;
            6) show_logs ;;
            7) tail -f "$ACTIVEMQ_HOME/data/activemq.log" 2>/dev/null || print_error "لا يمكن متابعة السجلات" ;;
            8) clean_data ;;
            9) show_system_info ;;
            10) diagnose_problems ;;
            0) 
                echo ""
                echo -e "${GREEN}شكراً لاستخدامك نظام الرسائل الجامعي${NC}"
                echo -e "${GREEN}جامعة ابن خلدون - تيارت${NC}"
                echo ""
                exit 0
                ;;
            *) 
                print_error "خيار غير صحيح، حاول مرة أخرى"
                sleep 2
                ;;
        esac
        
        echo ""
        read -p "↵ اضغط Enter للمتابعة..." dummy
    done
}

# تشخيص المشاكل
diagnose_problems() {
    echo ""
    echo -e "${CYAN}🐛  تشخيص المشاكل الشائعة:${NC}"
    echo "================================================"
    echo ""
    
    # 1. فحص Java
    if ! command -v java &> /dev/null; then
        print_error "Java غير مثبتة"
        echo "    الحل: sudo apt install openjdk-11-jdk (لـ Ubuntu/Debian)"
    else
        print_success "Java مثبتة: $(java -version 2>&1 | head -n 1)"
    fi
    
    # 2. فحص المنافذ
    echo ""
    echo -e "${YELLOW}🔌  فحص المنافذ:${NC}"
    for port in 61616 61617 8161; do
        if netstat -an 2>/dev/null | grep -q ":$port.*LISTEN"; then
            print_success "المنفذ $port مشغول"
        else
            print_error "المنفذ $port غير مشغول"
        fi
    done
    
    # 3. فحص الذاكرة
    echo ""
    echo -e "${YELLOW}💾  فحص الذاكرة:${NC}"
    free -h
    
    # 4. فحص أذونات الملفات
    echo ""
    echo -e "${YELLOW}🔐  فحص الأذونات:${NC}"
    if [ -x "$ACTIVEMQ_HOME/bin/activemq" ]; then
        print_success "لدى activemq صلاحيات التنفيذ"
    else
        print_error "لا يوجد صلاحيات تنفيذ لـ activemq"
        echo "    الحل: chmod +x $ACTIVEMQ_HOME/bin/activemq"
    fi
    
    # 5. نصائح استكشاف الأخطاء
    echo ""
    echo -e "${YELLOW}💡  نصائح استكشاف الأخطاء:${NC}"
    echo "    1. تحقق من سجلات ActiveMQ: tail -f $ACTIVEMQ_HOME/data/activemq.log"
    echo "    2. تحقق من ذاكرة Java: قد تحتاج لزيادة -Xmx في activemq"
    echo "    3. تأكد من عدم وجود تطبيق آخر يستخدم نفس المنافذ"
    echo "    4. جرب إعادة تشغيل النظام: sudo systemctl restart activemq"
    echo ""
}

# التنفيذ الرئيسي
main() {
    # التحقق من صلاحيات المستخدم
    if [ "$EUID" -eq 0 ]; then 
        print_warning "⚠️  يتم التشغيل كـ root، قد يسبب هذا مشاكل"
        read -p "هل تريد المتابعة؟ [y/N]: " -n 1 -r
        echo
        if [[ ! $REPLY =~ ^[Yy]$ ]]; then
            exit 1
        fi
    fi
    
    # التحقق من ActiveMQ
    if ! check_activemq; then
        echo ""
        read -p "هل تريد المتابعة بدون ActiveMQ؟ [y/N]: " -n 1 -r
        echo
        if [[ ! $REPLY =~ ^[Yy]$ ]]; then
            exit 1
        fi
    fi
    
    # عرض القائمة
    show_menu
}

# تشغيل البرنامج
main "$@"