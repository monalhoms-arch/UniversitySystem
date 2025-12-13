package com.university.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * مدير اللغات المتقدم - يدعم العربية والفرنسية والإنجليزية
 * إصدار محسّن مع جميع النصوص الجديدة لنظام الرسائل
 */
public class LanguageManager {

    private static volatile LanguageManager instance;
    private Language currentLanguage;
    private final Map<String, Map<String, String>> translations;
    private final List<Translatable> translatableComponents;
    private final ResourceBundle.Control utf8Control;

    public enum Language {
        ARABIC("ar", "العربية", true, new Locale("ar")),
        FRENCH("fr", "Français", false, Locale.FRENCH),
        ENGLISH("en", "English", false, Locale.ENGLISH);

        private final String code;
        private final String name;
        private final boolean rtl;
        private final Locale locale;

        Language(String code, String name, boolean rtl, Locale locale) {
            this.code = code;
            this.name = name;
            this.rtl = rtl;
            this.locale = locale;
        }

        public String getCode() {
            return code;
        }

        public String getName() {
            return name;
        }

        public boolean isRTL() {
            return rtl;
        }

        public Locale getLocale() {
            return locale;
        }
    }

    public interface Translatable {
        void updateText(LanguageManager languageManager);
    }

    private LanguageManager() {
        this.currentLanguage = Language.ARABIC;
        this.translations = new ConcurrentHashMap<>();
        this.translatableComponents = new CopyOnWriteArrayList<>();
        this.utf8Control = new UTF8Control();

        loadAllTranslations();
    }

    public static LanguageManager getInstance() {
        if (instance == null) {
            synchronized (LanguageManager.class) {
                if (instance == null) {
                    instance = new LanguageManager();
                }
            }
        }
        return instance;
    }

    public void registerComponent(Translatable component) {
        if (component != null && !translatableComponents.contains(component)) {
            translatableComponents.add(component);
        }
    }

    public void unregisterComponent(Translatable component) {
        if (component != null) {
            translatableComponents.remove(component);
        }
    }

    public void unregisterAllComponents() {
        translatableComponents.clear();
    }

    private void loadAllTranslations() {
        try {
            loadArabicTranslations();
            loadFrenchTranslations();
            loadEnglishTranslations();
            loadExternalTranslations();
            System.out.println("✓ تم تحميل جميع الترجمات بنجاح");
        } catch (Exception e) {
            System.err.println("⚠ خطأ في تحميل الترجمات: " + e.getMessage());
        }
    }

    private void loadExternalTranslations() {
        for (Language lang : Language.values()) {
            try {
                String bundleName = "messages_" + lang.getCode();
                ResourceBundle bundle = ResourceBundle.getBundle(bundleName, lang.getLocale(), utf8Control);

                Map<String, String> externalTranslations = new HashMap<>();
                Enumeration<String> keys = bundle.getKeys();
                while (keys.hasMoreElements()) {
                    String key = keys.nextElement();
                    externalTranslations.put(key, bundle.getString(key));
                }

                Map<String, String> existing = translations.get(lang.getCode());
                if (existing != null) {
                    existing.putAll(externalTranslations);
                } else {
                    translations.put(lang.getCode(), externalTranslations);
                }

            } catch (MissingResourceException e) {
                // تجاهل - الملفات الخارجية اختيارية
            } catch (Exception e) {
                System.err.println("⚠ خطأ في تحميل الترجمات الخارجية للغة " + lang.getName() + ": " + e.getMessage());
            }
        }
    }

