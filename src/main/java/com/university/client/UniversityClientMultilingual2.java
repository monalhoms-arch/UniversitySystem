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
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.*;

/**
 * واجهة المستخدم للنظام الجامعي متعدد اللغات - الإصدار الكامل
 */
public class UniversityClientMultilingual2 extends JFrame implements Translatable {

    private static final Logger logger = Logger.getLogger(UniversityClientMultilingual2.class.getName());

    // مديرو النظام
    private NetworkManager networkManager;
    private SessionManager sessionManager;
    private LanguageManager langManager;

    // مكونات الواجهة
    private JPanel mainPanel;
    private CardLayout cardLayout;
    private JComboBox<String> languageSelector;

    // مكونات تسجيل الدخول
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JLabel titleLabel, usernameLabel, passwordLabel, subtitleLabel;

    // مكونات لوحات التحكم
    private JTabbedPane studentTabs;
    private JTabbedPane professorTabs;
    private JTabbedPane adminTabs;
    private JLabel studentWelcomeLabel, professorWelcomeLabel, adminWelcomeLabel;
    private JButton pdfButton;

    // إدارة النظام
    private ScheduledExecutorService systemScheduler;
    private ScheduledFuture<?> healthMonitor;
    private ScheduledFuture<?> sessionMonitor;
    private ScheduledFuture<?> backupTask;
    private Map<String, Object> dataCache;
    private AtomicBoolean isShuttingDown = new AtomicBoolean(false);
    private AtomicBoolean isInitialized = new AtomicBoolean(false);

    public UniversityClientMultilingual2() {
        setupLogging();
        logger.info("بدء تهيئة تطبيق العميل متعدد اللغات...");

        if (!initializeSystemSequentially()) {
            showFatalErrorAndExit("فشل في تهيئة النظام");
            return;
        }

        initializeUI();
        isInitialized.set(true);
        logger.info("تم تهيئة تطبيق العميل متعدد اللغات بنجاح");
    }

    private boolean initializeSystemSequentially() {
        try {
            logger.info("المرحلة 1: تهيئة الإعدادات...");
            if (!Config.initializeApplication()) {
                logger.severe("فشل في تهيئة إعدادات التطبيق");
                return false;
            }

            logger.info("المرحلة 2: تهيئة مدير اللغة...");
            this.langManager = LanguageManager.getInstance();
            if (langManager == null) {
                logger.severe("فشل في تهيئة مدير اللغة");
                return false;
            }

            logger.info("المرحلة 3: تهيئة مدير الشبكة...");
            this.networkManager = NetworkManager.getInstance();
            if (networkManager == null) {
                logger.severe("فشل في تهيئة مدير الشبكة");
                return false;
            }

            logger.info("المرحلة 4: تهيئة مدير الجلسة...");
            this.sessionManager = SessionManager.getInstance();
            if (sessionManager == null) {
                logger.severe("فشل في تهيئة مدير الجلسة");
                return false;
            }

            logger.info("المرحلة 5: تهيئة نظام المؤقتات...");
            this.systemScheduler = Executors.newScheduledThreadPool(3, r -> {
                Thread t = new Thread(r, "System-Scheduler");
                t.setDaemon(true);
                return t;
            });

            logger.info("المرحلة 6: تهيئة الكاش...");
            this.dataCache = new ConcurrentHashMap<>();

            langManager.registerComponent(this);
            logger.info("✓ تم تهيئة جميع مكونات النظام بنجاح");
            return true;

        } catch (Exception e) {
            logger.log(Level.SEVERE, "فشل في تهيئة النظام", e);
            return false;
        }
    }

    private void setupLogging() {
        try {
            Logger rootLogger = Logger.getLogger("");
            Handler[] handlers = rootLogger.getHandlers();
            for (Handler handler : handlers) {
                rootLogger.removeHandler(handler);
            }

            ConsoleHandler consoleHandler = new ConsoleHandler();
            consoleHandler.setFormatter(new SimpleFormatter() {
                @Override
                public String format(LogRecord record) {
                    return String.format("[%1$tT] [%2$-7s] %3$s %n",
                            new Date(record.getMillis()),
                            record.getLevel().getLocalizedName(),
                            record.getMessage());
                }
            });
            rootLogger.addHandler(consoleHandler);
            rootLogger.setLevel(Level.INFO);

        } catch (Exception e) {
            System.err.println("فشل في إعداد نظام التسجيل: " + e.getMessage());
        }
    }

