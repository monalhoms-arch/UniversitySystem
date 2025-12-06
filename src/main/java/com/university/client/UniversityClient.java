package com.university.client;

import com.university.config.Config;
import com.university.i18n.LanguageManager;
import com.university.i18n.LanguageManager.Language;
import com.university.i18n.LanguageManager.Translatable;
import com.university.utils.PDFGenerator;
import com.university.utils.PDFGenerator.StudentTranscriptData;
import com.university.utils.PDFGenerator.CourseGrade;
import com.university.utils.ValidationUtils;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * واجهة المستخدم للنظام الجامعي مع دعم كامل متعدد اللغات - الإصدار المحسن
 */
public class UniversityClient extends JFrame implements Translatable {

    private NetworkManager networkManager;
    private SessionManager sessionManager;

    private JPanel mainPanel;
    private CardLayout cardLayout;

    private LanguageManager langManager;
    private JComboBox<String> languageSelector;

    // مكونات واجهة تسجيل الدخول
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JLabel titleLabel, usernameLabel, passwordLabel, subtitleLabel;

    // مكونات لوحة التحكم
    private JTabbedPane studentTabs;
    private JTabbedPane professorTabs;
    private JTabbedPane adminTabs;

    // عناصر القوائم
    private JLabel studentWelcomeLabel, professorWelcomeLabel, adminWelcomeLabel;
    private JButton pdfButton;

    // مؤقتات النظام
    private java.util.Timer healthTimer;
    private java.util.Timer backupTimer;
    private java.util.Timer sessionTimer;

    // كاش البيانات
    private Map<String, Object> dataCache;
    private AtomicBoolean isShuttingDown = new AtomicBoolean(false);