    private void loadArabicTranslations() {
        Map<String, String> ar = new HashMap<>();

        // العناوين الرئيسية
        ar.put("app.name", "نظام إدارة الجامعة");
        ar.put("app.welcome", "مرحباً بك");
        ar.put("app.logout", "تسجيل الخروج");
        ar.put("app.cancel", "إلغاء");

        // تسجيل الدخول
        ar.put("login.title", "تسجيل الدخول");
        ar.put("login.username", "اسم المستخدم");
        ar.put("login.password", "كلمة المرور");
        ar.put("login.button", "دخول");
        ar.put("login.success", "تم تسجيل الدخول بنجاح");
        ar.put("login.failed", "اسم المستخدم أو كلمة المرور غير صحيحة");
        ar.put("login.empty", "الرجاء إدخال اسم المستخدم وكلمة المرور");
        ar.put("login.connecting", "جاري الاتصال...");

        // القوائم
        ar.put("menu.home", "الرئيسية");
        ar.put("menu.courses", "المواد الدراسية");
        ar.put("menu.schedule", "الجدول الدراسي");
        ar.put("menu.grades", "الدرجات");
        ar.put("menu.attendance", "الحضور");
        ar.put("menu.profile", "الملف الشخصي");
        ar.put("menu.students", "الطلاب");
        ar.put("menu.professors", "الأساتذة");
        ar.put("menu.reports", "التقارير");
        ar.put("menu.messages", "الرسائل");
        ar.put("menu.teachers", "الأساتذة");
        ar.put("menu.announcements", "الإعلانات");
        ar.put("menu.conversations", "المحادثات");

        // الرسائل
        ar.put("messages.inbox", "الوارد");
        ar.put("messages.sent", "المرسلة");
        ar.put("messages.new", "رسالة جديدة");
        ar.put("messages.refresh", "تحديث");
        ar.put("messages.sender", "المرسل");
        ar.put("messages.subject", "الموضوع");
        ar.put("messages.date", "التاريخ");
        ar.put("messages.content", "المحتوى");
        ar.put("messages.to", "إلى");
        ar.put("messages.send", "إرسال");
        ar.put("messages.recipient", "المستقبل");
        ar.put("messages.empty_fields", "يرجى تعبئة جميع الحقول");
        ar.put("messages.announcements", "الإعلانات");
        ar.put("messages.conversations", "المحادثات");
        ar.put("messages.status", "الحالة");
        ar.put("messages.announcements_count", "عدد الإعلانات");
        ar.put("messages.conversations_count", "عدد المحادثات");
        ar.put("messages.read_status.read", "مقروء");
        ar.put("messages.read_status.unread", "غير مقروء");
        ar.put("messages.details", "تفاصيل الرسالة");
        ar.put("messages.message_details", "تفاصيل الرسالة");
        ar.put("messages.message_info", "معلومات الرسالة");
        ar.put("messages.message_content", "محتوى الرسالة");

        // بطاقات المعلومات
        ar.put("info.enrolled_courses", "المواد المسجلة");
        ar.put("info.gpa", "المعدل التراكمي");
        ar.put("info.attendance_rate", "نسبة الحضور");
        ar.put("info.credits", "الساعات المعتمدة");
        ar.put("info.total_students", "إجمالي الطلاب");
        ar.put("info.upcoming_exams", "الامتحانات القادمة");
        ar.put("info.pending_assignments", "الواجبات المعلقة");
        ar.put("info.courses_teaching", "المواد المدرسة");
        ar.put("info.row", "الصف");
        ar.put("info.column", "العمود");
        ar.put("info.value", "القيمة");

        // الطالب
        ar.put("student.dashboard", "لوحة تحكم الطالب");
        ar.put("student.info", "معلومات الطالب");
        ar.put("student.name", "اسم الطالب");
        ar.put("student.registration_number", "رقم التسجيل");
        ar.put("student.department", "القسم");
        ar.put("student.level", "المستوى");
        ar.put("student.academic_year", "السنة الدراسية");
        ar.put("student.semester", "الفصل الدراسي");

        // المواد الدراسية
        ar.put("course.code", "رمز المادة");
        ar.put("course.name", "اسم المادة");
        ar.put("course.credits", "الساعات المعتمدة");
        ar.put("course.professor", "الأستاذ");
        ar.put("course.room", "القاعة");
        ar.put("course.schedule", "الجدول");
        ar.put("course.enroll", "تسجيل");
        ar.put("course.drop", "إلغاء التسجيل");

        // الدرجات
        ar.put("grade.midterm", "امتحان منتصف الفصل");
        ar.put("grade.final", "الامتحان النهائي");
        ar.put("grade.quiz", "اختبار قصير");
        ar.put("grade.project", "مشروع");
        ar.put("grade.total", "المجموع");
        ar.put("grade.status", "الحالة");
        ar.put("grade.passed", "ناجح");
        ar.put("grade.failed", "راسب");
        ar.put("grade.in_progress", "قيد التقدم");
        ar.put("grade.transcript", "كشف النقاط");
        ar.put("grade.generate_pdf", "تحميل كشف النقاط PDF");
        ar.put("grade.cumulative_gpa", "المعدل التراكمي");

        // الحضور
        ar.put("attendance.present", "حاضر");
        ar.put("attendance.absent", "غائب");
        ar.put("attendance.late", "متأخر");
        ar.put("attendance.excused", "غياب بعذر");
        ar.put("attendance.date", "التاريخ");
        ar.put("attendance.status", "الحالة");
        ar.put("attendance.notes", "ملاحظات");
        ar.put("attendance.rate", "نسبة الحضور");
        ar.put("attendance.total_classes", "إجمالي الحصص");

        // الجدول الدراسي
        ar.put("schedule.day", "اليوم");
        ar.put("schedule.time", "الوقت");
        ar.put("schedule.course", "المادة");
        ar.put("schedule.room", "القاعة");
        ar.put("schedule.professor", "الأستاذ");
        ar.put("schedule.weekly_schedule", "الجدول الأسبوعي");

        // أيام الأسبوع
        ar.put("day.sunday", "الأحد");
        ar.put("day.monday", "الإثنين");
        ar.put("day.tuesday", "الثلاثاء");
        ar.put("day.wednesday", "الأربعاء");
        ar.put("day.thursday", "الخميس");
        ar.put("day.friday", "الجمعة");
        ar.put("day.saturday", "السبت");

        // الأزرار
        ar.put("button.save", "حفظ");
        ar.put("button.cancel", "إلغاء");
        ar.put("button.delete", "حذف");
        ar.put("button.edit", "تعديل");
        ar.put("button.add", "إضافة");
        ar.put("button.search", "بحث");
        ar.put("button.print", "طباعة");
        ar.put("button.export", "تصدير");
        ar.put("button.close", "إغلاق");
        ar.put("button.ok", "موافق");
        ar.put("button.yes", "نعم");
        ar.put("button.no", "لا");
        ar.put("button.refresh", "تحديث");
        ar.put("button.download", "تحميل");
        ar.put("button.reply", "رد");
        ar.put("button.view", "عرض");
        ar.put("button.mark_read", "تحديد كمقروء");
        ar.put("button.mark_unread", "تحديد كغير مقروء");
        ar.put("button.delete_message", "حذف الرسالة");

        // الرسائل التحذيرية
        ar.put("msg.success", "تمت العملية بنجاح");
        ar.put("msg.error", "حدث خطأ");
        ar.put("msg.confirm", "هل أنت متأكد؟");
        ar.put("msg.loading", "جاري التحميل...");
        ar.put("msg.no_data", "لا توجد بيانات");
        ar.put("msg.connection_error", "خطأ في الاتصال بالخادم");
        ar.put("msg.operation_failed", "فشلت العملية");
        ar.put("msg.invalid_input", "بيانات غير صحيحة");
        ar.put("msg.required_field", "هذا الحقل مطلوب");
        ar.put("msg.session_expired", "انتهت الجلسة، يرجى تسجيل الدخول مرة أخرى");
        ar.put("msg.warning", "تحذير");

        // التحذيرات والإشعارات الجديدة
        ar.put("warning.message_sent", "تم إرسال الرسالة بنجاح");
        ar.put("warning.message_updated", "تم تحديث الرسائل");
        ar.put("warning.select_recipient", "يرجى اختيار مستقبل للرسالة");

        // الأستاذ
        ar.put("professor.dashboard", "لوحة تحكم الأستاذ");
        ar.put("professor.add_grade", "إضافة درجة");
        ar.put("professor.mark_attendance", "تسجيل الحضور");
        ar.put("professor.view_students", "عرض الطلاب");
        ar.put("professor.courses_teaching", "المواد المدرسة");

        // المدير
        ar.put("admin.dashboard", "لوحة تحكم الإدارة");
        ar.put("admin.manage_users", "إدارة المستخدمين");
        ar.put("admin.manage_courses", "إدارة المواد");
        ar.put("admin.system_settings", "إعدادات النظام");
        ar.put("admin.reports", "التقارير والإحصائيات");

        // اللغة
        ar.put("language.select", "اختر اللغة");
        ar.put("language.arabic", "العربية");
        ar.put("language.french", "الفرنسية");
        ar.put("language.english", "الإنجليزية");
        ar.put("language.current", "اللغة الحالية");

        // التنقل
        ar.put("navigation.home", "الرئيسية");
        ar.put("navigation.back", "رجوع");
        ar.put("navigation.next", "التالي");
        ar.put("navigation.previous", "السابق");

        // التواريخ والأوقات
        ar.put("date.today", "اليوم");
        ar.put("date.yesterday", "أمس");
        ar.put("date.this_week", "هذا الأسبوع");
        ar.put("date.this_month", "هذا الشهر");
        ar.put("time.am", "ص");
        ar.put("time.pm", "م");

        translations.put("ar", ar);
    }