    private void startSystemTimers() {
        if (systemScheduler == null || systemScheduler.isShutdown()) {
            logger.warning("محاولة بدء مؤقتات بعد إغلاقها");
            return;
        }

        try {
            healthMonitor = systemScheduler.scheduleAtFixedRate(
                    this::checkSystemHealth, 5, 60, TimeUnit.SECONDS
            );

            sessionMonitor = systemScheduler.scheduleAtFixedRate(
                    this::checkSessionTimeout, 10, 30, TimeUnit.SECONDS
            );

            if (Config.isDebugMode()) {
                backupTask = systemScheduler.scheduleAtFixedRate(
                        this::createBackup, 1, 24, TimeUnit.HOURS
                );
            }

            logger.info("✓ تم بدء جميع مؤقتات النظام بنجاح");

        } catch (Exception e) {
            logger.log(Level.SEVERE, "فشل في بدء مؤقتات النظام", e);
        }
    }

    private void checkSystemHealth() {
        try {
            if (!isInitialized.get() || isShuttingDown.get()) {
                return;
            }

            boolean isLoggedIn = sessionManager != null && sessionManager.isLoggedIn();
            boolean isConnected = networkManager != null && networkManager.isConnected();

            if (isLoggedIn && !isConnected) {
                logger.warning("⚠ فقد الاتصال بالخادم أثناء الجلسة النشطة");
                SwingUtilities.invokeLater(() -> {
                    showWarning("فقد الاتصال بالخادم. جاري إعادة الاتصال...");
                    if (networkManager != null) {
                        networkManager.reconnect();
                    }
                });
            }

            if (Config.isDebugMode()) {
                Map<String, Object> stats = networkManager.getConnectionStats();
                logger.info("📊 إحصائيات الاتصال: " + stats);
            }

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ في مراقبة الصحة", e);
        }
    }

    private void checkSessionTimeout() {
        try {
            if (!isInitialized.get() || isShuttingDown.get()) {
                return;
            }

            if (sessionManager == null) {
                logger.warning("مدير الجلسة غير متوفر أثناء الفحص");
                return;
            }

            if (!sessionManager.isLoggedIn()) {
                return;
            }

            if (sessionManager.isSessionExpired()) {
                logger.info("⚠ اكتشاف جلسة منتهية، إجبار تسجيل الخروج...");
                SwingUtilities.invokeLater(() -> {
                    showWarning(langManager.get("msg.session_expired"));
                    forceLogout();
                });
            }

            if (Config.isDebugMode()) {
                long remaining = sessionManager.getRemainingSessionTime();
                if (remaining < 5) {
                    logger.info("⚠ تحذير: الجلسة ستنتهي خلال " + remaining + " دقيقة");
                }
            }

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ في فحص الجلسة", e);
        }
    }

    private void createBackup() {
        try {
            String timestamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String backupDir = "backups";
            File backupDirectory = new File(backupDir);
            if (!backupDirectory.exists() && !backupDirectory.mkdirs()) {
                logger.warning("فشل في إنشاء مجلد النسخ الاحتياطي");
                return;
            }

            File configFile = new File("config.properties");
            if (configFile.exists()) {
                java.nio.file.Files.copy(
                        configFile.toPath(),
                        new File(backupDir + "/config_backup_" + timestamp + ".properties").toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );
                logger.info("✓ تم إنشاء نسخة احتياطية: " + timestamp);
            }

        } catch (Exception e) {
            logger.log(Level.WARNING, "فشل في إنشاء نسخة احتياطية", e);
        }
    }

    private void initializeUI() {
        setTitle(langManager.get("app.name"));
        setSize(Config.getWindowWidth(), Config.getWindowHeight());
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);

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
        startSystemTimers();

        logger.info("✓ تم تهيئة واجهة المستخدم بنجاح");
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

        professorTabs = new JTabbedPane(
                langManager.isRTL() ? JTabbedPane.RIGHT : JTabbedPane.LEFT
        );
        professorTabs.setFont(new Font("Arial", Font.BOLD, 14));

        professorTabs.addTab(langManager.get("menu.home"), createProfessorHomePanel());
        professorTabs.addTab(langManager.get("menu.courses"), createProfessorCoursesPanel());
        professorTabs.addTab(langManager.get("menu.grades"), createProfessorGradesPanel());
        professorTabs.addTab(langManager.get("menu.attendance"), createProfessorAttendancePanel());

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(professorTabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorHomePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(236, 240, 241));