    public UniversityClient() {
        // تهيئة النظام أولاً
        if (!initializeSystem()) {
            JOptionPane.showMessageDialog(this,
                    "فشل في تهيئة النظام.\nيرجى التحقق من الإعدادات وإعادة تشغيل التطبيق.",
                    "خطأ في التهيئة",
                    JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        // تهيئة المديرين بعد التأكد من نجاح تهيئة النظام
        this.networkManager = NetworkManager.getInstance();
        this.sessionManager = SessionManager.getInstance();

        langManager = LanguageManager.getInstance();
        langManager.registerComponent(this);

        initializeUI();
    }

    private boolean initializeSystem() {
        try {
            if (!Config.initializeApplication()) {
                return false;
            }

            // تهيئة الكاش فقط - لا تبدأ أي مؤقتات هنا
            dataCache = new ConcurrentHashMap<>();

            System.out.println("✓ تم تهيئة النظام بنجاح");
            return true;

        } catch (Exception e) {
            System.err.println("✗ فشل في تهيئة النظام: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private void startHealthMonitoring() {
        healthTimer = new java.util.Timer(true);
        healthTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                checkSystemHealth();
            }
        }, 5000, 60000); // بدء بعد 5 ثواني للتأكد من التهيئة

        System.out.println("✓ بدء مراقبة صحة النظام");
    }

    private void checkSystemHealth() {
        try {
            // التحقق من أن sessionManager غير null
            if (sessionManager == null) {
                System.err.println("⚠ sessionManager is null in health check");
                return;
            }

            boolean isLoggedIn = sessionManager.isLoggedIn();
            boolean isConnected = networkManager.isConnected();

            if (isLoggedIn && !isConnected) {
                System.err.println("⚠ فقد الاتصال بالخادم أثناء الجلسة النشطة");
                SwingUtilities.invokeLater(() -> {
                    showWarning("فقد الاتصال بالخادم. جاري إعادة الاتصال...");
                    networkManager.reconnect();
                });
            }

            if (Config.isDebugMode()) {
                Map<String, Object> stats = networkManager.getConnectionStats();
                System.out.println("📊 إحصائيات الاتصال: " + stats);
            }

        } catch (Exception e) {
            System.err.println("خطأ في مراقبة الصحة: " + e.getMessage());
        }
    }

    private void startSessionMonitoring() {
        sessionTimer = new java.util.Timer(true);
        sessionTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                checkSessionTimeout();
            }
        }, 10000, 30000); // بدء بعد 10 ثواني

        System.out.println("✓ بدء مراقبة الجلسة");
    }

    private void checkSessionTimeout() {
    try {
        // تحقق مزدوج من أن sessionManager غير null
        if (sessionManager == null) {
            System.err.println("⚠ sessionManager is null in session check - إعادة التهيئة");
            this.sessionManager = SessionManager.getInstance();
            return;
        }

        // تحقق من أن الجلسة نشطة أولاً
        if (!sessionManager.isLoggedIn()) {
            return; // لا توجد جلسة نشطة للتحقق
        }

        if (sessionManager.isSessionExpired()) {
            SwingUtilities.invokeLater(() -> {
                System.out.println("⚠ اكتشاف جلسة منتهية، إجبار تسجيل الخروج...");
                showWarning(langManager.get("msg.session_expired"));
                forceLogout();
            });
        }
        
        // تسجيل التصحيح إذا كان مفعل
        if (Config.isDebugMode()) {
            long remaining = sessionManager.getRemainingSessionTime();
            if (remaining < 5) { // إذا بقي أقل من 5 دقائق
                System.out.println("⚠ تحذير: الجلسة ستنتهي خلال " + remaining + " دقيقة");
            }
        }
        
    } catch (Exception e) {
        System.err.println("خطأ في فحص الجلسة: " + e.getMessage());
        // في حالة الخطأ، لا تفعل شيئاً ولا تحاول إعادة التهيئة تلقائياً
    }
}

    /*private void startSessionMonitoring() {
        sessionTimer = new java.util.Timer(true);
        sessionTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                checkSessionTimeout();
            }
        }, 0, 30000); // فحص كل 30 ثانية
    }*/

 /*private void checkSessionTimeout() {
        if (sessionManager.isSessionExpired()) {
            SwingUtilities.invokeLater(() -> {
                showWarning(langManager.get("msg.session_expired"));
                forceLogout();
            });
        }
    }*/

 /*private void checkSystemHealth() {
        try {
            boolean isLoggedIn = sessionManager.isLoggedIn();
            boolean isConnected = networkManager.isConnected();

            if (isLoggedIn && !isConnected) {
                System.err.println("⚠ فقد الاتصال بالخادم أثناء الجلسة النشطة");
                SwingUtilities.invokeLater(() -> {
                    showWarning("فقد الاتصال بالخادم. جاري إعادة الاتصال...");
                    networkManager.reconnect();
                });
            }

            // تسجيل حالة النظام للتصحيح
            if (Config.isDebugMode()) {
                Map<String, Object> stats = networkManager.getConnectionStats();
                System.out.println("📊 إحصائيات الاتصال: " + stats);
            }

        } catch (Exception e) {
            System.err.println("خطأ في مراقبة الصحة: " + e.getMessage());
        }
    }*/
    private void scheduleAutoBackup() {
        if (Config.isDebugMode()) {
            backupTimer = new java.util.Timer(true);
            backupTimer.schedule(new java.util.TimerTask() {
                @Override
                public void run() {
                    createBackup();
                }
            }, 24 * 60 * 60 * 1000, 24 * 60 * 60 * 1000);
            System.out.println("✓ تم جدولة النسخ الاحتياطي التلقائي");
        }
    }

    private void createBackup() {
        try {
            String timestamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date());
            String backupDir = "backups";
            File backupDirectory = new File(backupDir);
            if (!backupDirectory.exists()) {
                backupDirectory.mkdirs();
            }

            // نسخ ملف الإعدادات
            File configFile = new File("config.properties");
            if (configFile.exists()) {
                java.nio.file.Files.copy(
                        configFile.toPath(),
                        new File(backupDir + "/config_backup_" + timestamp + ".properties").toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );
            }

            System.out.println("✓ تم إنشاء نسخة احتياطية: " + timestamp);

        } catch (Exception e) {
            System.err.println("✗ فشل في إنشاء نسخة احتياطية: " + e.getMessage());
        }
    }

    private void initializeUI() {
        setTitle(langManager.get("app.name"));
        setSize(Config.getWindowWidth(), Config.getWindowHeight());
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);

        // إضافة معالج إغلاق النافذة
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                confirmAndShutdown();
            }
        });

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(createLanguageSelector(), BorderLayout.NORTH);
        topPanel.add(mainPanel, BorderLayout.CENTER);

        add(topPanel);

        createLoginPanel();
        createDashboards();

        cardLayout.show(mainPanel, "LOGIN");

        applyLanguageSettings();

        // بدء المؤقتات بعد التأكد من تهيئة كل شيء
        startSystemTimers();

        System.out.println("✓ تم تهيئة واجهة المستخدم بنجاح");
    }

    /**
     * بدء جميع مؤقتات النظام بعد التأكد من تهيئة جميع المكونات
     */
    private void startSystemTimers() {
        // التحقق من أن sessionManager قد تم تهيئته
        if (sessionManager == null) {
            System.err.println("✗ sessionManager غير متهيئ - إعادة التهيئة");
            this.sessionManager = SessionManager.getInstance();
        }

        System.out.println("✓ بدء مؤقتات النظام...");
        startHealthMonitoring();
        scheduleAutoBackup();
        startSessionMonitoring();
        System.out.println("✓ تم بدء جميع المؤقتات بنجاح");
    }

    private void applyLanguageSettings() {
        ComponentOrientation orientation = langManager.isRTL()
                ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT;

        mainPanel.setComponentOrientation(orientation);
        mainPanel.applyComponentOrientation(orientation);

        if (studentTabs != null) {
            studentTabs.setComponentOrientation(orientation);
        }
        if (professorTabs != null) {
            professorTabs.setComponentOrientation(orientation);
        }
        if (adminTabs != null) {
            adminTabs.setComponentOrientation(orientation);
        }
    }

    @Override
    public void updateText(LanguageManager languageManager) {
        updateLoginPanelTexts();
        updateDashboardTexts();
        applyLanguageSettings();
        repaint();
        revalidate();
    }

    private void updateLoginPanelTexts() {
        if (titleLabel != null) {
            titleLabel.setText(langManager.get("app.name"));
        }
        if (subtitleLabel != null) {
            subtitleLabel.setText(Config.getUniversityName());
        }
        if (usernameLabel != null) {
            usernameLabel.setText(langManager.get("login.username"));
        }
        if (passwordLabel != null) {
            passwordLabel.setText(langManager.get("login.password"));
        }
        if (loginButton != null) {
            loginButton.setText(langManager.get("login.button"));
        }
        setTitle(langManager.get("app.name"));
    }

    private void updateDashboardTexts() {
        if (studentWelcomeLabel != null) {
            studentWelcomeLabel.setText(langManager.get("student.dashboard"));
        }
        if (studentTabs != null && studentTabs.getTabCount() > 0) {
            studentTabs.setTitleAt(0, langManager.get("menu.home"));
            studentTabs.setTitleAt(1, langManager.get("menu.courses"));
            studentTabs.setTitleAt(2, langManager.get("menu.grades"));
            studentTabs.setTitleAt(3, langManager.get("menu.schedule"));
            studentTabs.setTitleAt(4, langManager.get("menu.attendance"));
            studentTabs.setTitleAt(5, langManager.get("menu.profile"));
        }

        if (professorWelcomeLabel != null) {
            professorWelcomeLabel.setText(langManager.get("professor.dashboard"));
        }

        if (adminWelcomeLabel != null) {
            adminWelcomeLabel.setText(langManager.get("admin.dashboard"));
        }

        if (pdfButton != null) {
            pdfButton.setText(langManager.get("grade.generate_pdf"));
        }
    }

    private void createLoginPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(240, 248, 255));

        // الترويسة
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(new Color(41, 128, 185));
        headerPanel.setPreferredSize(new Dimension(0, 120));
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));

        titleLabel = new JLabel(langManager.get("app.name"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 36));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        subtitleLabel = new JLabel(Config.getUniversityName());
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        subtitleLabel.setForeground(new Color(236, 240, 241));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        headerPanel.add(Box.createVerticalGlue());
        headerPanel.add(titleLabel);
        headerPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        headerPanel.add(subtitleLabel);
        headerPanel.add(Box.createVerticalGlue());

        // نموذج تسجيل الدخول
        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setBackground(new Color(236, 240, 241));

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199), 1),
                BorderFactory.createEmptyBorder(40, 50, 40, 50)
        ));

        JLabel loginTitle = new JLabel(langManager.get("login.title"));
        loginTitle.setFont(new Font("Arial", Font.BOLD, 24));
        loginTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        formPanel.add(loginTitle);
        formPanel.add(Box.createRigidArea(new Dimension(0, 30)));

        // اسم المستخدم
        usernameLabel = new JLabel(langManager.get("login.username"));
        usernameLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        usernameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(usernameLabel);
        formPanel.add(Box.createRigidArea(new Dimension(0, 5)));

        usernameField = new JTextField(25);
        usernameField.setFont(new Font("Arial", Font.PLAIN, 14));
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        usernameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199)),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        formPanel.add(usernameField);
        formPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        // كلمة المرور
        passwordLabel = new JLabel(langManager.get("login.password"));
        passwordLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        passwordLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        formPanel.add(passwordLabel);
        formPanel.add(Box.createRigidArea(new Dimension(0, 5)));

        passwordField = new JPasswordField(25);
        passwordField.setFont(new Font("Arial", Font.PLAIN, 14));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199)),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        passwordField.addActionListener(e -> handleLogin());
        formPanel.add(passwordField);
        formPanel.add(Box.createRigidArea(new Dimension(0, 30)));

        // زر تسجيل الدخول
        loginButton = new JButton(langManager.get("login.button"));
        loginButton.setFont(new Font("Arial", Font.BOLD, 16));
        loginButton.setBackground(new Color(46, 204, 113));
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);
        loginButton.setBorderPainted(false);
        loginButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.addActionListener(e -> handleLogin());
        formPanel.add(loginButton);

        centerPanel.add(formPanel);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(centerPanel, BorderLayout.CENTER);

        mainPanel.add(panel, "LOGIN");
    }

    private JPanel createLanguageSelector() {
        JPanel panel = new JPanel(new FlowLayout(
                langManager.isRTL() ? FlowLayout.RIGHT : FlowLayout.LEFT
        ));
        panel.setBackground(new Color(44, 62, 80));
        panel.setPreferredSize(new Dimension(0, 40));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JLabel langLabel = new JLabel(langManager.get("language.select") + ":");
        langLabel.setForeground(Color.WHITE);
        langLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        panel.add(langLabel);

        String[] languages = {
            langManager.get("language.arabic"),
            langManager.get("language.french"),
            langManager.get("language.english")
        };

        languageSelector = new JComboBox<>(languages);
        languageSelector.setSelectedIndex(0);
        languageSelector.addActionListener(e -> changeLanguage());
        panel.add(languageSelector);

        return panel;
    }

    private void changeLanguage() {
        int index = languageSelector.getSelectedIndex();
        Language[] langs = {Language.ARABIC, Language.FRENCH, Language.ENGLISH};
        langManager.setLanguage(langs[index]);

        String[] newLanguageNames = {
            langManager.get("language.arabic"),
            langManager.get("language.french"),
            langManager.get("language.english")
        };

        Component[] components = languageSelector.getParent().getComponents();
        for (Component comp : components) {
            if (comp instanceof JLabel) {
                ((JLabel) comp).setText(langManager.get("language.select") + ":");
                break;
            }
        }

        languageSelector.removeAllItems();
        for (String name : newLanguageNames) {
            languageSelector.addItem(name);
        }
        languageSelector.setSelectedIndex(index);
    }

    private void createDashboards() {
        JPanel studentPanel = createStudentDashboard();
        mainPanel.add(studentPanel, "STUDENT_DASHBOARD");

        JPanel professorPanel = createProfessorDashboard();
        mainPanel.add(professorPanel, "PROFESSOR_DASHBOARD");

        JPanel adminPanel = createAdminDashboard();
        mainPanel.add(adminPanel, "ADMIN_DASHBOARD");
    }

    private JPanel createStudentDashboard() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(52, 73, 94));
        headerPanel.setPreferredSize(new Dimension(0, 70));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        studentWelcomeLabel = new JLabel(langManager.get("student.dashboard"));
        studentWelcomeLabel.setFont(new Font("Arial", Font.BOLD, 24));
        studentWelcomeLabel.setForeground(Color.WHITE);

        JButton logoutBtn = createLogoutButton();

        headerPanel.add(studentWelcomeLabel, BorderLayout.WEST);
        headerPanel.add(logoutBtn, BorderLayout.EAST);

        studentTabs = new JTabbedPane(
                langManager.isRTL() ? JTabbedPane.RIGHT : JTabbedPane.LEFT
        );
        studentTabs.setFont(new Font("Arial", Font.BOLD, 14));

        studentTabs.addTab(langManager.get("menu.home"), createStudentHomePanel());
        studentTabs.addTab(langManager.get("menu.courses"), createCoursesPanel());
        studentTabs.addTab(langManager.get("menu.grades"), createGradesPanel());
        studentTabs.addTab(langManager.get("menu.schedule"), createSchedulePanel());
        studentTabs.addTab(langManager.get("menu.attendance"), createAttendancePanel());
        studentTabs.addTab(langManager.get("menu.profile"), createProfilePanel());

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(studentTabs, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createStudentHomePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(236, 240, 241));

        JPanel contentPanel = new JPanel(new GridLayout(2, 3, 20, 20));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        contentPanel.setBackground(new Color(236, 240, 241));

        contentPanel.add(createDashboardCard(
                langManager.get("info.enrolled_courses"), "6",
                new Color(52, 152, 219), "📚"));
        contentPanel.add(createDashboardCard(
                langManager.get("info.gpa"), "3.45 / 4.00",
                new Color(46, 204, 113), "⭐"));
        contentPanel.add(createDashboardCard(
                langManager.get("info.attendance_rate"), "92%",
                new Color(241, 196, 15), "✅"));
        contentPanel.add(createDashboardCard(
                langManager.get("info.credits"), "18 " + langManager.get("course.credits"),
                new Color(155, 89, 182), "📊"));
        contentPanel.add(createDashboardCard(
                langManager.get("info.upcoming_exams"), "3",
                new Color(231, 76, 60), "📝"));
        contentPanel.add(createDashboardCard(
                langManager.get("student.level"), langManager.get("student.level") + " 3",
                new Color(52, 73, 94), "🎓"));

        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createCoursesPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {
            langManager.get("course.code"),
            langManager.get("course.name"),
            langManager.get("course.credits"),
            langManager.get("course.professor"),
            langManager.get("grade.status")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{"CS301", "هندسة البرمجيات", "6", "أحمد بن محمد", langManager.get("grade.in_progress")});
        model.addRow(new Object[]{"CS302", "قواعد البيانات المتقدمة", "6", "فاطمة الزهراء", langManager.get("grade.in_progress")});
        model.addRow(new Object[]{"CS303", "الذكاء الاصطناعي", "5", "كريم بن علي", langManager.get("grade.in_progress")});

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createGradesPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel(langManager.get("menu.grades"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));

        pdfButton = new JButton(langManager.get("grade.generate_pdf"));
        pdfButton.setBackground(new Color(231, 76, 60));
        pdfButton.setForeground(Color.WHITE);
        pdfButton.setFocusPainted(false);
        pdfButton.addActionListener(e -> generatePDF());

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(pdfButton, BorderLayout.EAST);

        String[] columns = {
            langManager.get("course.name"),
            langManager.get("grade.midterm"),
            langManager.get("grade.final"),
            langManager.get("grade.total"),
            langManager.get("grade.status")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{
            "هندسة البرمجيات", "15.5", "16.0", "15.75", langManager.get("grade.passed")
        });
        model.addRow(new Object[]{
            "قواعد البيانات المتقدمة", "14.0", "15.5", "14.75", langManager.get("grade.passed")
        });
        model.addRow(new Object[]{
            "الذكاء الاصطناعي", "16.0", "17.0", "16.5", langManager.get("grade.passed")
        });

        JTable table = createStyledTable(model);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected && column == 4) {
                    String status = (String) value;
                    if (langManager.get("grade.passed").equals(status)) {
                        c.setBackground(new Color(200, 255, 200));
                    } else if (langManager.get("grade.failed").equals(status)) {
                        c.setBackground(new Color(255, 200, 200));
                    } else {
                        c.setBackground(Color.WHITE);
                    }
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createSchedulePanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {
            langManager.get("schedule.day"),
            langManager.get("schedule.time"),
            langManager.get("course.name"),
            langManager.get("schedule.room"),
            langManager.get("course.professor")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{
            langManager.get("day.sunday"), "08:00 - 10:00", "هندسة البرمجيات", "A101", "أحمد بن محمد"
        });
        model.addRow(new Object[]{
            langManager.get("day.sunday"), "10:30 - 12:30", "قواعد البيانات", "B202", "فاطمة الزهراء"
        });
        model.addRow(new Object[]{
            langManager.get("day.monday"), "13:00 - 15:00", "الذكاء الاصطناعي", "C303", "كريم بن علي"
        });

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAttendancePanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {
            langManager.get("course.name"),
            langManager.get("attendance.date"),
            langManager.get("schedule.time"),
            langManager.get("attendance.status"),
            langManager.get("attendance.notes")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{
            "هندسة البرمجيات", "2024-10-20", "08:00", langManager.get("attendance.present"), ""
        });
        model.addRow(new Object[]{
            "هندسة البرمجيات", "2024-10-22", "08:00", langManager.get("attendance.present"), ""
        });
        model.addRow(new Object[]{
            "هندسة البرمجيات", "2024-10-24", "08:00", langManager.get("attendance.late"), "تأخر 10 دقائق"
        });

        JTable table = createStyledTable(model);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected && column == 3) {
                    String status = (String) value;
                    if (langManager.get("attendance.present").equals(status)) {
                        c.setBackground(new Color(200, 255, 200));
                    } else if (langManager.get("attendance.absent").equals(status)) {
                        c.setBackground(new Color(255, 200, 200));
                    } else if (langManager.get("attendance.late").equals(status)) {
                        c.setBackground(new Color(255, 255, 200));
                    } else {
                        c.setBackground(Color.WHITE);
                    }
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        statsPanel.setBackground(Color.WHITE);
        statsPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        statsPanel.add(createStatLabel(
                langManager.get("attendance.total_classes") + ": 20",
                new Color(52, 73, 94))
        );
        statsPanel.add(createStatLabel(
                langManager.get("attendance.present") + ": 18",
                new Color(46, 204, 113))
        );
        statsPanel.add(createStatLabel(
                langManager.get("attendance.absent") + ": 1",
                new Color(231, 76, 60))
        );
        statsPanel.add(createStatLabel(
                langManager.get("attendance.rate") + ": 92%",
                new Color(52, 152, 219))
        );

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(statsPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createProfilePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(236, 240, 241));

        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBackground(new Color(236, 240, 241));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JPanel profileCard = new JPanel();
        profileCard.setLayout(new BoxLayout(profileCard, BoxLayout.Y_AXIS));
        profileCard.setBackground(Color.WHITE);
        profileCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199), 1),
                BorderFactory.createEmptyBorder(30, 40, 30, 40)
        ));

        JLabel titleLabel = new JLabel(langManager.get("menu.profile"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 28));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        profileCard.add(titleLabel);
        profileCard.add(Box.createRigidArea(new Dimension(0, 30)));

        JLabel avatarLabel = new JLabel("👤");
        avatarLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 80));
        avatarLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        profileCard.add(avatarLabel);
        profileCard.add(Box.createRigidArea(new Dimension(0, 20)));

        addProfileField(profileCard, langManager.get("student.name"), "خالد بن عمر");
        addProfileField(profileCard, langManager.get("student.registration_number"), "2021-CS-001");
        addProfileField(profileCard, langManager.get("student.department"), "علوم الحاسوب");
        addProfileField(profileCard, langManager.get("student.level"), langManager.get("student.level") + " الثالثة");
        addProfileField(profileCard, "البريد الإلكتروني", "student001@university.dz");
        addProfileField(profileCard, "الهاتف", "0555 12 34 56");

        contentPanel.add(profileCard);
        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorDashboard() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(52, 73, 94));
        headerPanel.setPreferredSize(new Dimension(0, 70));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        professorWelcomeLabel = new JLabel(langManager.get("professor.dashboard"));
        professorWelcomeLabel.setFont(new Font("Arial", Font.BOLD, 24));
        professorWelcomeLabel.setForeground(Color.WHITE);

        JButton logoutBtn = createLogoutButton();

        headerPanel.add(professorWelcomeLabel, BorderLayout.WEST);
        headerPanel.add(logoutBtn, BorderLayout.EAST);

        JPanel contentPanel = new JPanel(new GridLayout(2, 2, 20, 20));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        contentPanel.add(createDashboardCard(
                langManager.get("info.courses_teaching"), "4",
                new Color(230, 126, 34), "📚"));
        contentPanel.add(createDashboardCard(
                langManager.get("info.total_students"), "120",
                new Color(26, 188, 156), "👥"));
        contentPanel.add(createDashboardCard(
                langManager.get("info.upcoming_exams"), "3",
                new Color(231, 76, 60), "📝"));
        contentPanel.add(createDashboardCard(
                langManager.get("info.pending_assignments"), "15",
                new Color(149, 165, 166), "📋"));

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAdminDashboard() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(52, 73, 94));
        headerPanel.setPreferredSize(new Dimension(0, 70));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        adminWelcomeLabel = new JLabel(langManager.get("admin.dashboard"));
        adminWelcomeLabel.setFont(new Font("Arial", Font.BOLD, 24));
        adminWelcomeLabel.setForeground(Color.WHITE);

        JButton logoutBtn = createLogoutButton();

        headerPanel.add(adminWelcomeLabel, BorderLayout.WEST);
        headerPanel.add(logoutBtn, BorderLayout.EAST);

        JPanel contentPanel = new JPanel(new GridLayout(2, 3, 20, 20));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        contentPanel.add(createDashboardCard("إجمالي الطلاب", "850", new Color(52, 152, 219), "🎓"));
        contentPanel.add(createDashboardCard("إجمالي الأساتذة", "45", new Color(46, 204, 113), "👨‍🏫"));
        contentPanel.add(createDashboardCard("إجمالي المواد", "120", new Color(155, 89, 182), "📚"));
        contentPanel.add(createDashboardCard("الأقسام", "8", new Color(241, 196, 15), "🏛️"));
        contentPanel.add(createDashboardCard("الفصول الدراسية", "35", new Color(231, 76, 60), "🏫"));
        contentPanel.add(createDashboardCard("المستخدمين النشطين", "895", new Color(52, 73, 94), "👥"));

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private JButton createLogoutButton() {
        JButton btn = new JButton(langManager.get("app.logout"));
        btn.setBackground(new Color(231, 76, 60));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.addActionListener(e -> handleLogout());
        return btn;
    }

    private JPanel createDashboardCard(String title, String value, Color color, String emoji) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        JPanel headerPanel = new JPanel(new FlowLayout(
                langManager.isRTL() ? FlowLayout.RIGHT : FlowLayout.LEFT
        ));
        headerPanel.setBackground(color);

        JLabel emojiLabel = new JLabel(emoji);
        emojiLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
        emojiLabel.setForeground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setForeground(Color.WHITE);

        headerPanel.add(titleLabel);
        headerPanel.add(Box.createRigidArea(new Dimension(10, 0)));
        headerPanel.add(emojiLabel);

        JLabel valueLabel = new JLabel(value, SwingConstants.CENTER);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 36));
        valueLabel.setForeground(color);

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);

        return card;
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.setRowHeight(35);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.getTableHeader().setBackground(new Color(52, 73, 94));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(52, 152, 219));
        table.setSelectionForeground(Color.WHITE);

        table.setComponentOrientation(
                langManager.isRTL()
                ? ComponentOrientation.RIGHT_TO_LEFT
                : ComponentOrientation.LEFT_TO_RIGHT
        );

        return table;
    }

    private JLabel createStatLabel(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 16));
        label.setForeground(color);
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        return label;
    }

    private void addProfileField(JPanel panel, String label, String value) {
        JPanel fieldPanel = new JPanel(new FlowLayout(
                langManager.isRTL() ? FlowLayout.RIGHT : FlowLayout.LEFT
        ));
        fieldPanel.setBackground(Color.WHITE);
        fieldPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel labelComp = new JLabel(label + ":");
        labelComp.setFont(new Font("Arial", Font.BOLD, 14));
        labelComp.setPreferredSize(new Dimension(150, 25));

        JLabel valueComp = new JLabel(value);
        valueComp.setFont(new Font("Arial", Font.PLAIN, 14));
        valueComp.setPreferredSize(new Dimension(250, 25));

        fieldPanel.add(valueComp);
        fieldPanel.add(labelComp);

        panel.add(fieldPanel);
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        // === VALIDATION ===
        if (username.isEmpty() || password.isEmpty()) {
            showError(langManager.get("login.empty"));
            return;
        }

        if (!ValidationUtils.isValidUsername(username)) {
            showError(langManager.get("msg.invalid_input"));
            return;
        }

        // === UI LOCK ===
        lockLoginUI(true, langManager.get("login.connecting"));

        // === REMOTE CALL ===
        networkManager.login(username, password)
                .thenAccept(response -> SwingUtilities.invokeLater(() -> {
            try {
                processLoginResponse(response);
            } catch (Exception ex) {
                showError(langManager.get("msg.error") + ": " + ex.getMessage());
                lockLoginUI(false, langManager.get("login.button"));
            }
        }))
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() -> {
                        String msg = ex.getMessage() != null ? ex.getMessage() : langManager.get("msg.connection_error");
                        showError(langManager.get("msg.connection_error") + " : " + msg);
                        lockLoginUI(false, langManager.get("login.button"));
                    });
                    return null;
                });
    }
    
    // في UniversityClient - تحديث دالة processLoginResponse
    private void processLoginResponse(Map<String, Object> response) {
        if (response == null) {
            showError(langManager.get("msg.connection_error"));
            lockLoginUI(false, langManager.get("login.button"));
            return;
        }

        // تحقق من أن الرد يحتوي على البيانات الأساسية
        if (!response.containsKey("status")) {
            System.err.println("⚠ رد بدون حالة من الخادم: " + response);
            showError(langManager.get("msg.connection_error"));
            lockLoginUI(false, langManager.get("login.button"));
            return;
        }

        String status = response.get("status").toString();

        if (status.equalsIgnoreCase("SUCCESS")) {
            // تحقق من وجود بيانات المستخدم
            if (!response.containsKey("userData")) {
                System.err.println("⚠ نجاح تسجيل الدخول ولكن بدون بيانات المستخدم: " + response);
                showError("بيانات المستخدم غير متوفرة");
                lockLoginUI(false, langManager.get("login.button"));
                return;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> userData = (Map<String, Object>) response.get("userData");

            boolean ok = sessionManager.startSession(userData);
            if (!ok) {
                showError(langManager.get("msg.operation_failed"));
                lockLoginUI(false, langManager.get("login.button"));
                return;
            }

            showSuccess(langManager.get("login.success") + " " + sessionManager.getCurrentUserName());
            sessionManager.updateActivity();
            applyLanguageDirection();
            navigateToDashboard();

        } else {
            // فشل تسجيل الدخول
            String serverMessage = (String) response.get("message");
            String finalMessage = (serverMessage != null && !serverMessage.trim().isEmpty())
                    ? translateServerError(serverMessage)
                    : langManager.get("login.failed");

            showError(finalMessage);
            lockLoginUI(false, langManager.get("login.button"));
        }
    }

    /*private void processLoginResponse(Map<String, Object> response) {
        if (response == null) {
            showError(langManager.get("msg.connection_error"));
            lockLoginUI(false, langManager.get("login.button"));
            return;
        }

        Object statusObj = response.get("status");
        if (statusObj == null) {
            showError(langManager.get("msg.error"));
            lockLoginUI(false, langManager.get("login.button"));
            return;
        }

        String status = statusObj.toString();

        if (status.equalsIgnoreCase("SUCCESS")) {
            boolean ok = sessionManager.startSession(response);
            if (!ok) {
                showError(langManager.get("msg.operation_failed"));
                lockLoginUI(false, langManager.get("login.button"));
                return;
            }

            // نجاح كامل
            showSuccess(langManager.get("login.success") + " " + sessionManager.getCurrentUserName());
            sessionManager.updateActivity();

            // دعم RTL تلقائياً
            applyLanguageDirection();

            navigateToDashboard();
            return;
        }

        // --------------- FAILURE -----------------
        String serverMessage = (String) response.get("message");
        String finalMessage = (serverMessage != null && !serverMessage.trim().isEmpty())
                ? translateServerError(serverMessage)
                : langManager.get("login.failed");

        showError(finalMessage);
        lockLoginUI(false, langManager.get("login.button"));
    }*/
    private String translateServerError(String serverMessage) {
        switch (serverMessage.toUpperCase()) {
            case "INVALID_PASSWORD":
                return langManager.get("login.failed");
            case "USER_NOT_FOUND":
                return langManager.get("login.failed");
            case "ACCOUNT_DISABLED":
                return langManager.get("msg.operation_failed");
            case "SESSION_EXPIRED":
                return langManager.get("msg.session_expired");
            default:
                return serverMessage;
        }
    }

    private void lockLoginUI(boolean lock, String text) {
        loginButton.setEnabled(!lock);
        loginButton.setText(text);

        usernameField.setEnabled(!lock);
        passwordField.setEnabled(!lock);
    }

    private void applyLanguageDirection() {
        if (langManager.isRTL()) {
            getRootPane().applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        } else {
            getRootPane().applyComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        }
    }

    private void navigateToDashboard() {
        String userRole = sessionManager.getUserRole();
        switch (userRole) {
            case "STUDENT":
                cardLayout.show(mainPanel, "STUDENT_DASHBOARD");
                break;
            case "PROFESSOR":
                cardLayout.show(mainPanel, "PROFESSOR_DASHBOARD");
                break;
            case "ADMIN":
                cardLayout.show(mainPanel, "ADMIN_DASHBOARD");
                break;
            default:
                showError("دور غير معروف: " + userRole);
                return;
        }
    }

    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                langManager.get("msg.confirm"),
                langManager.get("app.logout"),
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            performLogout();
        }
    }

    private void forceLogout() {
        performLogout();
    }

    private void performLogout() {
        networkManager.logout().thenAccept(response -> {
            sessionManager.endSession();
            clearSensitiveData();
            SwingUtilities.invokeLater(() -> {
                usernameField.setText("");
                passwordField.setText("");
                cardLayout.show(mainPanel, "LOGIN");
                dataCache.clear();
            });
        });
    }

    private void clearSensitiveData() {
        if (passwordField != null) {
            passwordField.setText("");
        }
        // مسح أي بيانات حساسة أخرى من الذاكرة
        System.gc();
    }

    private void generatePDF() {
        try {
            StudentTranscriptData data = new StudentTranscriptData();
            data.studentName = "خالد بن عمر";
            data.registrationNumber = "2021-CS-001";
            data.department = "علوم الحاسوب";
            data.level = 3;
            data.academicYear = Config.CURRENT_ACADEMIC_YEAR;
            data.semester = Config.CURRENT_SEMESTER;

            CourseGrade grade1 = new CourseGrade();
            grade1.courseCode = "CS301";
            grade1.courseName = "هندسة البرمجيات";
            grade1.credits = 6;
            grade1.midterm = 15.5;
            grade1.finalExam = 16.0;
            grade1.total = 15.75;
            data.grades.add(grade1);

            CourseGrade grade2 = new CourseGrade();
            grade2.courseCode = "CS302";
            grade2.courseName = "قواعد البيانات المتقدمة";
            grade2.credits = 6;
            grade2.midterm = 14.0;
            grade2.finalExam = 15.5;
            grade2.total = 14.75;
            data.grades.add(grade2);

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setSelectedFile(new File("transcript_" + data.registrationNumber + ".pdf"));

            int result = fileChooser.showSaveDialog(this);
            if (result == JFileChooser.APPROVE_OPTION) {
                String outputPath = fileChooser.getSelectedFile().getAbsolutePath();

                PDFGenerator pdfGen = new PDFGenerator();
                if (pdfGen.generateTranscript(data, outputPath)) {
                    showSuccess(langManager.get("msg.success"));
                } else {
                    showError(langManager.get("msg.error"));
                }
            }

        } catch (Exception e) {
            showError(langManager.get("msg.error") + ": " + e.getMessage());
        }
    }

    private void showSuccess(String message) {
        JOptionPane.showMessageDialog(this, message,
                langManager.get("msg.success"), JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message,
                langManager.get("msg.error"), JOptionPane.ERROR_MESSAGE);
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message,
                langManager.get("msg.warning", "تحذير"), JOptionPane.WARNING_MESSAGE);
    }

    private void confirmAndShutdown() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "هل أنت متأكد من رغبتك في إغلاق التطبيق؟",
                "تأكيد الإغلاق",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            safeShutdown();
        }
    }

    /**
     * إغلاق آمن للتطبيق
     */
    private void safeShutdown() {
        if (isShuttingDown.getAndSet(true)) {
            return; // منع التنفيذ المزدوج
        }

        System.out.println("بدء الإغلاق الآمن للتطبيق...");

        // إلغاء المؤقتات
        cleanupTimers();

        // تسجيل الخروج إذا كان مستخدم مسجل الدخول
        if (sessionManager.isLoggedIn()) {
            try {
                networkManager.logout().get(3, TimeUnit.SECONDS);
            } catch (Exception e) {
                System.err.println("تحذير: فشل في تسجيل الخروج - " + e.getMessage());
            }
        }

        // إنهاء الجلسة
        sessionManager.endSession();

        // إغلاق اتصال الشبكة
        networkManager.closeConnection();

        // تنظيف البيانات
        cleanupData();

        System.out.println("تم الإغلاق الآمن للتطبيق");
        System.exit(0);
    }

    private void cleanupTimers() {
        if (healthTimer != null) {
            healthTimer.cancel();
            healthTimer.purge();
        }
        if (backupTimer != null) {
            backupTimer.cancel();
            backupTimer.purge();
        }
        if (sessionTimer != null) {
            sessionTimer.cancel();
            sessionTimer.purge();
        }
    }

    private void cleanupData() {
        if (dataCache != null) {
            dataCache.clear();
        }
        clearSensitiveData();
        langManager.unregisterComponent(this);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

                UniversityClient client = new UniversityClient();
                client.setVisible(true);

            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "فشل في بدء التطبيق: " + e.getMessage()
                        + "\n\nتفاصيل الخطأ:\n" + e.toString(),
                        "خطأ في بدء التطبيق",
                        JOptionPane.ERROR_MESSAGE);
                e.printStackTrace();
                System.exit(1);
            }
        });
    }
}