    private void loadFrenchTranslations() {
        Map<String, String> fr = new HashMap<>();

        // Titres principaux
        fr.put("app.name", "Système de Gestion Universitaire");
        fr.put("app.welcome", "Bienvenue");
        fr.put("app.logout", "Déconnexion");
        fr.put("app.cancel", "Annuler");

        // Connexion
        fr.put("login.title", "Connexion");
        fr.put("login.username", "Nom d'utilisateur");
        fr.put("login.password", "Mot de passe");
        fr.put("login.button", "Se connecter");
        fr.put("login.success", "Connexion réussie");
        fr.put("login.failed", "Nom d'utilisateur ou mot de passe incorrect");
        fr.put("login.empty", "Veuillez entrer le nom d'utilisateur et le mot de passe");
        fr.put("login.connecting", "Connexion en cours...");

        // Menus
        fr.put("menu.home", "Accueil");
        fr.put("menu.courses", "Cours");
        fr.put("menu.schedule", "Emploi du temps");
        fr.put("menu.grades", "Notes");
        fr.put("menu.attendance", "Présence");
        fr.put("menu.profile", "Profil");
        fr.put("menu.students", "Étudiants");
        fr.put("menu.professors", "Professeurs");
        fr.put("menu.reports", "Rapports");
        fr.put("menu.messages", "Messages");
        fr.put("menu.teachers", "Professeurs");
        fr.put("menu.announcements", "Annonces");
        fr.put("menu.conversations", "Conversations");

        // Messages
        fr.put("messages.inbox", "Boîte de réception");
        fr.put("messages.sent", "Envoyés");
        fr.put("messages.new", "Nouveau message");
        fr.put("messages.refresh", "Actualiser");
        fr.put("messages.sender", "Expéditeur");
        fr.put("messages.subject", "Sujet");
        fr.put("messages.date", "Date");
        fr.put("messages.content", "Contenu");
        fr.put("messages.to", "À");
        fr.put("messages.send", "Envoyer");
        fr.put("messages.recipient", "Destinataire");
        fr.put("messages.empty_fields", "Veuillez remplir tous les champs");
        fr.put("messages.announcements", "Annonces");
        fr.put("messages.conversations", "Conversations");
        fr.put("messages.status", "Statut");
        fr.put("messages.announcements_count", "Nombre d'annonces");
        fr.put("messages.conversations_count", "Nombre de conversations");
        fr.put("messages.read_status.read", "Lu");
        fr.put("messages.read_status.unread", "Non lu");
        fr.put("messages.details", "Détails du message");
        fr.put("messages.message_details", "Détails du message");
        fr.put("messages.message_info", "Informations du message");
        fr.put("messages.message_content", "Contenu du message");

        // Cartes d'information
        fr.put("info.enrolled_courses", "Cours inscrits");
        fr.put("info.gpa", "Moyenne générale");
        fr.put("info.attendance_rate", "Taux de présence");
        fr.put("info.credits", "Crédits");
        fr.put("info.total_students", "Total des étudiants");
        fr.put("info.upcoming_exams", "Examens à venir");
        fr.put("info.pending_assignments", "Devoirs en attente");
        fr.put("info.courses_teaching", "Cours enseignés");
        fr.put("info.row", "Ligne");
        fr.put("info.column", "Colonne");
        fr.put("info.value", "Valeur");

        // Étudiant
        fr.put("student.dashboard", "Tableau de bord étudiant");
        fr.put("student.info", "Informations de l'étudiant");
        fr.put("student.name", "Nom de l'étudiant");
        fr.put("student.registration_number", "Numéro d'inscription");
        fr.put("student.department", "Département");
        fr.put("student.level", "Niveau");
        fr.put("student.academic_year", "Année académique");
        fr.put("student.semester", "Semestre");

        // Cours
        fr.put("course.code", "Code du cours");
        fr.put("course.name", "Nom du cours");
        fr.put("course.credits", "Crédits");
        fr.put("course.professor", "Professeur");
        fr.put("course.room", "Salle");
        fr.put("course.schedule", "Emploi du temps");
        fr.put("course.enroll", "S'inscrire");
        fr.put("course.drop", "Se désinscrire");

        // Notes
        fr.put("grade.midterm", "Examen partiel");
        fr.put("grade.final", "Examen final");
        fr.put("grade.quiz", "Quiz");
        fr.put("grade.project", "Projet");
        fr.put("grade.total", "Total");
        fr.put("grade.status", "Statut");
        fr.put("grade.passed", "Réussi");
        fr.put("grade.failed", "Échoué");
        fr.put("grade.in_progress", "En cours");
        fr.put("grade.transcript", "Relevé de notes");
        fr.put("grade.generate_pdf", "Télécharger le relevé PDF");
        fr.put("grade.cumulative_gpa", "Moyenne cumulative");

        // Présence
        fr.put("attendance.present", "Présent");
        fr.put("attendance.absent", "Absent");
        fr.put("attendance.late", "En retard");
        fr.put("attendance.excused", "Absence excusée");
        fr.put("attendance.date", "Date");
        fr.put("attendance.status", "Statut");
        fr.put("attendance.notes", "Notes");
        fr.put("attendance.rate", "Taux de présence");
        fr.put("attendance.total_classes", "Total des cours");

        // Emploi du temps
        fr.put("schedule.day", "Jour");
        fr.put("schedule.time", "Heure");
        fr.put("schedule.course", "Cours");
        fr.put("schedule.room", "Salle");
        fr.put("schedule.professor", "Professeur");
        fr.put("schedule.weekly_schedule", "Emploi du temps hebdomadaire");

        // Jours de la semaine
        fr.put("day.sunday", "Dimanche");
        fr.put("day.monday", "Lundi");
        fr.put("day.tuesday", "Mardi");
        fr.put("day.wednesday", "Mercredi");
        fr.put("day.thursday", "Jeudi");
        fr.put("day.friday", "Vendredi");
        fr.put("day.saturday", "Samedi");

        // Boutons
        fr.put("button.save", "Enregistrer");
        fr.put("button.cancel", "Annuler");
        fr.put("button.delete", "Supprimer");
        fr.put("button.edit", "Modifier");
        fr.put("button.add", "Ajouter");
        fr.put("button.search", "Rechercher");
        fr.put("button.print", "Imprimer");
        fr.put("button.export", "Exporter");
        fr.put("button.close", "Fermer");
        fr.put("button.ok", "OK");
        fr.put("button.yes", "Oui");
        fr.put("button.no", "Non");
        fr.put("button.refresh", "Actualiser");
        fr.put("button.download", "Télécharger");
        fr.put("button.reply", "Répondre");
        fr.put("button.view", "Voir");
        fr.put("button.mark_read", "Marquer comme lu");
        fr.put("button.mark_unread", "Marquer comme non lu");
        fr.put("button.delete_message", "Supprimer le message");

        // Messages
        fr.put("msg.success", "Opération réussie");
        fr.put("msg.error", "Une erreur s'est produite");
        fr.put("msg.confirm", "Êtes-vous sûr?");
        fr.put("msg.loading", "Chargement...");
        fr.put("msg.no_data", "Aucune donnée");
        fr.put("msg.connection_error", "Erreur de connexion au serveur");
        fr.put("msg.operation_failed", "Échec de l'opération");
        fr.put("msg.invalid_input", "Données incorrectes");
        fr.put("msg.required_field", "Ce champ est obligatoire");
        fr.put("msg.session_expired", "Session expirée, veuillez vous reconnecter");
        fr.put("msg.warning", "Avertissement");

        // Avertissements et notifications
        fr.put("warning.message_sent", "Message envoyé avec succès");
        fr.put("warning.message_updated", "Messages mis à jour");
        fr.put("warning.select_recipient", "Veuillez sélectionner un destinataire");

        // Professeur
        fr.put("professor.dashboard", "Tableau de bord professeur");
        fr.put("professor.add_grade", "Ajouter une note");
        fr.put("professor.mark_attendance", "Marquer la présence");
        fr.put("professor.view_students", "Voir les étudiants");
        fr.put("professor.courses_teaching", "Cours enseignés");

        // Administrateur
        fr.put("admin.dashboard", "Tableau de bord administrateur");
        fr.put("admin.manage_users", "Gérer les utilisateurs");
        fr.put("admin.manage_courses", "Gérer les cours");
        fr.put("admin.system_settings", "Paramètres du système");
        fr.put("admin.reports", "Rapports et statistiques");

        // Langue
        fr.put("language.select", "Choisir la langue");
        fr.put("language.arabic", "Arabe");
        fr.put("language.french", "Français");
        fr.put("language.english", "Anglais");
        fr.put("language.current", "Langue actuelle");

        // Navigation
        fr.put("navigation.home", "Accueil");
        fr.put("navigation.back", "Retour");
        fr.put("navigation.next", "Suivant");
        fr.put("navigation.previous", "Précédent");

        // Dates et heures
        fr.put("date.today", "Aujourd'hui");
        fr.put("date.yesterday", "Hier");
        fr.put("date.this_week", "Cette semaine");
        fr.put("date.this_month", "Ce mois");
        fr.put("time.am", "AM");
        fr.put("time.pm", "PM");

        translations.put("fr", fr);
    }