        JPanel contentPanel = new JPanel(new GridLayout(2, 2, 20, 20));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        contentPanel.setBackground(new Color(236, 240, 241));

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

        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorCoursesPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {
            langManager.get("course.code"),
            langManager.get("course.name"),
            langManager.get("course.credits"),
            langManager.get("course.students_count"),
            langManager.get("grade.status")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{"CS301", "هندسة البرمجيات", "6", "45", langManager.get("grade.in_progress")});
        model.addRow(new Object[]{"CS302", "قواعد البيانات المتقدمة", "6", "38", langManager.get("grade.in_progress")});
        model.addRow(new Object[]{"MATH201", "الرياضيات المتقدمة", "5", "52", langManager.get("grade.in_progress")});

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorGradesPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel(langManager.get("professor.grade_management"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));

        JButton addGradeBtn = new JButton(langManager.get("grade.add_grade"));
        addGradeBtn.setBackground(new Color(46, 204, 113));
        addGradeBtn.setForeground(Color.WHITE);
        addGradeBtn.setFocusPainted(false);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(addGradeBtn, BorderLayout.EAST);

        String[] columns = {
            langManager.get("student.registration_number"),
            langManager.get("student.name"),
            langManager.get("course.name"),
            langManager.get("grade.midterm"),
            langManager.get("grade.final"),
            langManager.get("grade.total")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{"2021-CS-001", "خالد بن عمر", "هندسة البرمجيات", "15.5", "16.0", "15.75"});
        model.addRow(new Object[]{"2021-CS-002", "سارة أحمد", "هندسة البرمجيات", "14.0", "15.5", "14.75"});
        model.addRow(new Object[]{"2021-CS-003", "محمد كريم", "هندسة البرمجيات", "16.0", "17.0", "16.5"});

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorAttendancePanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel(langManager.get("professor.attendance_management"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));

        JButton markAttendanceBtn = new JButton(langManager.get("attendance.mark"));
        markAttendanceBtn.setBackground(new Color(52, 152, 219));
        markAttendanceBtn.setForeground(Color.WHITE);
        markAttendanceBtn.setFocusPainted(false);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(markAttendanceBtn, BorderLayout.EAST);

        String[] columns = {
            langManager.get("student.registration_number"),
            langManager.get("student.name"),
            langManager.get("attendance.date"),
            langManager.get("attendance.status")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{"2021-CS-001", "خالد بن عمر", "2024-10-20", langManager.get("attendance.present")});
        model.addRow(new Object[]{"2021-CS-002", "سارة أحمد", "2024-10-20", langManager.get("attendance.absent")});
        model.addRow(new Object[]{"2021-CS-003", "محمد كريم", "2024-10-20", langManager.get("attendance.present")});

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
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

        adminTabs = new JTabbedPane(
                langManager.isRTL() ? JTabbedPane.RIGHT : JTabbedPane.LEFT
        );
        adminTabs.setFont(new Font("Arial", Font.BOLD, 14));

        adminTabs.addTab(langManager.get("menu.home"), createAdminHomePanel());
        adminTabs.addTab(langManager.get("admin.users"), createAdminUsersPanel());
        adminTabs.addTab(langManager.get("admin.courses"), createAdminCoursesPanel());
        adminTabs.addTab(langManager.get("admin.reports"), createAdminReportsPanel());

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(adminTabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAdminHomePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(236, 240, 241));

        JPanel contentPanel = new JPanel(new GridLayout(2, 3, 20, 20));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        contentPanel.setBackground(new Color(236, 240, 241));

