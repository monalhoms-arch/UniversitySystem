#!/bin/bash
# سكريبت لبناء وتشغيل النظام الجامعي

echo "========================================="
echo "🚀 نظام الرسائل الجامعي - جامعة ابن خلدون"
echo "========================================="

# الألوان للواجهة
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# الدوال المساعدة
print_success() {
    echo -e "${GREEN}✅ $1${NC}"
}

print_error() {
    echo -e "${RED}❌ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠️  $1${NC}"
}

# التحقق من المتطلبات
check_requirements() {
    echo "🔍 التحقق من المتطلبات..."
    
    # التحقق من Java
    if ! command -v java &> /dev/null; then
        print_error "Java غير مثبتة!"
        exit 1
    fi
    print_success "Java مثبتة: $(java -version 2>&1 | head -n 1)"
    
    # التحقق من Maven
    if ! command -v mvn &> /dev/null; then
        print_error "Maven غير مثبت!"
        exit 1
    fi
    print_success "Maven مثبت: $(mvn -version 2>&1 | head -n 1)"
    
    # التحقق من ActiveMQ
    if [ ! -d "/c/apache-activemq-6.1.3" ]; then
        print_warning "ActiveMQ غير مثبت في المسار الافتراضي"
        print_warning "تأكد من تشغيل ActiveMQ يدوياً"
    else
        print_success "ActiveMQ موجود"
    fi
}

# بناء المشروع
build_project() {
    echo "🔨 جاري بناء المشروع..."
    
    if mvn clean compile; then
        print_success "تم البناء بنجاح"
    else
        print_error "فشل البناء"
        exit 1
    fi
}

# تشغيل الاختبارات
run_tests() {
    echo "🧪 جاري تشغيل الاختبارات..."
    
    if mvn test; then
        print_success "جميع الاختبارات نجحت"
    else
        print_warning "بعض الاختبارات فشلت"
    fi
}

# حزمة المشروع
package_project() {
    echo "📦 جاري حزمة المشروع..."
    
    if mvn package -DskipTests; then
        print_success "تم الحزمة بنجاح"
        JAR_FILE=$(find target -name "*.jar" | head -n 1)
        echo "📁 الملف الناتج: $JAR_FILE"
    else
        print_error "فشل الحزمة"
        exit 1
    fi
}

# تشغيل النظام
run_system() {
    echo "🚀 تشغيل النظام..."
    
    # تشغيل ActiveMQ (إذا كان مثبتاً)
    if [ -d "/c/apache-activemq-6.1.3" ]; then
        echo "🔧 تشغيل ActiveMQ..."
        start /c/apache-activemq-6.1.3/bin/activemq.bat
        
        # انتظار بدء ActiveMQ
        sleep 10
    fi
    
    # تشغيل التطبيق
    JAR_FILE=$(find target -name "*.jar" | head -n 1)
    if [ -f "$JAR_FILE" ]; then
        echo "🎮 تشغيل التطبيق الرئيسي..."
        java -cp "$JAR_FILE" com.univtiaret.messaging.MessagingDemo
    else
        print_error "لم يتم العثور على ملف JAR"
    fi
}

# القائمة الرئيسية
show_menu() {
    echo ""
    echo "📋 القائمة الرئيسية:"
    echo "   1. 🔨 بناء المشروع فقط"
    echo "   2. 🧪 تشغيل الاختبارات فقط"
    echo "   3. 📦 حزمة المشروع"
    echo "   4. 🚀 بناء وتشغيل كامل"
    echo "   5. 🛑 تشغيل Demo للنظام"
    echo "   6. 🧹 تنظيف المشروع"
    echo "   7. 🚪 خروج"
    echo ""
    read -p "اختر خياراً [1-7]: " choice
    
    case $choice in
        1) build_project ;;
        2) run_tests ;;
        3) package_project ;;
        4) 
            check_requirements
            build_project
            run_tests
            package_project
            run_system
            ;;
        5) 
            check_requirements
            run_system
            ;;
        6) mvn clean ;;
        7) exit 0 ;;
        *) 
            print_error "خيار غير صحيح"
            show_menu
            ;;
    esac
}

# التنفيذ الرئيسي
clear
echo "🎓 نظام إدارة الجامعة - الإصدار 2.0.0"
echo "📍 جامعة ابن خلدون - تيارت"
echo "📅 $(date)"
echo ""

check_requirements
show_menu

echo ""
echo "========================================="
echo "✨ تم الانتهاء بنجاح!"
echo "========================================="