    private void loadEnglishTranslations() {
        Map<String, String> en = new HashMap<>();

        // Main titles
        en.put("app.name", "University Management System");
        en.put("app.welcome", "Welcome");
        en.put("app.logout", "Logout");
        en.put("app.cancel", "Cancel");

        // Login
        en.put("login.title", "Login");
        en.put("login.username", "Username");
        en.put("login.password", "Password");
        en.put("login.button", "Login");
        en.put("login.success", "Login successful");
        en.put("login.failed", "Invalid username or password");
        en.put("login.empty", "Please enter username and password");
        en.put("login.connecting", "Connecting...");

        // Menus
        en.put("menu.home", "Home");
        en.put("menu.courses", "Courses");
        en.put("menu.schedule", "Schedule");
        en.put("menu.grades", "Grades");
        en.put("menu.attendance", "Attendance");
        en.put("menu.profile", "Profile");
        en.put("menu.students", "Students");
        en.put("menu.professors", "Professors");
        en.put("menu.reports", "Reports");
        en.put("menu.messages", "Messages");
        en.put("menu.teachers", "Teachers");
        en.put("menu.announcements", "Announcements");
        en.put("menu.conversations", "Conversations");

        // Messages
        en.put("messages.inbox", "Inbox");
        en.put("messages.sent", "Sent");
        en.put("messages.new", "New Message");
        en.put("messages.refresh", "Refresh");
        en.put("messages.sender", "Sender");
        en.put("messages.subject", "Subject");
        en.put("messages.date", "Date");
        en.put("messages.content", "Content");
        en.put("messages.to", "To");
        en.put("messages.send", "Send");
        en.put("messages.recipient", "Recipient");
        en.put("messages.empty_fields", "Please fill all fields");
        en.put("messages.announcements", "Announcements");
        en.put("messages.conversations", "Conversations");
        en.put("messages.status", "Status");
        en.put("messages.announcements_count", "Announcements Count");
        en.put("messages.conversations_count", "Conversations Count");
        en.put("messages.read_status.read", "Read");
        en.put("messages.read_status.unread", "Unread");
        en.put("messages.details", "Message Details");
        en.put("messages.message_details", "Message Details");
        en.put("messages.message_info", "Message Information");
        en.put("messages.message_content", "Message Content");

        // Info cards
        en.put("info.enrolled_courses", "Enrolled Courses");
        en.put("info.gpa", "GPA");
        en.put("info.attendance_rate", "Attendance Rate");
        en.put("info.credits", "Credits");
        en.put("info.total_students", "Total Students");
        en.put("info.upcoming_exams", "Upcoming Exams");
        en.put("info.pending_assignments", "Pending Assignments");
        en.put("info.courses_teaching", "Teaching Courses");
        en.put("info.row", "Row");
        en.put("info.column", "Column");
        en.put("info.value", "Value");

        // Student
        en.put("student.dashboard", "Student Dashboard");
        en.put("student.info", "Student Information");
        en.put("student.name", "Student Name");
        en.put("student.registration_number", "Registration Number");
        en.put("student.department", "Department");
        en.put("student.level", "Level");
        en.put("student.academic_year", "Academic Year");
        en.put("student.semester", "Semester");

        // Courses
        en.put("course.code", "Course Code");
        en.put("course.name", "Course Name");
        en.put("course.credits", "Credits");
        en.put("course.professor", "Professor");
        en.put("course.room", "Room");
        en.put("course.schedule", "Schedule");
        en.put("course.enroll", "Enroll");
        en.put("course.drop", "Drop");

        // Grades
        en.put("grade.midterm", "Midterm Exam");
        en.put("grade.final", "Final Exam");
        en.put("grade.quiz", "Quiz");
        en.put("grade.project", "Project");
        en.put("grade.total", "Total");
        en.put("grade.status", "Status");
        en.put("grade.passed", "Passed");
        en.put("grade.failed", "Failed");
        en.put("grade.in_progress", "In Progress");
        en.put("grade.transcript", "Transcript");
        en.put("grade.generate_pdf", "Download PDF Transcript");
        en.put("grade.cumulative_gpa", "Cumulative GPA");

        // Attendance
        en.put("attendance.present", "Present");
        en.put("attendance.absent", "Absent");
        en.put("attendance.late", "Late");
        en.put("attendance.excused", "Excused Absence");
        en.put("attendance.date", "Date");
        en.put("attendance.status", "Status");
        en.put("attendance.notes", "Notes");
        en.put("attendance.rate", "Attendance Rate");
        en.put("attendance.total_classes", "Total Classes");

        // Schedule
        en.put("schedule.day", "Day");
        en.put("schedule.time", "Time");
        en.put("schedule.course", "Course");
        en.put("schedule.room", "Room");
        en.put("schedule.professor", "Professor");
        en.put("schedule.weekly_schedule", "Weekly Schedule");

        // Days of week
        en.put("day.sunday", "Sunday");
        en.put("day.monday", "Monday");
        en.put("day.tuesday", "Tuesday");
        en.put("day.wednesday", "Wednesday");
        en.put("day.thursday", "Thursday");
        en.put("day.friday", "Friday");
        en.put("day.saturday", "Saturday");

        // Buttons
        en.put("button.save", "Save");
        en.put("button.cancel", "Cancel");
        en.put("button.delete", "Delete");
        en.put("button.edit", "Edit");
        en.put("button.add", "Add");
        en.put("button.search", "Search");
        en.put("button.print", "Print");
        en.put("button.export", "Export");
        en.put("button.close", "Close");
        en.put("button.ok", "OK");
        en.put("button.yes", "Yes");
        en.put("button.no", "No");
        en.put("button.refresh", "Refresh");
        en.put("button.download", "Download");
        en.put("button.reply", "Reply");
        en.put("button.view", "View");
        en.put("button.mark_read", "Mark as Read");
        en.put("button.mark_unread", "Mark as Unread");
        en.put("button.delete_message", "Delete Message");

        // Messages
        en.put("msg.success", "Operation successful");
        en.put("msg.error", "An error occurred");
        en.put("msg.confirm", "Are you sure?");
        en.put("msg.loading", "Loading...");
        en.put("msg.no_data", "No data");
        en.put("msg.connection_error", "Connection error");
        en.put("msg.operation_failed", "Operation failed");
        en.put("msg.invalid_input", "Invalid input");
        en.put("msg.required_field", "This field is required");
        en.put("msg.session_expired", "Session expired, please login again");
        en.put("msg.warning", "Warning");

        // Warnings and notifications
        en.put("warning.message_sent", "Message sent successfully");
        en.put("warning.message_updated", "Messages updated");
        en.put("warning.select_recipient", "Please select a recipient");

        // Professor
        en.put("professor.dashboard", "Professor Dashboard");
        en.put("professor.add_grade", "Add Grade");
        en.put("professor.mark_attendance", "Mark Attendance");
        en.put("professor.view_students", "View Students");
        en.put("professor.courses_teaching", "Teaching Courses");

        // Admin
        en.put("admin.dashboard", "Admin Dashboard");
        en.put("admin.manage_users", "Manage Users");
        en.put("admin.manage_courses", "Manage Courses");
        en.put("admin.system_settings", "System Settings");
        en.put("admin.reports", "Reports and Statistics");

        // Language
        en.put("language.select", "Select Language");
        en.put("language.arabic", "Arabic");
        en.put("language.french", "French");
        en.put("language.english", "English");
        en.put("language.current", "Current Language");

        // Navigation
        en.put("navigation.home", "Home");
        en.put("navigation.back", "Back");
        en.put("navigation.next", "Next");
        en.put("navigation.previous", "Previous");

        // Dates and times
        en.put("date.today", "Today");
        en.put("date.yesterday", "Yesterday");
        en.put("date.this_week", "This Week");
        en.put("date.this_month", "This Month");
        en.put("time.am", "AM");
        en.put("time.pm", "PM");

        translations.put("en", en);
    }

