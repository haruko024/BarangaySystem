package codes;

import java.awt.*;
import javax.swing.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class LandingPage {

    private JFrame frmMainBarangay;
    private JPanel mainPanel;
    private CardLayout cardLayout;
    private String currentUser;
    private String currentFullName;

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try {
                LandingPage window = new LandingPage();
                window.frmMainBarangay.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public LandingPage() {
        initialize();
    }

    private void initialize() {
        frmMainBarangay = new JFrame();

        frmMainBarangay.setIconImage(
                Toolkit.getDefaultToolkit()
                        .getImage(
                                LandingPage.class.getResource(
                                        "/assets/logo.png"
                                )
                        )
        );

        frmMainBarangay.setTitle(
                "Barangay 84 Management Information System"
        );

        frmMainBarangay.setDefaultCloseOperation(
                JFrame.EXIT_ON_CLOSE
        );

        frmMainBarangay.setExtendedState(
                JFrame.MAXIMIZED_BOTH
        );

        frmMainBarangay.setMinimumSize(
                new Dimension(1300, 700)
        );

        frmMainBarangay.setLocationRelativeTo(null);

        frmMainBarangay.getContentPane()
                .setLayout(new BorderLayout());
                
        currentUser = LoginForm.getCurrentLoggedInUser();
        currentFullName = LoginForm.getCurrentLoggedInFullName();
        
        if (currentUser == null) {
            currentUser = "ADMIN";
        }
        if (currentFullName == null || currentFullName.isEmpty()) {
            currentFullName = "Administrator";
        }

        JPanel sidebar =
                new JPanel();

        sidebar.setBackground(
                new Color(0, 125, 33)
        );

        sidebar.setPreferredSize(
                new Dimension(240, 0)
        );

        sidebar.setLayout(
                new BoxLayout(
                        sidebar,
                        BoxLayout.Y_AXIS
                )
        );

        ImageIcon logoIcon =
                new ImageIcon(
                        new ImageIcon(
                                getClass().getResource(
                                        "/assets/logo.png"
                                )
                        ).getImage().getScaledInstance(
                                150,
                                120,
                                Image.SCALE_SMOOTH
                        )
                );

        JLabel lblLogo =
                new JLabel(logoIcon);

        lblLogo.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        sidebar.add(
                Box.createVerticalStrut(20)
        );

        sidebar.add(lblLogo);

        sidebar.add(
                Box.createVerticalStrut(20)
        );

        JButton btnDashboard =
                createButton(
                        "Dashboard",
                        "/assets/dashboard_icon.png"
                );

        JButton btnBeneficiaries =
                createButton(
                        "Beneficiaries",
                        "/assets/beneficiaries_icon.png"
                );

        JButton btnResidence =
                createButton(
                        "Residence",
                        "/assets/residence_icon.png"
                );

        JButton btnCertificate =
                createButton(
                        "Certificates",
                        "/assets/certificate_icon.png"
                );

        JButton btnHelp =
                createButton(
                        "Help",
                        "/assets/help_icon.png"
                );

        JButton btnLogout =
                createButton(
                        "Logout",
                        "/assets/logout_icon.png"
                );

        sidebar.add(btnDashboard);
        sidebar.add(btnBeneficiaries);
        sidebar.add(btnResidence);
        sidebar.add(btnCertificate);
        sidebar.add(btnHelp);
        sidebar.add(btnLogout);

        sidebar.add(
                Box.createVerticalGlue()
        );

        JLabel newLabel =
                new JLabel("Falcon Dev 2026");

        newLabel.setFont(
                new Font(
                        "Dialog",
                        Font.PLAIN,
                        10
                )
        );

        newLabel.setForeground(Color.WHITE);

        newLabel.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        JPanel footerPanel =
                new JPanel();

        footerPanel.setOpaque(false);

        footerPanel.setLayout(
                new BoxLayout(
                        footerPanel,
                        BoxLayout.X_AXIS
                )
        );

        footerPanel.add(
                Box.createHorizontalGlue()
        );

        footerPanel.add(newLabel);

        footerPanel.add(
                Box.createHorizontalGlue()
        );

        sidebar.add(
                Box.createVerticalGlue()
        );

        sidebar.add(footerPanel);

        frmMainBarangay.getContentPane()
                .add(
                        sidebar,
                        BorderLayout.WEST
                );

        JPanel header =
                new JPanel(
                        new BorderLayout()
                );

        header.setBackground(
                new Color(0, 125, 33)
        );

        header.setPreferredSize(
                new Dimension(0, 60)
        );

        header.setBorder(null);

        JLabel lblTitle =
                new JLabel(
                        new ImageIcon(
                                new ImageIcon(
                                        getClass().getResource(
                                                "/assets/HeaderName.png"
                                        )
                                ).getImage().getScaledInstance(
                                        700,
                                        45,
                                        Image.SCALE_SMOOTH
                                )
                        )
                );

        lblTitle.setBorder(
                BorderFactory.createEmptyBorder(
                        0,
                        15,
                        0,
                        0
                )
        );

        JLabel lblWelcome = new JLabel("Welcome, " + currentFullName);
        lblWelcome.setForeground(Color.WHITE);
        lblWelcome.setFont(new Font("Dialog", Font.BOLD, 20));
        lblWelcome.setHorizontalAlignment(SwingConstants.RIGHT);
        lblWelcome.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 20));

        JLabel lblDatetime =
                new JLabel();

        lblDatetime.setForeground(
                Color.WHITE
        );

        lblDatetime.setFont(
                new Font(
                        "Dialog",
                        Font.BOLD,
                        14
                )
        );

        lblDatetime.setHorizontalAlignment(
                SwingConstants.RIGHT
        );

        lblDatetime.setBorder(
                BorderFactory.createEmptyBorder(
                        5,
                        0,
                        0,
                        20
                )
        );

        JPanel rightHeaderPanel = new JPanel();
        rightHeaderPanel.setLayout(new BoxLayout(rightHeaderPanel, BoxLayout.Y_AXIS));
        rightHeaderPanel.setOpaque(false);
        rightHeaderPanel.add(lblWelcome);
        rightHeaderPanel.add(lblDatetime);

        header.add(
                lblTitle,
                BorderLayout.WEST
        );

        header.add(
                rightHeaderPanel,
                BorderLayout.EAST
        );

        JLabel lblVersion =
                new JLabel("v1.0");

        lblVersion.setForeground(
                Color.WHITE
        );

        lblVersion.setFont(
                new Font(
                        "Dialog",
                        Font.BOLD,
                        13
                )
        );

        header.add(
                lblVersion,
                BorderLayout.CENTER
        );

        frmMainBarangay.getContentPane()
                .add(
                        header,
                        BorderLayout.NORTH
                );

        SimpleDateFormat sdf =
                new SimpleDateFormat(
                        "EEEE | MMMM dd, yyyy | hh:mm:ss a"
                );

        new Timer(
                1000,
                e -> lblDatetime.setText(
                        sdf.format(new Date())
                )
        ).start();

        JPanel wrapper =
                new JPanel(
                        new BorderLayout()
                );

        wrapper.setBackground(
                new Color(255, 182, 193)
        );

        wrapper.setBorder(
                BorderFactory.createEmptyBorder(
                        15,
                        15,
                        15,
                        15
                )
        );

        cardLayout =
                new CardLayout();

        mainPanel =
                new JPanel(cardLayout);

        mainPanel.setBackground(
                Color.WHITE
        );

        JPanel dashboard =
                new DashboardPanel();

        JPanel beneficiaries =
                new BeneficiariesPanel();

        JPanel residence =
                new ResidencePanel();

        JPanel certificates =
                new CertificatesPanel();

        mainPanel.add(
                dashboard,
                "dashboard"
        );

        mainPanel.add(
                beneficiaries,
                "beneficiaries"
        );

        mainPanel.add(
                residence,
                "residence"
        );

        mainPanel.add(
                certificates,
                "certificates"
        );

        wrapper.add(
                mainPanel,
                BorderLayout.CENTER
        );

        frmMainBarangay.getContentPane()
                .add(
                        wrapper,
                        BorderLayout.CENTER
                );

        btnDashboard.addActionListener(e -> {

            cardLayout.show(
                    mainPanel,
                    "dashboard"
            );

            Component comp =
                    mainPanel.getComponent(0);

            if (comp instanceof DashboardPanel) {

                ((DashboardPanel) comp)
                        .refreshAll(true);
            }
        });

        btnBeneficiaries.addActionListener(e -> {

            if (beneficiaries instanceof BeneficiariesPanel) {

                ((BeneficiariesPanel) beneficiaries)
                        .loadTable();
            }

            cardLayout.show(
                    mainPanel,
                    "beneficiaries"
            );
        });

        btnCertificate.addActionListener(e -> {

            cardLayout.show(
                    mainPanel,
                    "certificates"
            );
        });

        btnResidence.addActionListener(e -> {

            if (residence instanceof ResidencePanel) {

                ((ResidencePanel) residence)
                        .loadTable();
            }

            cardLayout.show(
                    mainPanel,
                    "residence"
            );
        });

        btnHelp.addActionListener(e -> {
            showHelpDialog();
        });

        btnLogout.addActionListener(e -> {

            int confirm =
                    JOptionPane.showConfirmDialog(
                            null,
                            "Are you sure you want to logout?",
                            "Confirm Logout",
                            JOptionPane.YES_NO_OPTION
                    );

            if (confirm == JOptionPane.YES_OPTION) {
                logLogout(currentUser);
                new LoginForm()
                        .setVisible(true);
                frmMainBarangay.dispose();
            }
        });

        SwingUtilities.invokeLater(() -> {

            cardLayout.show(
                    mainPanel,
                    "dashboard"
            );

            Component comp =
                    mainPanel.getComponent(0);

            if (comp instanceof DashboardPanel) {

                ((DashboardPanel) comp)
                        .refreshAll(true);
            }
        });
        
        frmMainBarangay.addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent e) {
                logLogout(currentUser);
            }
        });
    }

    private JButton createButton(
            String text,
            String iconPath
    ) {

        JButton btn =
                new JButton("  " + text);

        btn.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        45
                )
        );

        btn.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        btn.setFocusPainted(false);

        btn.setBackground(
                new Color(0, 125, 33)
        );

        btn.setForeground(
                Color.WHITE
        );

        btn.setFont(
                new Font(
                        "Dialog",
                        Font.BOLD,
                        18
                )
        );

        btn.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        btn.setBorder(
                BorderFactory.createEmptyBorder(
                        10,
                        20,
                        10,
                        10
                )
        );

        btn.setHorizontalAlignment(
                SwingConstants.LEFT
        );

        java.net.URL imgURL =
                getClass().getResource(iconPath);

        if (imgURL != null) {

            btn.setIcon(
                    new ImageIcon(
                            new ImageIcon(imgURL)
                                    .getImage()
                                    .getScaledInstance(
                                            18,
                                            18,
                                            Image.SCALE_SMOOTH
                                    )
                    )
            );

        } else {

            System.out.println(
                    "Missing icon: " + iconPath
            );
        }

        btn.addMouseListener(
                new java.awt.event.MouseAdapter() {

                    public void mouseEntered(
                            java.awt.event.MouseEvent e
                    ) {

                        btn.setBackground(
                                new Color(0, 160, 50)
                        );
                    }

                    public void mouseExited(
                            java.awt.event.MouseEvent e
                    ) {

                        btn.setBackground(
                                new Color(0, 125, 33)
                        );
                    }
                });

        return btn;
    }

    // ==================== HELP SYSTEM ====================

    /**
     * Shows the comprehensive Help dialog
     */
    private void showHelpDialog() {
        JDialog helpDialog = new JDialog(frmMainBarangay, "📚 Help & Support Center", true);
        helpDialog.setSize(900, 700);
        helpDialog.setLocationRelativeTo(frmMainBarangay);
        helpDialog.setLayout(new BorderLayout());
        helpDialog.getContentPane().setBackground(Color.WHITE);

        // ==================== HEADER ====================
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(0, 125, 33));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JPanel headerLeftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        headerLeftPanel.setOpaque(false);

        ImageIcon logoIcon = new ImageIcon(
            new ImageIcon(getClass().getResource("/assets/logo.png"))
                .getImage().getScaledInstance(40, 35, Image.SCALE_SMOOTH)
        );
        JLabel logoLabel = new JLabel(logoIcon);
        headerLeftPanel.add(logoLabel);

        JLabel headerTitle = new JLabel("📚 Help & Support Center");
        headerTitle.setFont(new Font("Dialog", Font.BOLD, 20));
        headerTitle.setForeground(Color.WHITE);
        headerLeftPanel.add(headerTitle);

        headerPanel.add(headerLeftPanel, BorderLayout.WEST);

        JButton btnCloseHelp = new JButton("✕ Close");
        btnCloseHelp.setFont(new Font("Dialog", Font.BOLD, 12));
        btnCloseHelp.setBackground(new Color(220, 53, 69));
        btnCloseHelp.setForeground(Color.WHITE);
        btnCloseHelp.setFocusPainted(false);
        btnCloseHelp.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        btnCloseHelp.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCloseHelp.addActionListener(e -> helpDialog.dispose());
        headerPanel.add(btnCloseHelp, BorderLayout.EAST);

        helpDialog.add(headerPanel, BorderLayout.NORTH);

        // ==================== TABS ====================
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Dialog", Font.BOLD, 13));

        // Tab 1: Getting Started
        tabbedPane.addTab("🚀 Getting Started", createGettingStartedPanel());

        // Tab 2: Modules Guide
        tabbedPane.addTab("📋 Modules Guide", createModulesGuidePanel());

        // Tab 3: Certificate Guide
        tabbedPane.addTab("📄 Certificate Guide", createCertificateGuidePanel());

        // Tab 4: FAQ / Troubleshooting
        tabbedPane.addTab("❓ FAQ", createFAQPanel());

        // Tab 5: About
        tabbedPane.addTab("ℹ️ About", createAboutPanel());

        helpDialog.add(tabbedPane, BorderLayout.CENTER);

        // ==================== FOOTER ====================
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footerPanel.setBackground(new Color(248, 249, 250));
        footerPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        JLabel footerLabel = new JLabel("💡 Tip: Hover over any field or button for tooltips");
        footerLabel.setFont(new Font("Dialog", Font.PLAIN, 12));
        footerLabel.setForeground(Color.GRAY);
        footerPanel.add(footerLabel);

        helpDialog.add(footerPanel, BorderLayout.SOUTH);

        helpDialog.setVisible(true);
    }

    /**
     * Creates the "Getting Started" panel
     */
    private JPanel createGettingStartedPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JTextPane textPane = new JTextPane();
        textPane.setContentType("text/html");
        textPane.setEditable(false);
        textPane.setBackground(Color.WHITE);
        textPane.setFont(new Font("Dialog", Font.PLAIN, 13));

        String content = "<html>"
            + "<h2 style='color: #00801D;'>Welcome to Barangay 84 MIS!</h2>"
            + "<p>This system helps barangay officials manage resident records, track beneficiaries, "
            + "and generate official certificates efficiently.</p>"
            + "<br>"
            + "<h3 style='color: #333;'>🎯 Quick Start Guide</h3>"
            + "<ol>"
            + "  <li><b>Select a module</b> from the sidebar menu</li>"
            + "  <li><b>Dashboard</b> - View system overview and statistics</li>"
            + "  <li><b>Residence</b> - Manage all resident information</li>"
            + "  <li><b>Beneficiaries</b> - Track beneficiary records</li>"
            + "  <li><b>Certificates</b> - Generate official barangay certificates</li>"
            + "</ol>"
            + "<br>"
            + "<h3 style='color: #333;'>⌨️ Keyboard Shortcuts</h3>"
            + "<ul>"
            + "  <li><b>F5</b> - Refresh current view</li>"
            + "  <li><b>Ctrl+F</b> - Focus search field</li>"
            + "  <li><b>Delete</b> - Delete selected record</li>"
            + "  <li><b>Enter</b> - Open selected record</li>"
            + "</ul>"
            + "<br>"
            + "<p style='color: #666;'><i>Select a module from the sidebar to get started.</i></p>"
            + "</html>";

        textPane.setText(content);

        JScrollPane scrollPane = new JScrollPane(textPane);
        scrollPane.setBorder(null);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Creates the "Modules Guide" panel
     */
    private JPanel createModulesGuidePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridwidth = 1;
        gbc.weightx = 1.0;

        String[][] modules = {
            {"📊 Dashboard", "View system overview, statistics, and quick access to recent activities.\nTrack total residents, beneficiaries, and assistance distribution."},
            {"👥 Beneficiaries", "Manage beneficiary information, track financial assistance,\ncategorize by age group (Child, Teen, Adult, Senior),\ncapture photos, and print beneficiary details."},
            {"🏠 Residence", "Add, edit, and delete resident records,\nupload and manage resident photos,\nsearch and filter by name, gender, age group,\ngenerate resident certificates,\nexport data to CSV format."},
            {"📄 Certificates", "Generate Barangay Clearance, Indigency, Residency certificates,\nadd resident photos, preview before printing,\nsave as PDF or print directly."}
        };

        int row = 0;
        for (String[] module : modules) {
            gbc.gridy = row;
            gbc.gridx = 0;

            JPanel card = new JPanel(new BorderLayout(10, 5));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
                BorderFactory.createEmptyBorder(12, 15, 12, 15)
            ));

            JLabel titleLabel = new JLabel(module[0]);
            titleLabel.setFont(new Font("Dialog", Font.BOLD, 14));
            titleLabel.setForeground(new Color(0, 125, 33));
            card.add(titleLabel, BorderLayout.NORTH);

            JTextArea descArea = new JTextArea(module[1]);
            descArea.setFont(new Font("Dialog", Font.PLAIN, 12));
            descArea.setForeground(Color.DARK_GRAY);
            descArea.setBackground(Color.WHITE);
            descArea.setEditable(false);
            descArea.setLineWrap(true);
            descArea.setWrapStyleWord(true);
            card.add(descArea, BorderLayout.CENTER);

            panel.add(card, gbc);
            row++;
        }

        return panel;
    }

    /**
     * Creates the "Certificate Guide" panel
     */
    private JPanel createCertificateGuidePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JTextPane textPane = new JTextPane();
        textPane.setContentType("text/html");
        textPane.setEditable(false);
        textPane.setBackground(Color.WHITE);
        textPane.setFont(new Font("Dialog", Font.PLAIN, 13));

        String content = "<html>"
            + "<h3 style='color: #00801D;'>📄 Certificate Generation Guide</h3>"
            + "<br>"
            + "<h4 style='color: #333;'>🏛️ Barangay Clearance</h4>"
            + "<p>A document certifying that a person is a resident of the barangay and has no pending obligations.</p>"
            + "<ul>"
            + "  <li><b>Required:</b> Full Name, Address, Purpose</li>"
            + "  <li><b>Used for:</b> Employment, School Enrollment, Government Transactions</li>"
            + "</ul>"
            + "<br>"
            + "<h4 style='color: #333;'>📋 Certificate of Indigency</h4>"
            + "<p>A document certifying that a person is financially incapable or indigent.</p>"
            + "<ul>"
            + "  <li><b>Required:</b> Full Name, Birthday, Purpose</li>"
            + "  <li><b>Used for:</b> Medical Assistance, Scholarships, Social Welfare Programs</li>"
            + "</ul>"
            + "<br>"
            + "<h4 style='color: #333;'>🏠 Certificate of Residency</h4>"
            + "<p>A document proving that a person is a legitimate resident of the barangay.</p>"
            + "<ul>"
            + "  <li><b>Required:</b> Full Name, Age, House Number, Street</li>"
            + "  <li><b>Used for:</b> Government and Private Transactions, Employment</li>"
            + "</ul>"
            + "<br>"
            + "<h4 style='color: #333;'>🏪 Barangay Business Permit</h4>"
            + "<p>A permit allowing businesses to operate within the barangay.</p>"
            + "<ul>"
            + "  <li><b>Required:</b> Full Name, Business Name, Proprietor, Permit Number, Address, Location, Status, Valid Until, Amount Paid</li>"
            + "  <li><b>Used for:</b> Business Operations, Legal Compliance</li>"
            + "</ul>"
            + "<br>"
            + "<h4 style='color: #333;'>📸 Photo Upload</h4>"
            + "<ul>"
            + "  <li><b>Upload:</b> JPG, JPEG, PNG, GIF, BMP formats supported</li>"
            + "  <li><b>Camera:</b> Capture photo using webcam (requires OpenCV)</li>"
            + "</ul>"
            + "<br>"
            + "<p style='color: #666;'><i>💡 All certificates can be previewed, printed, or saved as PDF.</i></p>"
            + "</html>";

        textPane.setText(content);

        JScrollPane scrollPane = new JScrollPane(textPane);
        scrollPane.setBorder(null);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Creates the "FAQ" panel
     */
    private JPanel createFAQPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JTextPane textPane = new JTextPane();
        textPane.setContentType("text/html");
        textPane.setEditable(false);
        textPane.setBackground(Color.WHITE);
        textPane.setFont(new Font("Dialog", Font.PLAIN, 13));

        String content = "<html>"
            + "<h3 style='color: #00801D;'>❓ Frequently Asked Questions</h3>"
            + "<br>"
            + "<b>Q: How do I add a new resident?</b><br>"
            + "A: Go to Residence → Click 'Add' → Fill in the form → Click 'Save'.<br><br>"
            + "<b>Q: How do I search for a resident?</b><br>"
            + "A: Use the search bar in the Residence panel. You can search by Name, Gender, or Age Group.<br><br>"
            + "<b>Q: Can I upload a photo for a resident?</b><br>"
            + "A: Yes, you can upload an image file or capture one using your webcam.<br><br>"
            + "<b>Q: How do I generate a certificate?</b><br>"
            + "A: Go to Certificates → Select certificate type → Fill in the fields → Click 'Generate'.<br><br>"
            + "<b>Q: Can I save a certificate?</b><br>"
            + "A: Yes, after generating, click 'Save' to save as PDF, or 'Print' to print directly.<br><br>"
            + "<b>Q: How do I export resident data?</b><br>"
            + "A: In the Residence panel, click 'Export CSV' to download the data.<br><br>"
            + "<b>Q: What if the camera doesn't work?</b><br>"
            + "A: Make sure OpenCV is properly installed and your webcam is connected. You can also upload an image instead.<br><br>"
            + "<hr>"
            + "<h3 style='color: #d9534f;'>⚠️ Troubleshooting</h3>"
            + "<ul>"
            + "  <li><b>Can't connect to database:</b> Check your database connection settings</li>"
            + "  <li><b>OpenCV not working:</b> Ensure opencv_java455.dll is in the correct path</li>"
            + "  <li><b>Certificate template not found:</b> Verify PDF templates are in the resources folder</li>"
            + "  <li><b>Preview not showing:</b> Try regenerating the certificate</li>"
            + "  <li><b>Buttons disabled:</b> Make sure all required fields are filled</li>"
            + "</ul>"
            + "<br>"
            + "<p style='color: #666;'><i>💡 For further assistance, contact the Barangay MIS Office.</i></p>"
            + "</html>";

        textPane.setText(content);

        JScrollPane scrollPane = new JScrollPane(textPane);
        scrollPane.setBorder(null);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Creates the "About" panel
     */
    private JPanel createAboutPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        ImageIcon logoIcon = new ImageIcon(
            new ImageIcon(getClass().getResource("/assets/logo.png"))
                .getImage().getScaledInstance(100, 90, Image.SCALE_SMOOTH)
        );
        JLabel logoLabel = new JLabel(logoIcon);
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel("Barangay 84 Zone 10");
        titleLabel.setFont(new Font("Dialog", Font.BOLD, 26));
        titleLabel.setForeground(new Color(0, 125, 33));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Management Information System");
        subtitleLabel.setFont(new Font("Dialog", Font.PLAIN, 16));
        subtitleLabel.setForeground(Color.GRAY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel versionLabel = new JLabel("Version 1.0");
        versionLabel.setFont(new Font("Dialog", Font.BOLD, 13));
        versionLabel.setForeground(Color.GRAY);
        versionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextArea descArea = new JTextArea(
            "This system is designed to help barangay officials manage\n"
            + "resident records, track beneficiaries, and generate official\n"
            + "certificates efficiently and effectively.\n\n"
            + "Developed with modern technologies to provide a seamless\n"
            + "and user-friendly experience for all barangay staff.\n\n"
            + "🛠️ Technologies Used:\n"
            + "   • Java Swing - GUI Framework\n"
            + "   • Apache PDFBox - PDF Generation\n"
            + "   • OpenCV - Camera Capture\n\n"
            + "👨‍💻 Developed by: Falcon Developer\n"
            + "📅 © 2026 Barangay 84 Zone 10. All Rights Reserved."
        );
        descArea.setFont(new Font("Dialog", Font.PLAIN, 12));
        descArea.setForeground(Color.DARK_GRAY);
        descArea.setBackground(Color.WHITE);
        descArea.setEditable(false);
        descArea.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(logoLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        panel.add(titleLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(subtitleLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(versionLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 20)));
        panel.add(descArea);

        return panel;
    }

    private void logLogout(String username) {
        String sql = "UPDATE login_logs SET LOGOUT_TIME = ?, SESSION_DURATION = TIMESTAMPDIFF(SECOND, LOGIN_TIME, ?) " +
                    "WHERE USERNAME = ? AND LOGOUT_TIME IS NULL ORDER BY LOGIN_TIME DESC LIMIT 1";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            java.sql.Timestamp now = new java.sql.Timestamp(new java.util.Date().getTime());
            pstmt.setTimestamp(1, now);
            pstmt.setTimestamp(2, now);
            pstmt.setString(3, username);
            pstmt.executeUpdate();
            
            System.out.println("Logout logged for: " + username);
            
        } catch (SQLException e) {
            System.out.println("Error logging logout: " + e.getMessage());
        }
    }
}