        contentPanel.add(createDashboardCard("إجمالي الطلاب", "850", new Color(52, 152, 219), "🎓"));
        contentPanel.add(createDashboardCard("إجمالي الأساتذة", "45", new Color(46, 204, 113), "👨‍🏫"));
        contentPanel.add(createDashboardCard("إجمالي المواد", "120", new Color(155, 89, 182), "📚"));
        contentPanel.add(createDashboardCard("الأقسام", "8", new Color(241, 196, 15), "🏛️"));
        contentPanel.add(createDashboardCard("الفصول الدراسية", "35", new Color(231, 76, 60), "🏫"));
        contentPanel.add(createDashboardCard("المستخدمين النشطين", "895", new Color(52, 73, 94), "👥"));

        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAdminUsersPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel(langManager.get("admin.user_management"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addUserBtn = new JButton(langManager.get("admin.add_user"));
        addUserBtn.setBackground(new Color(46, 204, 113));
        addUserBtn.setForeground(Color.WHITE);
        addUserBtn.setFocusPainted(false);

        JButton editUserBtn = new JButton(langManager.get("admin.edit_user"));
        editUserBtn.setBackground(new Color(52, 152, 219));
        editUserBtn.setForeground(Color.WHITE);
        editUserBtn.setFocusPainted(false);

        JButton deleteUserBtn = new JButton(langManager.get("admin.delete_user"));
        deleteUserBtn.setBackground(new Color(231, 76, 60));
        deleteUserBtn.setForeground(Color.WHITE);
        deleteUserBtn.setFocusPainted(false);

        buttonPanel.add(addUserBtn);
        buttonPanel.add(editUserBtn);
        buttonPanel.add(deleteUserBtn);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(buttonPanel, BorderLayout.EAST);

        String[] columns = {
            langManager.get("user.id"),
            langManager.get("user.name"),
            langManager.get("user.role"),
            langManager.get("user.email"),
            langManager.get("user.status")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{"U001", "خالد بن عمر", langManager.get("user.role_student"), "student001@university.dz", langManager.get("user.active")});
        model.addRow(new Object[]{"P001", "أحمد بن محمد", langManager.get("user.role_professor"), "prof.ahmed@university.dz", langManager.get("user.active")});
        model.addRow(new Object[]{"A001", "مدير النظام", langManager.get("user.role_admin"), "admin@university.dz", langManager.get("user.active")});

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAdminCoursesPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel(langManager.get("admin.course_management"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addCourseBtn = new JButton(langManager.get("admin.add_course"));
        addCourseBtn.setBackground(new Color(46, 204, 113));
        addCourseBtn.setForeground(Color.WHITE);
        addCourseBtn.setFocusPainted(false);

        JButton editCourseBtn = new JButton(langManager.get("admin.edit_course"));
        editCourseBtn.setBackground(new Color(52, 152, 219));
        editCourseBtn.setForeground(Color.WHITE);
        editCourseBtn.setFocusPainted(false);

        buttonPanel.add(addCourseBtn);
        buttonPanel.add(editCourseBtn);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(buttonPanel, BorderLayout.EAST);

        String[] columns = {
            langManager.get("course.code"),
            langManager.get("course.name"),
            langManager.get("course.credits"),
            langManager.get("course.department"),
            langManager.get("course.professor"),
            langManager.get("course.students_count")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        model.addRow(new Object[]{"CS301", "هندسة البرمجيات", "6", "علوم الحاسوب", "أحمد بن محمد", "45"});
        model.addRow(new Object[]{"CS302", "قواعد البيانات المتقدمة", "6", "علوم الحاسوب", "فاطمة الزهراء", "38"});
        model.addRow(new Object[]{"MATH201", "الرياضيات المتقدمة", "5", "الرياضيات", "كريم بن علي", "52"});

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAdminReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel(langManager.get("admin.reports"));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton generateReportBtn = new JButton(langManager.get("admin.generate_report"));
        generateReportBtn.setBackground(new Color(155, 89, 182));
        generateReportBtn.setForeground(Color.WHITE);
        generateReportBtn.setFocusPainted(false);

        buttonPanel.add(generateReportBtn);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(buttonPanel, BorderLayout.EAST);

        // محتوى التقارير
        JPanel reportsPanel = new JPanel(new GridLayout(2, 2, 20, 20));
        reportsPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        reportsPanel.setBackground(new Color(236, 240, 241));

        reportsPanel.add(createReportCard("تقرير الطلاب", "850 طالب", new Color(52, 152, 219), "📊"));
        reportsPanel.add(createReportCard("تقرير الأساتذة", "45 أستاذ", new Color(46, 204, 113), "👨‍🏫"));
        reportsPanel.add(createReportCard("تقرير المواد", "120 مادة", new Color(241, 196, 15), "📚"));
        reportsPanel.add(createReportCard("التقارير المالية", "شهري", new Color(231, 76, 60), "💰"));

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(reportsPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createReportCard(String title, String value, Color color, String emoji) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setForeground(color);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 24));
        valueLabel.setForeground(color);

        JLabel emojiLabel = new JLabel(emoji);
        emojiLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 36));

        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(Color.WHITE);
        contentPanel.add(titleLabel, BorderLayout.NORTH);
        contentPanel.add(valueLabel, BorderLayout.CENTER);
        contentPanel.add(emojiLabel, BorderLayout.EAST);

        card.add(contentPanel, BorderLayout.CENTER);
        return card;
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

        if (username.isEmpty() || password.isEmpty()) {
            showError(langManager.get("login.empty"));
            return;
        }

        if (!ValidationUtils.isValidUsername(username)) {
            showError(langManager.get("msg.invalid_input"));
            return;
        }

        lockLoginUI(true, langManager.get("login.connecting"));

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

    private void processLoginResponse(Map<String, Object> response) {
        if (response == null) {
            showError(langManager.get("msg.connection_error"));
            lockLoginUI(false, langManager.get("login.button"));
            return;
        }

        try {
            if (!response.containsKey("status")) {
                logger.warning("رد بدون حالة من الخادم: " + response);
                showError(langManager.get("msg.connection_error"));
                lockLoginUI(false, langManager.get("login.button"));
                return;
            }

            String status = Objects.toString(response.get("status"), "");

            if ("SUCCESS".equalsIgnoreCase(status)) {
                handleSuccessfulLogin(response);
            } else {
                handleFailedLogin(response);
            }

        } catch (Exception e) {
            logger.log(Level.SEVERE, "خطأ في معالجة استجابة تسجيل الدخول", e);
            showError(langManager.get("msg.error") + ": " + e.getMessage());
            lockLoginUI(false, langManager.get("login.button"));
        }
    }

    private void handleSuccessfulLogin(Map<String, Object> response) {
        try {
            Object userDataObj = response.get("userData");
            if (!(userDataObj instanceof Map)) {
                throw new IllegalArgumentException("بيانات المستخدم غير صالحة أو مفقودة");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> userData = (Map<String, Object>) userDataObj;

            if (!userData.containsKey("userId") || !userData.containsKey("role")) {
                throw new IllegalArgumentException("بيانات المستخدم غير مكتملة");
            }

            if (!sessionManager.startSession(userData)) {
                throw new IllegalStateException("فشل في بدء الجلسة");
            }

            String welcomeMessage = langManager.get("login.success") + " "
                    + sessionManager.getCurrentUserName();
            showSuccess(welcomeMessage);

            sessionManager.updateActivity();
            applyLanguageDirection();
            navigateToDashboard();

            logger.info("تسجيل دخول ناجح للمستخدم: " + sessionManager.getCurrentUserName());

        } catch (Exception e) {
            logger.log(Level.SEVERE, "فشل في معالجة تسجيل الدخول الناجح", e);
            throw e;
        }
    }

    private void handleFailedLogin(Map<String, Object> response) {
        String serverMessage = Objects.toString(response.get("message"), "");
        String finalMessage = serverMessage.trim().isEmpty()
                ? langManager.get("login.failed")
                : translateServerError(serverMessage);

        showError(finalMessage);
        lockLoginUI(false, langManager.get("login.button"));

        logger.warning("فشل تسجيل الدخول: " + finalMessage);
    }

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
                lockLoginUI(false, langManager.get("login.button"));
                cardLayout.show(mainPanel, "LOGIN");
                dataCache.clear();
            });
        }).exceptionally(ex -> {
            SwingUtilities.invokeLater(() -> {
                lockLoginUI(false, langManager.get("login.button"));
                showError(langManager.get("msg.connection_error") + ": " + ex.getMessage());
            });
            return null;
        });
    }

    private void clearSensitiveData() {
        if (passwordField != null) {
            passwordField.setText("");
            passwordField.setText(generateRandomString(20));
            passwordField.setText("");
        }
        if (usernameField != null) {
            usernameField.setText("");
        }
    }

    private String generateRandomString(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new Random();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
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

    private void safeShutdown() {
        if (isShuttingDown.getAndSet(true)) {
            logger.info("الإغلاق قيد التنفيذ بالفعل...");
            return;
        }

        logger.info("بدء الإغلاق الآمن للتطبيق...");

        try {
            cleanupTimers();

            if (sessionManager != null && sessionManager.isLoggedIn()) {
                performSynchronousLogout();
            }

            if (sessionManager != null) {
                sessionManager.endSession();
            }

            if (networkManager != null) {
                networkManager.closeConnection();
            }

            cleanupData();
            cleanupUI();

            logger.info("✓ تم الإغلاق الآمن للتطبيق بنجاح");

        } catch (Exception e) {
            logger.log(Level.SEVERE, "خطأ أثناء الإغلاق الآمن", e);
        } finally {
            System.exit(0);
        }
    }

    private void performSynchronousLogout() {
        try {
            CompletableFuture<Map<String, Object>> logoutFuture = networkManager.logout();
            logoutFuture.get(3, TimeUnit.SECONDS);
            logger.info("✓ تم تسجيل الخروج من الخادم بنجاح");

        } catch (TimeoutException e) {
            logger.warning("انتهت مهلة تسجيل الخروج - المتابعة بدون تأكيد");
        } catch (Exception e) {
            logger.log(Level.WARNING, "فشل في تسجيل الخروج من الخادم", e);
        }
    }

    private void cleanupTimers() {
        logger.info("تنظيف المؤقتات...");

        try {
            if (healthMonitor != null) {
                healthMonitor.cancel(false);
            }
            if (sessionMonitor != null) {
                sessionMonitor.cancel(false);
            }
            if (backupTask != null) {
                backupTask.cancel(false);
            }

            if (systemScheduler != null && !systemScheduler.isShutdown()) {
                systemScheduler.shutdown();
                try {
                    if (!systemScheduler.awaitTermination(2, TimeUnit.SECONDS)) {
                        systemScheduler.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    systemScheduler.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }

            logger.info("✓ تم تنظيف المؤقتات بنجاح");

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ أثناء تنظيف المؤقتات", e);
        }
    }

    private void cleanupData() {
        logger.info("تنظيف البيانات...");

        try {
            if (dataCache != null) {
                dataCache.clear();
                dataCache = null;
            }

            clearSensitiveFields();

            if (langManager != null) {
                langManager.unregisterComponent(this);
            }

            langManager = null;
            networkManager = null;
            sessionManager = null;

            System.gc();

            logger.info("✓ تم تنظيف البيانات بنجاح");

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ أثناء تنظيف البيانات", e);
        }
    }

    private void clearSensitiveFields() {
        try {
            logger.info("جاري تنظيف الحقول الحساسة...");

            if (passwordField != null) {
                passwordField.setText("xxxxxxxxxxxxxxxxxxxx");
                passwordField.setText("");
            }

            if (usernameField != null) {
                usernameField.setText("");
            }

            logger.info("✓ تم تنظيف الحقول الحساسة");

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ أثناء تنظيف الحقول الحساسة", e);
        }
    }

    private void cleanupUI() {
        logger.info("تنظيف واجهة المستخدم...");

        try {
            if (mainPanel != null) {
                mainPanel.removeAll();
            }

            getContentPane().removeAll();

            logger.info("✓ تم تنظيف واجهة المستخدم بنجاح");

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ أثناء تنظيف واجهة المستخدم", e);
        }
    }

    private void showFatalErrorAndExit(String message) {
        JOptionPane.showMessageDialog(null,
                message + "\n\nسيتم إغلاق التطبيق.",
                "خطأ فادح",
                JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }

    @Override
    public void dispose() {
        safeShutdown();
        super.dispose();
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            Logger.getLogger(UniversityClientMultilingual2.class.getName())
                    .log(Level.SEVERE, "استثناء غير معالج في الخيط: " + thread.getName(), throwable);

            JOptionPane.showMessageDialog(null,
                    "حدث خطأ غير متوقع: " + throwable.getMessage()
                    + "\n\nسيتم إغلاق التطبيق.",
                    "خطأ غير متوقع",
                    JOptionPane.ERROR_MESSAGE);

            System.exit(1);
        });

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                UniversityClientMultilingual2 client = new UniversityClientMultilingual2();
                client.setVisible(true);

            } catch (Exception e) {
                Logger.getLogger(UniversityClientMultilingual2.class.getName())
                        .log(Level.SEVERE, "فشل في بدء التطبيق", e);

                JOptionPane.showMessageDialog(null,
                        "فشل في بدء التطبيق: " + e.getMessage()
                        + "\n\nتفاصيل الخطأ:\n" + e.toString(),
                        "خطأ في بدء التطبيق",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}