    public String get(String key) {
        if (key == null || key.trim().isEmpty()) {
            return "";
        }

        try {
            Map<String, String> langMap = translations.get(currentLanguage.getCode());
            if (langMap != null && langMap.containsKey(key)) {
                return langMap.get(key);
            }

            // Fallback to English if translation not found
            Map<String, String> englishMap = translations.get("en");
            if (englishMap != null && englishMap.containsKey(key)) {
                return englishMap.get(key);
            }

            // Return the key itself as a last resort (helps in debugging)
            System.out.println("⚠ Translation missing for key: " + key);
            return "[" + key + "]";
        } catch (Exception e) {
            System.err.println("⚠ Error getting translation for key: " + key + " - " + e.getMessage());
            return key;
        }
    }

    public String get(String key, String defaultValue) {
        String value = get(key);
        return value.startsWith("[") ? defaultValue : value;
    }

    public void setLanguage(Language language) {
        if (language == null) {
            throw new IllegalArgumentException("Language cannot be null");
        }

        if (this.currentLanguage != language) {
            this.currentLanguage = language;
            notifyLanguageChange();
            System.out.println("✓ Language changed to: " + language.getName());
        }
    }

    public void setLanguage(String languageCode) {
        for (Language lang : Language.values()) {
            if (lang.getCode().equalsIgnoreCase(languageCode)) {
                setLanguage(lang);
                return;
            }
        }
        System.err.println("⚠ Unknown language code: " + languageCode);
        throw new IllegalArgumentException("Unknown language code: " + languageCode);
    }

