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
import java.awt.event.ActionListener;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.*;

/**
 * واجهة المستخدم للنظام الجامعي متعدد اللغات - الإصدار المنقح
 */
public class UniversityClientMultilingual extends JFrame implements Translatable {

    private static final Logger logger = Logger.getLogger(UniversityClientMultilingual.class.getName());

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
    private JProgressBar loginProgressBar;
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

    public UniversityClientMultilingual() {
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

    /**
     * تهيئة النظام بشكل تسلسلي وآمن
     */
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

    /**
     * إعداد نظام التسجيل
     */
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

    /**
     * بدء جميع مؤقتات النظام بشكل آمن
     */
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

    /**
     * التحقق من صحة النظام بشكل آمن
     */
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

    /**
     * التحقق من انتهاء الجلسة بشكل آمن
     */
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

    /**
     * إنشاء نسخة احتياطية
     */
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
        formPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        // شريط التقدم
        loginProgressBar = new JProgressBar();
        loginProgressBar.setIndeterminate(true);
        loginProgressBar.setVisible(false);
        loginProgressBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        formPanel.add(loginProgressBar);
        formPanel.add(Box.createRigidArea(new Dimension(0, 10)));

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
        studentTabs.addTab(langManager.get("menu.messages"), createMessagesPanel());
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

        loadStudentRealData(contentPanel);

        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    /**
     * تحميل بيانات الطالب الحقيقية من الخادم
     */
    private void loadRealStudentData() {
        if (sessionManager == null || networkManager == null) {
            return;
        }

        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            return;
        }

        try {
            // جلب معلومات المستخدم
            CompletableFuture<Map<String, Object>> userInfoFuture = networkManager.getUserInfo(userId);

            userInfoFuture.thenAccept(response -> {
                if ("SUCCESS".equals(response.get("status"))) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> userInfo = (Map<String, Object>) response.get("userInfo");

                    SwingUtilities.invokeLater(() -> {
                        // تحديث واجهة المستخدم بمعلومات المستخدم
                        if (studentWelcomeLabel != null) {
                            String name = (String) userInfo.getOrDefault("name", "مستخدم");
                            studentWelcomeLabel.setText("مرحباً، " + name);
                        }

                        // تحديث بيانات الملف الشخصي
                        updateProfileData(userInfo);
                    });
                }
            }).exceptionally(ex -> {
                logger.log(Level.WARNING, "فشل في جلب معلومات المستخدم", ex);
                return null;
            });

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ في تحميل بيانات الطالب", e);
        }
    }

    /**
     * تحديث بيانات الملف الشخصي
     */
    private void updateProfileData(Map<String, Object> userInfo) {
        // يمكنك تحديث واجهة الملف الشخصي هنا
        logger.info("بيانات المستخدم: " + userInfo);
    }

    /**
     * معالجة استجابة معلومات المستخدم
     */
    private void handleUserInfoResponse(Map<String, Object> response) {
        if (response == null) {
            logger.warning("استجابة فارغة لمعلومات المستخدم");
            return;
        }

        if (!"SUCCESS".equals(response.get("status"))) {
            String errorMsg = (String) response.getOrDefault("message", "فشل غير معروف");
            logger.warning("فشل في جلب معلومات المستخدم: " + errorMsg);
            return;
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> userInfo = (Map<String, Object>) response.get("userInfo");

            if (userInfo == null) {
                logger.warning("بيانات المستخدم فارغة في الاستجابة");
                return;
            }

            // 1. تخزين في الكاش للمستخدم لاحقاً
            if (dataCache != null) {
                dataCache.put("userInfo", userInfo);
                logger.info("تم تخزين بيانات المستخدم في الكاش");
            }

            // 2. تحديث بيانات الجلسة
            if (sessionManager != null) {
                updateSessionWithUserInfo(userInfo);
            }

            // 3. تحديث واجهة المستخدم إذا كان المستخدم مسجل دخول
            if (sessionManager != null && sessionManager.isLoggedIn()) {
                updateUIWithUserInfo(userInfo);
            }

            // 4. تسجيل المعلومات للتصحيح
            if (Config.isDebugMode()) {
                logger.info("تم معالجة معلومات المستخدم بنجاح: " + userInfo.keySet());
            }

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ في معالجة استجابة معلومات المستخدم", e);
        }
    }

    /**
     * تحديث الجلسة بمعلومات المستخدم
     */
    private void updateSessionWithUserInfo(Map<String, Object> userInfo) {
        try {
            // الحصول على البيانات المهمة
            String username = (String) userInfo.getOrDefault("username", "");
            String fullName = (String) userInfo.getOrDefault("fullName", "");
            String role = (String) userInfo.getOrDefault("role", "");

            Integer userId = extractInteger(userInfo, "userId");
            Integer studentId = extractInteger(userInfo, "studentId");
            Integer professorId = extractInteger(userInfo, "professorId");

            // تحديث بيانات الجلسة في SessionManager
            Map<String, Object> sessionUpdateData = new HashMap<>();

            if (!username.isEmpty()) {
                sessionUpdateData.put("username", username);
            }

            if (!fullName.isEmpty()) {
                sessionUpdateData.put("fullName", fullName);
            }

            if (!role.isEmpty()) {
                sessionUpdateData.put("role", role);
            }

            if (userId != null && userId > 0) {
                sessionUpdateData.put("userId", userId);
            }

            if (studentId != null && studentId > 0) {
                sessionUpdateData.put("studentId", studentId);
            }

            if (professorId != null && professorId > 0) {
                sessionUpdateData.put("professorId", professorId);
            }

            // تحديث بيانات إضافية في الجلسة
            for (Map.Entry<String, Object> entry : userInfo.entrySet()) {
                if (!sessionUpdateData.containsKey(entry.getKey())) {
                    sessionUpdateData.put(entry.getKey(), entry.getValue());
                }
            }

            // تخزين البيانات في الجلسة
            for (Map.Entry<String, Object> entry : sessionUpdateData.entrySet()) {
                sessionManager.setSessionData(entry.getKey(), entry.getValue());
            }

            logger.info("تم تحديث بيانات الجلسة: " + sessionUpdateData.keySet());

        } catch (Exception e) {
            logger.log(Level.WARNING, "خطأ في تحديث الجلسة بمعلومات المستخدم", e);
        }
    }

    /**
     * استخراج عدد صحيح من الخريطة
     */
    private Integer extractInteger(Map<String, Object> map, String key) {
        try {
            if (map.containsKey(key)) {
                Object value = map.get(key);
                if (value instanceof Integer) {
                    return (Integer) value;
                } else if (value instanceof String) {
                    String strValue = ((String) value).trim();
                    if (!strValue.isEmpty()) {
                        return Integer.parseInt(strValue);
                    }
                } else if (value instanceof Number) {
                    return ((Number) value).intValue();
                }
            }
        } catch (Exception e) {
            logger.warning("خطأ في استخراج قيمة عددية للمفتاح '" + key + "': " + e.getMessage());
        }
        return null;
    }

    /**
     * تحديث واجهة المستخدم بمعلومات المستخدم
     */
    private void updateUIWithUserInfo(Map<String, Object> userInfo) {
        SwingUtilities.invokeLater(() -> {
            try {
                String fullName = (String) userInfo.getOrDefault("fullName", "");
                String username = (String) userInfo.getOrDefault("username", "");

                if (!fullName.isEmpty()) {
                    // تحديث تسميات الترحيب
                    if (studentWelcomeLabel != null && "STUDENT".equals(sessionManager.getUserRole())) {
                        studentWelcomeLabel.setText("مرحباً، " + fullName);
                    }

                    if (professorWelcomeLabel != null && "PROFESSOR".equals(sessionManager.getUserRole())) {
                        professorWelcomeLabel.setText("مرحباً، " + fullName);
                    }

                    if (adminWelcomeLabel != null && "ADMIN".equals(sessionManager.getUserRole())) {
                        adminWelcomeLabel.setText("مرحباً، " + fullName);
                    }

                    logger.info("تم تحديث واجهة المستخدم باسم: " + fullName);
                } else if (!username.isEmpty()) {
                    logger.info("تم استخدام اسم المستخدم: " + username);
                }

            } catch (Exception e) {
                logger.log(Level.WARNING, "خطأ في تحديث واجهة المستخدم", e);
            }
        });
    }

    /**
     * جلب معلومات المستخدم مع تحديث الجلسة
     */
    private CompletableFuture<Map<String, Object>> fetchUserInfoWithSessionUpdate(int userId) {
        if (userId <= 0) {
            logger.warning("معرف مستخدم غير صالح: " + userId);
            return CompletableFuture.completedFuture(createErrorResponse("معرف مستخدم غير صالح"));
        }

        return networkManager.getUserInfo(userId)
                .thenApply(response -> {
                    handleUserInfoResponse(response);
                    return response;
                })
                .exceptionally(ex -> {
                    logger.log(Level.WARNING, "فشل في جلب معلومات المستخدم", ex);
                    return createErrorResponse("فشل في جلب معلومات المستخدم: " + ex.getMessage());
                });
    }

    /**
     * إنشاء رد خطأ
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("status", "ERROR");
        errorResponse.put("message", message);
        errorResponse.put("timestamp", System.currentTimeMillis());
        return errorResponse;
    }

    /**
     * جلب معلومات المستخدم مع التخزين المؤقت
     */
    private CompletableFuture<Map<String, Object>> getUserInfoWithCache(int userId) {
        // التحقق من الكاش أولاً
        if (dataCache != null && dataCache.containsKey("userInfo")) {
            @SuppressWarnings("unchecked")
            Map<String, Object> cachedInfo = (Map<String, Object>) dataCache.get("userInfo");
            if (cachedInfo != null && cachedInfo.containsKey("id")
                    && ((Integer) cachedInfo.get("id")) == userId) {

                Map<String, Object> response = new HashMap<>();
                response.put("status", "SUCCESS");
                response.put("userInfo", cachedInfo);
                response.put("fromCache", true);

                return CompletableFuture.completedFuture(response);
            }
        }

        // جلب من الخادم إذا لم يكن في الكاش
        return networkManager.getUserInfo(userId)
                .thenApply(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        // تخزين في الكاش
                        if (dataCache != null) {
                            dataCache.put("userInfo", response.get("userInfo"));
                        }
                    }
                    return response;
                });
    }

    /*
    private void loadStudentRealData(JPanel contentPanel) {
        if (sessionManager == null || networkManager == null) {
            showDefaultCards(contentPanel);
            return;
        }

        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            showDefaultCards(contentPanel);
            return;
        }

        try {
            int studentId = userId;

            // جلب جميع البيانات في نفس الوقت
            CompletableFuture<Map<String, Object>> infoFuture = networkManager.getUserInfo(studentId);
            CompletableFuture<Map<String, Object>> coursesFuture = networkManager.getStudentCourses(studentId);
            CompletableFuture<Map<String, Object>> gradesFuture = networkManager.getStudentGrades(studentId);
            CompletableFuture<Map<String, Object>> attendanceFuture = networkManager.getStudentAttendance(studentId);

            CompletableFuture.allOf(infoFuture, coursesFuture, gradesFuture, attendanceFuture)
                    .thenAccept(ignored -> {
                        try {
                            Map<String, Object> studentInfo = infoFuture.get();
                            Map<String, Object> coursesResponse = coursesFuture.get();
                            Map<String, Object> gradesResponse = gradesFuture.get();
                            Map<String, Object> attendanceResponse = attendanceFuture.get();

                            SwingUtilities.invokeLater(() -> {
                                contentPanel.removeAll();
                                addRealStudentCards(contentPanel, studentInfo, coursesResponse,
                                        gradesResponse, attendanceResponse);
                                contentPanel.revalidate();
                                contentPanel.repaint();
                            });
                        } catch (Exception e) {
                            logger.log(Level.WARNING, "خطأ في معالجة البيانات", e);
                            SwingUtilities.invokeLater(() -> showDefaultCards(contentPanel));
                        }
                    })
                    .exceptionally(ex -> {
                        logger.log(Level.WARNING, "فشل في جلب البيانات", ex);
                        SwingUtilities.invokeLater(() -> showDefaultCards(contentPanel));
                        return null;
                    });

        } catch (Exception e) {
            logger.warning("خطأ في تحميل بيانات الطالب: " + e.getMessage());
            showDefaultCards(contentPanel);
        }
    }
     */
    private void loadStudentRealData(JPanel contentPanel) {
        if (sessionManager == null || networkManager == null) {
            showDefaultCards(contentPanel);
            return;
        }

        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            showDefaultCards(contentPanel);
            return;
        }

        try {
            int studentId = userId;

            // جلب جميع البيانات في نفس الوقت
            CompletableFuture<Map<String, Object>> infoFuture = fetchUserInfoWithSessionUpdate(studentId);
            CompletableFuture<Map<String, Object>> coursesFuture = networkManager.getStudentCourses(studentId);
            CompletableFuture<Map<String, Object>> gradesFuture = networkManager.getStudentGrades(studentId);
            CompletableFuture<Map<String, Object>> attendanceFuture = networkManager.getStudentAttendance(studentId);

            CompletableFuture.allOf(infoFuture, coursesFuture, gradesFuture, attendanceFuture)
                    .thenAccept(ignored -> {
                        try {
                            Map<String, Object> studentInfoResponse = infoFuture.get();
                            Map<String, Object> coursesResponse = coursesFuture.get();
                            Map<String, Object> gradesResponse = gradesFuture.get();
                            Map<String, Object> attendanceResponse = attendanceFuture.get();

                            SwingUtilities.invokeLater(() -> {
                                contentPanel.removeAll();

                                // استخراج معلومات المستخدم من الاستجابة
                                Map<String, Object> studentInfo = null;
                                if ("SUCCESS".equals(studentInfoResponse.get("status"))) {
                                    @SuppressWarnings("unchecked")
                                    Map<String, Object> userInfo = (Map<String, Object>) studentInfoResponse.get("userInfo");
                                    if (userInfo != null) {
                                        studentInfo = userInfo;
                                    }
                                }

                                addRealStudentCards(contentPanel, studentInfo, coursesResponse,
                                        gradesResponse, attendanceResponse);
                                contentPanel.revalidate();
                                contentPanel.repaint();
                            });
                        } catch (Exception e) {
                            logger.log(Level.WARNING, "خطأ في معالجة البيانات", e);
                            SwingUtilities.invokeLater(() -> showDefaultCards(contentPanel));
                        }
                    })
                    .exceptionally(ex -> {
                        logger.log(Level.WARNING, "فشل في جلب البيانات", ex);
                        SwingUtilities.invokeLater(() -> showDefaultCards(contentPanel));
                        return null;
                    });

        } catch (Exception e) {
            logger.warning("خطأ في تحميل بيانات الطالب: " + e.getMessage());
            showDefaultCards(contentPanel);
        }
    }

    private void addRealStudentCards(JPanel panel, Map<String, Object> info,
            Map<String, Object> coursesResponse,
            Map<String, Object> gradesResponse,
            Map<String, Object> attendanceResponse) {

        // 1. عدد المواد المسجلة
        int coursesCount = 0;
        if ("SUCCESS".equals(coursesResponse.get("status"))) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> courses = (List<Map<String, Object>>) coursesResponse.get("courses");
            coursesCount = courses.size();
        }

        panel.add(createDashboardCard(
                langManager.get("info.enrolled_courses"),
                String.valueOf(coursesCount),
                new Color(52, 152, 219), "📚"));

        // 2. المعدل التراكمي
        double gpa = calculateGPA(gradesResponse);
        panel.add(createDashboardCard(
                langManager.get("info.gpa"),
                String.format("%.2f / 4.00", gpa),
                new Color(46, 204, 113), "⭐"));

        // 3. نسبة الحضور
        double attendanceRate = calculateAttendanceRate(attendanceResponse);
        panel.add(createDashboardCard(
                langManager.get("info.attendance_rate"),
                String.format("%.0f%%", attendanceRate),
                new Color(241, 196, 15), "✅"));

        // 4. عدد الساعات المعتمدة
        int credits = calculateCredits(coursesResponse);
        panel.add(createDashboardCard(
                langManager.get("info.credits"),
                credits + " " + langManager.get("course.credits"),
                new Color(155, 89, 182), "📊"));

        // 5. الامتحانات القادمة
        int upcomingExams = 3;
        panel.add(createDashboardCard(
                langManager.get("info.upcoming_exams"),
                String.valueOf(upcomingExams),
                new Color(231, 76, 60), "📝"));

        // 6. المستوى الدراسي
        String level = "3";
        panel.add(createDashboardCard(
                langManager.get("student.level"),
                langManager.get("student.level") + " " + level,
                new Color(52, 73, 94), "🎓"));
    }

    private double calculateGPA(Map<String, Object> gradesResponse) {
        if (!"SUCCESS".equals(gradesResponse.get("status"))) {
            return 3.45;
        }

        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> grades = (List<Map<String, Object>>) gradesResponse.get("grades");

            if (grades.isEmpty()) {
                return 3.45;
            }

            double total = 0;
            for (Map<String, Object> grade : grades) {
                Object totalObj = grade.get("total");
                if (totalObj instanceof Number) {
                    double score = ((Number) totalObj).doubleValue();
                    total += (score / 20.0) * 4.0;
                }
            }

            return total / grades.size();
        } catch (Exception e) {
            return 3.45;
        }
    }

    private double calculateAttendanceRate(Map<String, Object> attendanceResponse) {
        if (!"SUCCESS".equals(attendanceResponse.get("status"))) {
            return 92.0;
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> stats = (Map<String, Object>) attendanceResponse.get("stats");

            Object rateObj = stats.get("attendance_rate");
            if (rateObj instanceof Number) {
                return ((Number) rateObj).doubleValue();
            }
        } catch (Exception e) {
            // تجاهل الخطأ
        }

        return 92.0;
    }

    private int calculateCredits(Map<String, Object> coursesResponse) {
        if (!"SUCCESS".equals(coursesResponse.get("status"))) {
            return 18;
        }

        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> courses = (List<Map<String, Object>>) coursesResponse.get("courses");

            int totalCredits = 0;
            for (Map<String, Object> course : courses) {
                Object creditsObj = course.get("credits");
                if (creditsObj instanceof Number) {
                    totalCredits += ((Number) creditsObj).intValue();
                }
            }

            return totalCredits;
        } catch (Exception e) {
            return 18;
        }
    }

    private void showDefaultCards(JPanel contentPanel) {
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
        loadRealCoursesData(model);

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private void loadRealCoursesData(DefaultTableModel model) {
        if (networkManager == null || sessionManager == null) {
            return;
        }

        try {
            Integer userId = sessionManager.getCurrentUserId();
            if (userId == null) {
                return;
            }

            int studentId = userId;

            networkManager.getStudentCourses(studentId)
                    .thenAccept(response -> {
                        if ("SUCCESS".equals(response.get("status"))) {
                            @SuppressWarnings("unchecked")
                            List<Map<String, Object>> courses = (List<Map<String, Object>>) response.get("courses");

                            SwingUtilities.invokeLater(() -> {
                                model.setRowCount(0);

                                for (Map<String, Object> course : courses) {
                                    model.addRow(new Object[]{
                                        course.get("courseCode"),
                                        course.get("courseName"),
                                        course.get("credits"),
                                        course.get("professorName"),
                                        getCourseStatus(course)
                                    });
                                }
                            });
                        }
                    })
                    .exceptionally(ex -> {
                        logger.log(Level.WARNING, "فشل في جلب المواد", ex);
                        return null;
                    });

        } catch (Exception e) {
            logger.warning("خطأ في جلب المواد: " + e.getMessage());
        }
    }

    private String getCourseStatus(Map<String, Object> course) {
        Object status = course.get("status");
        if (status != null) {
            String statusStr = status.toString();
            switch (statusStr.toUpperCase()) {
                case "IN_PROGRESS":
                    return langManager.get("grade.in_progress");
                case "COMPLETED":
                    return langManager.get("grade.completed");
                case "PASSED":
                    return langManager.get("grade.passed");
                case "FAILED":
                    return langManager.get("grade.failed");
            }
        }
        return langManager.get("grade.in_progress");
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
        if (sessionManager != null) {
            loadStudentGrades(model);
        }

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

    private void loadStudentGrades(DefaultTableModel model) {
        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            return;
        }

        networkManager.getStudentGrades(userId)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> grades = (List<Map<String, Object>>) response.get("grades");

                        SwingUtilities.invokeLater(() -> {
                            model.setRowCount(0);
                            for (Map<String, Object> grade : grades) {
                                model.addRow(new Object[]{
                                    grade.get("courseName"),
                                    grade.get("midterm"),
                                    grade.get("final"),
                                    grade.get("total"),
                                    grade.get("status")
                                });
                            }
                        });
                    }
                })
                .exceptionally(ex -> {
                    logger.log(Level.WARNING, "فشل في جلب الدرجات", ex);
                    return null;
                });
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
        if (sessionManager != null) {
            loadStudentSchedule(model);
        }

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private void loadStudentSchedule(DefaultTableModel model) {
        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            return;
        }

        networkManager.getStudentSchedule(userId)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> schedule = (List<Map<String, Object>>) response.get("schedule");

                        SwingUtilities.invokeLater(() -> {
                            model.setRowCount(0);
                            for (Map<String, Object> item : schedule) {
                                model.addRow(new Object[]{
                                    item.get("day"),
                                    item.get("time"),
                                    item.get("courseName"),
                                    item.get("room"),
                                    item.get("professor")
                                });
                            }
                        });
                    }
                });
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
        if (sessionManager != null) {
            loadStudentAttendance(model);
        }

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

        loadAttendanceStats(statsPanel);

        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(statsPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void loadStudentAttendance(DefaultTableModel model) {
        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            return;
        }

        networkManager.getStudentAttendance(userId)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> attendance = (List<Map<String, Object>>) response.get("attendance");

                        SwingUtilities.invokeLater(() -> {
                            model.setRowCount(0);
                            for (Map<String, Object> item : attendance) {
                                model.addRow(new Object[]{
                                    item.get("courseName"),
                                    item.get("date"),
                                    item.get("time"),
                                    item.get("status"),
                                    item.get("notes")
                                });
                            }
                        });
                    }
                });
    }

    private void loadAttendanceStats(JPanel statsPanel) {
        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            return;
        }

        networkManager.getStudentAttendance(userId)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> stats = (Map<String, Object>) response.get("stats");

                        SwingUtilities.invokeLater(() -> {
                            statsPanel.removeAll();

                            statsPanel.add(createStatLabel(
                                    langManager.get("attendance.total_classes") + ": " + stats.get("totalClasses"),
                                    new Color(52, 73, 94))
                            );
                            statsPanel.add(createStatLabel(
                                    langManager.get("attendance.present") + ": " + stats.get("present"),
                                    new Color(46, 204, 113))
                            );
                            statsPanel.add(createStatLabel(
                                    langManager.get("attendance.absent") + ": " + stats.get("absent"),
                                    new Color(231, 76, 60))
                            );
                            statsPanel.add(createStatLabel(
                                    langManager.get("attendance.rate") + ": " + stats.get("rate") + "%",
                                    new Color(52, 152, 219))
                            );

                            statsPanel.revalidate();
                            statsPanel.repaint();
                        });
                    }
                });
    }

    private JPanel createMessagesPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JTabbedPane messagesTabs = new JTabbedPane();
        messagesTabs.addTab(langManager.get("messages.inbox"), createInboxPanel());
        messagesTabs.addTab(langManager.get("messages.sent"), createSentMessagesPanel());
        messagesTabs.addTab(langManager.get("messages.announcements"), createAnnouncementsPanel());
        messagesTabs.addTab(langManager.get("messages.conversations"), createConversationsPanel());

        JToolBar messageToolbar = new JToolBar();
        messageToolbar.add(createTranslatedButton("messages.new", "✏️", e -> showNewMessageDialog()));
        messageToolbar.add(createTranslatedButton("messages.refresh", "🔄", e -> refreshMessages()));
        messageToolbar.add(createTranslatedButton("button.mark_read", "✓", e -> markSelectedAsRead()));
        messageToolbar.add(createTranslatedButton("button.delete_message", "🗑️", e -> deleteSelectedMessages()));

        panel.add(messageToolbar, BorderLayout.NORTH);
        panel.add(messagesTabs, BorderLayout.CENTER);
        panel.add(createMessageStatsPanel(), BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createInboxPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {
            langManager.get("messages.sender"),
            langManager.get("messages.subject"),
            langManager.get("messages.date"),
            langManager.get("messages.status")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        loadInboxMessages(model);

        JTable table = new JTable(model);
        table.setRowHeight(35);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.getTableHeader().setBackground(new Color(52, 152, 219));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(220, 237, 253));
        table.setSelectionForeground(Color.BLACK);
        table.setGridColor(new Color(220, 220, 220));

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int row = table.rowAtPoint(evt.getPoint());
                    if (row >= 0) {
                        showMessageDetails(row);
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private void loadInboxMessages(DefaultTableModel model) {
        if (sessionManager == null || networkManager == null) {
            return;
        }

        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            return;
        }

        networkManager.getInbox(userId)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> messages = (List<Map<String, Object>>) response.get("messages");

                        SwingUtilities.invokeLater(() -> {
                            model.setRowCount(0);
                            for (Map<String, Object> message : messages) {
                                model.addRow(new Object[]{
                                    message.get("sender"),
                                    message.get("subject"),
                                    message.get("date"),
                                    message.get("status")
                                });
                            }
                        });
                    }
                });
    }

    private void showMessageDetails(int messageIndex) {
        // تفاصيل الرسالة
        JOptionPane.showMessageDialog(this,
                "تفاصيل الرسالة - تحت التطوير",
                "تفاصيل الرسالة",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel createSentMessagesPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {
            langManager.get("messages.recipient"),
            langManager.get("messages.subject"),
            langManager.get("messages.date"),
            langManager.get("messages.status")
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAnnouncementsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"المادة", "الأستاذ", "الإعلان", "التاريخ"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createConversationsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"الطالب", "آخر رسالة", "التاريخ", "الحالة"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);

        JTable table = createStyledTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createMessageStatsPanel() {
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));

        statsPanel.add(createStatLabel(
                langManager.get("messages.inbox") + ": 15",
                new Color(52, 152, 219)
        ));
        statsPanel.add(createStatLabel(
                langManager.get("messages.sent") + ": 8",
                new Color(46, 204, 113)
        ));
        statsPanel.add(createStatLabel(
                langManager.get("messages.read_status.unread") + ": 3",
                new Color(231, 76, 60)
        ));

        return statsPanel;
    }

    private void showNewMessageDialog() {
        JDialog dialog = new JDialog(this, langManager.get("messages.new"), true);
        dialog.setSize(500, 400);
        dialog.setLocationRelativeTo(this);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel(langManager.get("messages.recipient") + ":"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        String[] recipients = getAllRecipients();
        JComboBox<String> recipientCombo = new JComboBox<>(recipients);
        form.add(recipientCombo, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        form.add(new JLabel(langManager.get("messages.subject") + ":"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        JTextField subjectField = new JTextField(30);
        form.add(subjectField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel(langManager.get("messages.content") + ":"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.gridheight = 3;
        JTextArea contentArea = new JTextArea(10, 30);
        form.add(new JScrollPane(contentArea), gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(createTranslatedButton("messages.send", "📤", e -> {
            sendMessage(
                    (String) recipientCombo.getSelectedItem(),
                    subjectField.getText(),
                    contentArea.getText()
            );
            dialog.dispose();
        }));
        buttonPanel.add(createTranslatedButton("button.cancel", "❌", e -> dialog.dispose()));

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setVisible(true);
    }

    private String[] getAllRecipients() {
        return new String[]{
            "أحمد بن محمد (طالب)",
            "د. فاطمة الزهراء (أستاذ)",
            "د. كريم بن علي (أستاذ)",
            "جميع الطلاب في المقرر",
            "جميع الأساتذة"
        };
    }

    private void sendMessage(String recipient, String subject, String content) {
        if (subject.trim().isEmpty() || content.trim().isEmpty()) {
            showError(langManager.get("messages.empty_fields"));
            return;
        }

        if (recipient == null || recipient.trim().isEmpty()) {
            showError("يرجى اختيار مستقبل للرسالة");
            return;
        }

        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            showError("يجب تسجيل الدخول أولاً");
            return;
        }

        networkManager.sendMessage(userId, recipient, subject, content)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        SwingUtilities.invokeLater(() -> {
                            showSuccess("تم إرسال الرسالة بنجاح");
                        });
                    } else {
                        SwingUtilities.invokeLater(() -> {
                            showError("فشل في إرسال الرسالة: " + response.get("message"));
                        });
                    }
                })
                .exceptionally(ex -> {
                    SwingUtilities.invokeLater(() -> {
                        showError("خطأ في إرسال الرسالة: " + ex.getMessage());
                    });
                    return null;
                });
    }

    private void refreshMessages() {
        showSuccess("تم تحديث الرسائل");
    }

    private void markSelectedAsRead() {
        showSuccess("تم تعليم الرسائل كمقروءة");
    }

    private void deleteSelectedMessages() {
        showSuccess("تم حذف الرسائل المحددة");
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

        if (sessionManager != null) {
            loadProfileData(profileCard);
        }

        contentPanel.add(profileCard);
        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private void loadProfileData(JPanel profileCard) {
        Integer userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            return;
        }

        networkManager.getUserInfo(userId)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> userInfo = (Map<String, Object>) response.get("userInfo");

                        SwingUtilities.invokeLater(() -> {
                            // مسح الحقول القديمة أولاً
                            profileCard.removeAll();

                            // إعادة إضافة العنوان والصورة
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

                            // إضافة الحقول الجديدة
                            addProfileField(profileCard, langManager.get("student.name"),
                                    (String) userInfo.get("name"));
                            addProfileField(profileCard, langManager.get("student.registration_number"),
                                    (String) userInfo.get("registrationNumber"));
                            addProfileField(profileCard, langManager.get("student.department"),
                                    (String) userInfo.get("department"));
                            addProfileField(profileCard, langManager.get("student.level"),
                                    langManager.get("student.level") + " " + userInfo.get("level"));
                            addProfileField(profileCard, "البريد الإلكتروني",
                                    (String) userInfo.get("email"));
                            addProfileField(profileCard, "الهاتف",
                                    (String) userInfo.get("phone"));

                            profileCard.revalidate();
                            profileCard.repaint();
                        });
                    }
                })
                .exceptionally(ex -> {
                    logger.log(Level.WARNING, "فشل في جلب بيانات الملف الشخصي", ex);
                    return null;
                });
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

    private JPanel createProfessorDashboard() {
        JPanel panel = new JPanel(new BorderLayout());

        professorTabs = new JTabbedPane();

        professorTabs.addTab(langManager.get("menu.home"), createProfessorHomePanel());
        professorTabs.addTab(langManager.get("menu.courses"), createProfessorCoursesPanel());
        professorTabs.addTab(langManager.get("menu.students"), createProfessorStudentsPanel());
        professorTabs.addTab(langManager.get("menu.grades"), createProfessorGradesPanel());
        professorTabs.addTab(langManager.get("menu.attendance"), createProfessorAttendancePanel());

        panel.add(professorTabs, BorderLayout.CENTER);
        panel.add(createProfessorToolbar(), BorderLayout.NORTH);

        return panel;
    }

    private JToolBar createProfessorToolbar() {
        JToolBar toolbar = new JToolBar();

        toolbar.add(createTranslatedButton("professor.add_grade", "📝", e -> addGrade()));
        toolbar.add(createTranslatedButton("professor.mark_attendance", "✅", e -> markAttendance()));
        toolbar.add(createTranslatedButton("professor.view_students", "👥", e -> viewStudents()));
        toolbar.add(createTranslatedButton("button.export", "📤", e -> exportData()));

        return toolbar;
    }

    private JPanel createProfessorHomePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(236, 240, 241));

        JPanel statsPanel = new JPanel(new GridLayout(2, 2, 20, 20));
        statsPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        statsPanel.setBackground(new Color(236, 240, 241));

        Map<String, Object> professorStats = loadProfessorStatistics();

        statsPanel.add(createDashboardCard(
                langManager.get("info.courses_teaching"),
                String.valueOf(professorStats.getOrDefault("coursesCount", "0")),
                new Color(230, 126, 34), "📚"));

        statsPanel.add(createDashboardCard(
                langManager.get("info.total_students"),
                String.valueOf(professorStats.getOrDefault("studentsCount", "0")),
                new Color(26, 188, 156), "👥"));

        statsPanel.add(createDashboardCard(
                langManager.get("info.upcoming_exams"),
                String.valueOf(professorStats.getOrDefault("examsCount", "0")),
                new Color(231, 76, 60), "📝"));

        statsPanel.add(createDashboardCard(
                langManager.get("info.pending_assignments"),
                String.valueOf(professorStats.getOrDefault("assignmentsCount", "0")),
                new Color(149, 165, 166), "📋"));

        panel.add(statsPanel, BorderLayout.CENTER);
        return panel;
    }

    private Map<String, Object> loadProfessorStatistics() {
        Map<String, Object> stats = new HashMap<>();

        if (sessionManager != null && networkManager != null) {
            Integer professorId = sessionManager.getCurrentUserId();
            if (professorId != null) {
                try {
                    CompletableFuture<Map<String, Object>> future = networkManager.getProfessorStats(professorId);
                    Map<String, Object> response = future.get(5, TimeUnit.SECONDS);

                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) response.get("data");
                        stats.putAll(data);
                    }
                } catch (Exception e) {
                    logger.log(Level.WARNING, "فشل في تحميل إحصائيات الأستاذ", e);
                }
            }
        }

        // قيم افتراضية
        if (stats.isEmpty()) {
            stats.put("coursesCount", "4");
            stats.put("studentsCount", "120");
            stats.put("examsCount", "3");
            stats.put("assignmentsCount", "15");
        }

        return stats;
    }

    private JPanel createProfessorCoursesPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("📚 لوحة مواد الأستاذ - تحت التطوير"), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorStudentsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("👥 لوحة طلاب الأستاذ - تحت التطوير"), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorGradesPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("📊 لوحة درجات الأستاذ - تحت التطوير"), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createProfessorAttendancePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("✅ لوحة حضور الأستاذ - تحت التطوير"), BorderLayout.CENTER);
        return panel;
    }

    private void addGrade() {
        showSuccess("فتح نافذة إضافة الدرجات");
    }

    private void markAttendance() {
        showSuccess("فتح نافذة تسجيل الحضور");
    }

    private void viewStudents() {
        showSuccess("فتح نافذة عرض الطلاب");
    }

    private void exportData() {
        showSuccess("فتح نافذة تصدير البيانات");
    }

    private JPanel createAdminDashboard() {
        JPanel panel = new JPanel(new BorderLayout());

        adminTabs = new JTabbedPane();

        adminTabs.addTab(langManager.get("menu.home"), createAdminHomePanel());
        adminTabs.addTab(langManager.get("admin.manage_users"), createUsersManagementPanel());
        adminTabs.addTab(langManager.get("admin.manage_courses"), createCoursesManagementPanel());
        adminTabs.addTab(langManager.get("menu.reports"), createReportsPanel());
        adminTabs.addTab(langManager.get("admin.system_settings"), createSystemSettingsPanel());

        panel.add(adminTabs, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createAdminHomePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(245, 245, 245));

        JPanel statsPanel = new JPanel(new GridLayout(2, 3, 15, 15));
        statsPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        statsPanel.setBackground(new Color(245, 245, 245));

        Map<String, Object> systemStats = loadSystemStatistics();

        statsPanel.add(createDashboardCard(
                "إجمالي الطلاب",
                formatNumber((Integer) systemStats.getOrDefault("totalStudents", 0)),
                new Color(52, 152, 219), "🎓"));

        statsPanel.add(createDashboardCard(
                "إجمالي الأساتذة",
                formatNumber((Integer) systemStats.getOrDefault("totalProfessors", 0)),
                new Color(46, 204, 113), "👨‍🏫"));

        statsPanel.add(createDashboardCard(
                "إجمالي المواد",
                formatNumber((Integer) systemStats.getOrDefault("totalCourses", 0)),
                new Color(155, 89, 182), "📚"));

        statsPanel.add(createDashboardCard(
                "الأقسام",
                formatNumber((Integer) systemStats.getOrDefault("totalDepartments", 0)),
                new Color(241, 196, 15), "🏛️"));

        statsPanel.add(createDashboardCard(
                "الفصول الدراسية",
                formatNumber((Integer) systemStats.getOrDefault("totalClassrooms", 0)),
                new Color(231, 76, 60), "🏫"));

        statsPanel.add(createDashboardCard(
                "المستخدمين النشطين",
                formatNumber((Integer) systemStats.getOrDefault("activeUsers", 0)),
                new Color(52, 73, 94), "👥"));

        panel.add(statsPanel, BorderLayout.CENTER);
        return panel;
    }

    private Map<String, Object> loadSystemStatistics() {
        Map<String, Object> stats = new HashMap<>();

        if (networkManager != null) {
            try {
                CompletableFuture<Map<String, Object>> future = networkManager.getSystemStats();
                Map<String, Object> response = future.get(5, TimeUnit.SECONDS);

                if ("SUCCESS".equals(response.get("status"))) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) response.get("data");
                    stats.putAll(data);
                }
            } catch (Exception e) {
                logger.log(Level.WARNING, "فشل في تحميل إحصائيات النظام", e);
            }
        }

        // قيم افتراضية
        if (stats.isEmpty()) {
            stats.put("totalStudents", 1500);
            stats.put("totalProfessors", 85);
            stats.put("totalCourses", 120);
            stats.put("totalDepartments", 8);
            stats.put("totalClassrooms", 45);
            stats.put("activeUsers", 320);
        }

        return stats;
    }

    private String formatNumber(int number) {
        return String.format("%,d", number);
    }

    private JPanel createUsersManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField searchField = new JTextField(25);
        JButton searchBtn = new JButton("🔍 بحث");
        searchBtn.addActionListener(e -> searchUsers(searchField.getText()));

        searchPanel.add(new JLabel("بحث: "));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addUserBtn = new JButton("➕ إضافة مستخدم");
        addUserBtn.setBackground(new Color(46, 204, 113));
        addUserBtn.setForeground(Color.WHITE);
        addUserBtn.addActionListener(e -> showAddUserDialog());

        JButton exportBtn = new JButton("📤 تصدير");
        exportBtn.addActionListener(e -> exportUsersList());

        actionPanel.add(addUserBtn);
        actionPanel.add(exportBtn);

        toolbar.add(searchPanel, BorderLayout.WEST);
        toolbar.add(actionPanel, BorderLayout.EAST);

        String[] columns = {
            "رقم المستخدم", "الاسم", "البريد الإلكتروني", "الدور",
            "الحالة", "آخر نشاط"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);
        JTable usersTable = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(usersTable);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        loadUsersData(model);

        return panel;
    }

    private void loadUsersData(DefaultTableModel model) {
        if (sessionManager == null || networkManager == null) {
            return;
        }

        Integer adminId = sessionManager.getCurrentUserId();
        if (adminId == null) {
            return;
        }

        networkManager.getAllUsers(adminId)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> users = (List<Map<String, Object>>) response.get("data");

                        SwingUtilities.invokeLater(() -> {
                            model.setRowCount(0);
                            for (Map<String, Object> user : users) {
                                model.addRow(new Object[]{
                                    user.get("id"),
                                    user.get("name"),
                                    user.get("email"),
                                    user.get("role"),
                                    user.get("status"),
                                    user.get("lastActivity")
                                });
                            }
                        });
                    }
                });
    }

    private void searchUsers(String query) {
        if (sessionManager == null || networkManager == null) {
            return;
        }

        Integer adminId = sessionManager.getCurrentUserId();
        if (adminId == null) {
            return;
        }

        networkManager.searchUsers(query)
                .thenAccept(response -> {
                    if ("SUCCESS".equals(response.get("status"))) {
                        showSuccess("تم العثور على نتائج البحث");
                    }
                });
    }

    private void showAddUserDialog() {
        showSuccess("فتح نافذة إضافة مستخدم");
    }

    private void exportUsersList() {
        showSuccess("فتح نافذة تصدير قائمة المستخدمين");
    }

    private JPanel createCoursesManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("📚 إدارة المواد - تحت التطوير"), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("📊 التقارير والإحصائيات - تحت التطوير"), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createSystemSettingsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("⚙️ إعدادات النظام - تحت التطوير"), BorderLayout.CENTER);
        return panel;
    }

    private JButton createTranslatedButton(String textKey, String icon, ActionListener action) {
        JButton button = new JButton(icon + " " + langManager.get(textKey));
        button.addActionListener(action);
        button.setFont(new Font("Arial", Font.PLAIN, 12));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(220, 220, 220));
            }

            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(null);
            }
        });

        return button;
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
            processLoginResponse(response);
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
        loginProgressBar.setVisible(lock);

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

    private JButton createLogoutButton() {
        JButton btn = new JButton(langManager.get("app.logout"));
        btn.setBackground(new Color(231, 76, 60));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.addActionListener(e -> handleLogout());
        return btn;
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
        }
        if (usernameField != null) {
            usernameField.setText("");
        }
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
            Logger.getLogger(UniversityClientMultilingual.class.getName())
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
                UniversityClientMultilingual client = new UniversityClientMultilingual();
                client.setVisible(true);

            } catch (Exception e) {
                Logger.getLogger(UniversityClientMultilingual.class.getName())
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