    private void notifyLanguageChange() {
        for (Translatable component : translatableComponents) {
            try {
                if (component != null) {
                    component.updateText(this);
                }
            } catch (Exception e) {
                System.err.println("⚠ Error updating component text: " + e.getMessage());
            }
        }
    }

    public Language getCurrentLanguage() {
        return currentLanguage;
    }

    public Language[] getAvailableLanguages() {
        return Language.values();
    }

    public boolean isRTL() {
        return currentLanguage.isRTL();
    }

    public Locale getCurrentLocale() {
        return currentLanguage.getLocale();
    }

    public String getFormattedDate(Date date) {
        if (date == null) {
            return "";
        }

        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", getCurrentLocale());
            return formatter.format(date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
        } catch (Exception e) {
            System.err.println("⚠ Error formatting date: " + e.getMessage());
            return String.format("%tY-%tm-%td", date, date, date);
        }
    }

    public String getFormattedNumber(Number number) {
        if (number == null) {
            return "0";
        }

        try {
            NumberFormat nf = NumberFormat.getNumberInstance(currentLanguage.getLocale());
            nf.setMinimumFractionDigits(2);
            nf.setMaximumFractionDigits(2);
            return nf.format(number);
        } catch (Exception e) {
            System.err.println("⚠ Error formatting number: " + e.getMessage());
            return String.valueOf(number);
        }
    }

    public String getFormattedCurrency(Number amount) {
        if (amount == null) {
            return "0";
        }

        try {
            NumberFormat nf = NumberFormat.getCurrencyInstance(currentLanguage.getLocale());
            return nf.format(amount);
        } catch (Exception e) {
            System.err.println("⚠ Error formatting currency: " + e.getMessage());
            return getFormattedNumber(amount);
        }
    }

    public void reloadTranslations() {
        translations.clear();
        loadAllTranslations();
        notifyLanguageChange();
        System.out.println("✓ Translations reloaded");
    }

    public boolean hasTranslation(String key) {
        if (key == null) {
            return false;
        }

        for (Map<String, String> langMap : translations.values()) {
            if (langMap.containsKey(key)) {
                return true;
            }
        }
        return false;
    }

    public void addCustomTranslation(String languageCode, String key, String value) {
        if (languageCode == null || key == null || value == null) {
            throw new IllegalArgumentException("Parameters cannot be null");
        }

        translations.computeIfAbsent(languageCode, k -> new HashMap<>()).put(key, value);

        if (currentLanguage.getCode().equals(languageCode)) {
            notifyLanguageChange();
        }
        
        System.out.println("✓ Custom translation added: " + key + " = " + value + " for language: " + languageCode);
    }

    public void printAvailableTranslations() {
        System.out.println("\n=== Available Translations ===");
        for (Language lang : Language.values()) {
            Map<String, String> langMap = translations.get(lang.getCode());
            if (langMap != null) {
                System.out.println("\n" + lang.getName() + " (" + lang.getCode() + "): " + langMap.size() + " entries");
            }
        }
        System.out.println("=============================\n");
    }

    private static class UTF8Control extends ResourceBundle.Control {
        @Override
        public ResourceBundle newBundle(String baseName, Locale locale, String format, ClassLoader loader, boolean reload)
                throws IllegalAccessException, InstantiationException, IOException {
            String bundleName = toBundleName(baseName, locale);
            String resourceName = toResourceName(bundleName, "properties");

            try (InputStream stream = loader.getResourceAsStream(resourceName)) {
                if (stream != null) {
                    try (InputStreamReader reader = new InputStreamReader(stream, "UTF-8")) {
                        return new PropertyResourceBundle(reader);
                    }
                }
            }
            return super.newBundle(baseName, locale, format, loader, reload);
        }
    }

    public void cleanup() {
        translatableComponents.clear();
        System.out.println("✓ LanguageManager resources cleaned up");
    }
}