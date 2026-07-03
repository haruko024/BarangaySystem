package codes;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.*;
import java.sql.*;
import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.filechooser.FileNameExtensionFilter;

public class Monitor {

    private JFrame frame;
    private JTable table;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private Timer refreshTimer;
    private int refreshInterval = 5000;
    private JComboBox<String> intervalCombo;
    private JButton refreshButton;
    private JButton stopRefreshButton;
    private JTextField searchField;
    private JLabel recordCountLabel;
    private JPanel mainPanel;
    private JPanel topPanel;
    private JPanel bottomPanel;
    private JScrollPane scrollPane;
    private javax.swing.Timer dateTimeTimer;
    
    // Responsive font sizes
    private int titleFontSize = 28;
    private int headerFontSize = 14;
    private int mainFontSize = 13;
    private int buttonFontSize = 14;
    
    // Barangay Official Colors
    private static final Color BARANGAY_PRIMARY = new Color(34, 85, 51);
    private static final Color BARANGAY_PRIMARY_DARK = new Color(25, 64, 38);
    private static final Color BARANGAY_PRIMARY_LIGHT = new Color(46, 112, 67);
    
    private static final Color BARANGAY_SECONDARY = new Color(212, 175, 55);
    private static final Color BARANGAY_SECONDARY_DARK = new Color(170, 140, 44);
    private static final Color BARANGAY_SECONDARY_LIGHT = new Color(230, 200, 80);
    
    private static final Color BARANGAY_DANGER = new Color(165, 42, 42);
    private static final Color BARANGAY_DANGER_DARK = new Color(132, 34, 34);
    private static final Color BARANGAY_DANGER_LIGHT = new Color(198, 50, 50);
    
    private static final Color BARANGAY_INFO = new Color(44, 62, 80);
    private static final Color BARANGAY_INFO_DARK = new Color(35, 50, 64);
    private static final Color BARANGAY_INFO_LIGHT = new Color(53, 74, 96);
    
    private static final Color BARANGAY_WARNING = new Color(205, 133, 63);
    private static final Color BARANGAY_WARNING_DARK = new Color(164, 106, 50);
    private static final Color BARANGAY_WARNING_LIGHT = new Color(220, 160, 80);
    
    private static final Color BARANGAY_SUCCESS = new Color(34, 139, 34);
    private static final Color BARANGAY_SUCCESS_DARK = new Color(27, 111, 27);
    private static final Color BARANGAY_SUCCESS_LIGHT = new Color(41, 167, 41);
    
    private static final Color BARANGAY_GRAY = new Color(102, 102, 102);
    private static final Color BARANGAY_GRAY_DARK = new Color(82, 82, 82);
    private static final Color BARANGAY_GRAY_LIGHT = new Color(122, 122, 122);
    
    // Header column colors
    private static final Color HEADER_BG = new Color(44, 62, 80);
    private static final Color HEADER_FG = Color.WHITE;
    
    // Light Mode Colors
    private static final Color LIGHT_BG = new Color(248, 244, 234);
    private static final Color LIGHT_SURFACE = Color.WHITE;
    private static final Color LIGHT_TEXT = new Color(50, 50, 50);
    private static final Color LIGHT_ALT_ROW = new Color(245, 242, 235);

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            UIManager.put("OptionPane.messageFont", new Font("Dialog", Font.PLAIN, 15));
            UIManager.put("OptionPane.buttonFont", new Font("Dialog", Font.PLAIN, 14));
            UIManager.put("TextField.font", new Font("Dialog", Font.PLAIN, 14));
            UIManager.put("TextArea.font", new Font("Dialog", Font.PLAIN, 14));
            UIManager.put("ComboBox.font", new Font("Dialog", Font.PLAIN, 13));
            UIManager.put("Label.font", new Font("Dialog", Font.PLAIN, 14));
            UIManager.put("Button.font", new Font("Dialog", Font.PLAIN, 13));
            UIManager.put("Table.font", new Font("Dialog", Font.PLAIN, 13));
            UIManager.put("TableHeader.font", new Font("Dialog", Font.BOLD, 14));
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        EventQueue.invokeLater(() -> {
            try {
                Monitor window = new Monitor();
                window.frame.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, 
                    "Error starting Barangay Monitor: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    public Monitor() {
        initialize();
        loadLoginLogs();
        startAutoRefresh();
    }

    private void initialize() {
        frame = new JFrame("Barangay e-Services - Login Activity Monitor");
        frame.setBackground(new Color(0, 125, 33));
        frame.setIconImage(Toolkit.getDefaultToolkit().getImage(Monitor.class.getResource("/resources/icon1.png")));
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setMinimumSize(new Dimension(900, 600));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getContentPane().setLayout(new BorderLayout());
        
        frame.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustFontSizes();
            }
        });
        
        mainPanel = new JPanel(new BorderLayout());
        mainPanel.setForeground(new Color(0, 0, 0));
        mainPanel.setBackground(new Color(0, 125, 33));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        
        setupTable();
        
        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BARANGAY_SECONDARY, 2),
            BorderFactory.createEmptyBorder(0, 0, 0, 0)
        ));
        scrollPane.getViewport().setBackground(LIGHT_SURFACE);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        
        topPanel = createTopPanel();
        mainPanel.add(topPanel, BorderLayout.NORTH);
        
        bottomPanel = createBottomPanel();
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        
        frame.getContentPane().add(mainPanel);
        
        applyLightMode();
        setupKeyboardShortcuts();
        
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                stopAutoRefresh();
                if (dateTimeTimer != null) {
                    dateTimeTimer.stop();
                }
            }
        });
    }
    
    private void adjustFontSizes() {
        int width = frame.getWidth();
        if (width >= 1400) {
            titleFontSize = 32;
            headerFontSize = 16;
            mainFontSize = 14;
            buttonFontSize = 15;
        } else if (width >= 1000) {
            titleFontSize = 28;
            headerFontSize = 14;
            mainFontSize = 13;
            buttonFontSize = 14;
        } else {
            titleFontSize = 24;
            headerFontSize = 13;
            mainFontSize = 12;
            buttonFontSize = 13;
        }
        
        table.setFont(new Font("Dialog", Font.PLAIN, mainFontSize));
        table.setRowHeight(mainFontSize + 22);
        table.getTableHeader().setFont(new Font("Dialog", Font.BOLD, headerFontSize));
        searchField.setFont(new Font("Dialog", Font.PLAIN, mainFontSize));
        intervalCombo.setFont(new Font("Dialog", Font.PLAIN, mainFontSize));
        statusLabel.setFont(new Font("Dialog", Font.PLAIN, Math.max(12, mainFontSize - 1)));
        recordCountLabel.setFont(new Font("Dialog", Font.PLAIN, Math.max(12, mainFontSize - 1)));
        
        table.repaint();
    }
    
    private void setupTable() {
        String[] columns = {"Log ID", "Username", "Full Name", "Login Time", "Logout Time", 
                           "IP Address", "Status", "Duration (min)"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        table = new JTable(tableModel);
        table.setRowHeight(38);
        table.setFont(new Font("Dialog", Font.PLAIN, mainFontSize));
        table.setShowGrid(true);
        table.setGridColor(new Color(220, 215, 200));
        table.setIntercellSpacing(new Dimension(10, 8));
        table.setSelectionBackground(BARANGAY_SECONDARY);
        table.setSelectionForeground(Color.BLACK);
        table.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(110);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);
        table.getColumnModel().getColumn(3).setPreferredWidth(160);
        table.getColumnModel().getColumn(4).setPreferredWidth(160);
        table.getColumnModel().getColumn(5).setPreferredWidth(140);
        table.getColumnModel().getColumn(6).setPreferredWidth(110);
        table.getColumnModel().getColumn(7).setPreferredWidth(110);
        
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Dialog", Font.BOLD, headerFontSize));
        header.setPreferredSize(new Dimension(header.getWidth(), 45));
        header.setDefaultRenderer(new CustomHeaderRenderer());
        
        table.getColumnModel().getColumn(6).setCellRenderer(new StatusCellRenderer());
        
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        table.getColumnModel().getColumn(7).setCellRenderer(centerRenderer);
    }
    
    private class CustomHeaderRenderer extends JLabel implements TableCellRenderer {
        
        public CustomHeaderRenderer() {
            setFont(new Font("Dialog", Font.BOLD, headerFontSize));
            setForeground(HEADER_FG);
            setHorizontalAlignment(JLabel.CENTER);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 1, BARANGAY_SECONDARY),
                BorderFactory.createEmptyBorder(10, 8, 10, 8)
            ));
            setOpaque(true);
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            
            setText(value != null ? value.toString() : "");
            
            switch(column) {
                case 0: setBackground(new Color(35, 50, 64)); break;
                case 1: setBackground(new Color(38, 54, 70)); break;
                case 2: setBackground(new Color(41, 58, 76)); break;
                case 3: setBackground(new Color(44, 62, 80)); break;
                case 4: setBackground(new Color(44, 62, 80)); break;
                case 5: setBackground(new Color(41, 58, 76)); break;
                case 6: setBackground(new Color(38, 54, 70)); break;
                case 7: setBackground(new Color(35, 50, 64)); break;
                default: setBackground(HEADER_BG);
            }
            
            String[] tooltips = {
                "Record ID number", "User's login username", "Complete name of user",
                "Date and time user logged in", "Date and time user logged out",
                "IP address of user's device", "Login attempt status (Success/Failed)",
                "Total session duration in minutes"
            };
            setToolTipText(tooltips[column]);
            
            return this;
        }
    }
    
    private class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setFont(new Font("Dialog", Font.BOLD, mainFontSize));
            setHorizontalAlignment(JLabel.CENTER);
            
            if (value != null && !isSelected) {
                String status = value.toString().toUpperCase();
                if (status.contains("SUCCESS")) {
                    setForeground(BARANGAY_SUCCESS);
                    setText("✓ " + status);
                } else if (status.contains("FAILED")) {
                    setForeground(BARANGAY_DANGER);
                    setText("✗ " + status);
                } else {
                    setForeground(BARANGAY_WARNING);
                    setText("⚠ " + status);
                }
            }
            return c;
        }
    }
    
    private JPanel createTopPanel() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(0, 125, 33));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 20, 0));
        
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(new Color(0, 125, 33));
        titlePanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        
        JPanel leftTitlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        leftTitlePanel.setBackground(new Color(0, 125, 33));
        
        try {
            ImageIcon logoIcon = new ImageIcon(Monitor.class.getResource("/resources/icon1.png"));
            Image logoImage = logoIcon.getImage().getScaledInstance(60, 60, Image.SCALE_SMOOTH);
            JLabel sealLabel = new JLabel(new ImageIcon(logoImage));
            leftTitlePanel.add(sealLabel);
        } catch (Exception e) {
            JLabel sealLabel = new JLabel("🏛️");
            sealLabel.setFont(new Font("Dialog", Font.PLAIN, 42));
            leftTitlePanel.add(sealLabel);
            System.err.println("Could not load logo image: " + e.getMessage());
        }
        
        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setBackground(new Color(0, 125, 33));
        
        JLabel titleLabel = new JLabel("Barangay e-Services");
        titleLabel.setFont(new Font("Dialog", Font.BOLD, titleFontSize));
        titleLabel.setForeground(new Color(255, 255, 255));
        textPanel.add(titleLabel);
        
        JLabel subtitleLabel = new JLabel("Login Activity Monitoring System");
        subtitleLabel.setFont(new Font("Dialog", Font.PLAIN, Math.max(13, mainFontSize - 1)));
        subtitleLabel.setForeground(new Color(255, 255, 255));
        textPanel.add(subtitleLabel);
        
        leftTitlePanel.add(textPanel);
        titlePanel.add(leftTitlePanel, BorderLayout.WEST);
        
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightPanel.setBackground(new Color(0, 125, 33));
        
        JLabel dateTimeLabel = new JLabel();
        dateTimeLabel.setFont(new Font("Dialog", Font.BOLD, Math.max(13, mainFontSize - 1)));
        dateTimeLabel.setForeground(new Color(255, 255, 255));
        rightPanel.add(dateTimeLabel);
        
        updateDateTime(dateTimeLabel);
        dateTimeTimer = new javax.swing.Timer(60000, e -> updateDateTime(dateTimeLabel));
        dateTimeTimer.start();
        
        titlePanel.add(rightPanel, BorderLayout.EAST);
        
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 12));
        controlPanel.setBackground(LIGHT_BG);
        controlPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(210, 200, 180)),
            BorderFactory.createEmptyBorder(12, 0, 12, 0)
        ));
        
        JLabel searchIcon = new JLabel("🔍");
        searchIcon.setFont(new Font("Dialog", Font.PLAIN, 16));
        controlPanel.add(searchIcon);
        
        searchField = new JTextField(18);
        searchField.setFont(new Font("Dialog", Font.PLAIN, mainFontSize));
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BARANGAY_GRAY, 1),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        controlPanel.add(searchField);
        
        JButton searchButton = createInteractiveButton("Search", BARANGAY_INFO, BARANGAY_INFO_LIGHT, BARANGAY_INFO_DARK);
        searchButton.addActionListener(e -> {
            String username = searchField.getText().trim();
            if (!username.isEmpty()) {
                loadFilteredLogs(username);
                updateStatus("Filtered by: " + username, true);
            } else {
                loadLoginLogs();
            }
        });
        controlPanel.add(searchButton);
        
        JButton resetButton = createInteractiveButton("Reset", BARANGAY_GRAY, BARANGAY_GRAY_LIGHT, BARANGAY_GRAY_DARK);
        resetButton.addActionListener(e -> {
            searchField.setText("");
            loadLoginLogs();
            updateStatus("All records displayed", true);
        });
        controlPanel.add(resetButton);
        
        controlPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        
        JButton exportButton = createInteractiveButton("Export CSV", BARANGAY_SUCCESS, BARANGAY_SUCCESS_LIGHT, BARANGAY_SUCCESS_DARK);
        exportButton.addActionListener(e -> exportToCSV());
        controlPanel.add(exportButton);
        
        JButton helpButton = createInteractiveButton("Help Guide", BARANGAY_SECONDARY, BARANGAY_SECONDARY_LIGHT, BARANGAY_SECONDARY_DARK);
        helpButton.addActionListener(e -> showHelpDialog());
        controlPanel.add(helpButton);
        
        controlPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        
        refreshButton = createInteractiveButton("Refresh Now", BARANGAY_PRIMARY, BARANGAY_PRIMARY_LIGHT, BARANGAY_PRIMARY_DARK);
        refreshButton.addActionListener(e -> loadLoginLogs());
        controlPanel.add(refreshButton);
        
        controlPanel.add(new JLabel("Auto:"));
        
        String[] intervals = {"2 sec", "5 sec", "10 sec", "30 sec", "1 min", "Off"};
        intervalCombo = new JComboBox<>(intervals);
        intervalCombo.setSelectedIndex(1);
        intervalCombo.setFont(new Font("Dialog", Font.PLAIN, mainFontSize));
        intervalCombo.setBackground(LIGHT_SURFACE);
        intervalCombo.setForeground(LIGHT_TEXT);
        intervalCombo.setBorder(BorderFactory.createLineBorder(BARANGAY_GRAY));
        intervalCombo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        intervalCombo.addActionListener(e -> {
            String selected = (String) intervalCombo.getSelectedItem();
            if ("Off".equals(selected)) {
                stopAutoRefresh();
                updateStatus("Auto-refresh turned OFF", false);
            } else {
                switch(selected) {
                    case "2 sec": refreshInterval = 2000; break;
                    case "5 sec": refreshInterval = 5000; break;
                    case "10 sec": refreshInterval = 10000; break;
                    case "30 sec": refreshInterval = 30000; break;
                    case "1 min": refreshInterval = 60000; break;
                }
                stopAutoRefresh();
                startAutoRefresh();
                updateStatus("Auto-refresh: " + selected, false);
            }
        });
        controlPanel.add(intervalCombo);
        
        stopRefreshButton = createInteractiveButton("Stop", BARANGAY_DANGER, BARANGAY_DANGER_LIGHT, BARANGAY_DANGER_DARK);
        stopRefreshButton.addActionListener(e -> {
            stopAutoRefresh();
            intervalCombo.setSelectedItem("Off");
            updateStatus("Auto-refresh stopped", false);
        });
        controlPanel.add(stopRefreshButton);
        
        // LOGOUT BUTTON - Added here
        controlPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        
        JButton logoutButton = createInteractiveButton("Logout", BARANGAY_DANGER, BARANGAY_DANGER_LIGHT, BARANGAY_DANGER_DARK);
        logoutButton.addActionListener(e -> performLogout());
        controlPanel.add(logoutButton);
        
        topPanel.add(titlePanel, BorderLayout.NORTH);
        topPanel.add(controlPanel, BorderLayout.CENTER);
        
        return topPanel;
    }
    
    // LOGOUT METHOD - Modified to return to LoginForm
    private void performLogout() {
        int confirm = JOptionPane.showConfirmDialog(
            frame,
            "Are you sure you want to logout from Barangay e-Services?\n\nYour current session will be terminated.",
            "Confirm Logout",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        
        if (confirm == JOptionPane.YES_OPTION) {
            // Log the logout activity
            logLogout(LoginForm.getCurrentLoggedInUser());
            
            // Stop auto-refresh
            stopAutoRefresh();
            if (dateTimeTimer != null) {
                dateTimeTimer.stop();
            }
            
            // Clear static login info
            LoginForm.getCurrentLoggedInUser(); // Just to ensure class is loaded
            
            // Close the Monitor window
            frame.dispose();
            
            // Show logout confirmation
//            JOptionPane.showMessageDialog(
//                null,
//                "✓ Successfully logged out from Barangay e-Services.\n\nThank you for using the system!",
//                "Logout Successful",
//                JOptionPane.INFORMATION_MESSAGE
//            );
            
            // Return to LoginForm
            EventQueue.invokeLater(() -> {
                LoginForm loginForm = new LoginForm();
                loginForm.setVisible(true);
            });
        }
    }
    
    // Method to log logout activity
    private void logLogout(String username) {
        if (username == null || username.isEmpty()) {
            return;
        }
        
        String sql = "UPDATE login_logs SET logout_time = ? WHERE username = ? AND logout_time IS NULL ORDER BY login_time DESC LIMIT 1";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setTimestamp(1, new java.sql.Timestamp(new Date().getTime()));
            pstmt.setString(2, username);
            int updated = pstmt.executeUpdate();
            
            if (updated > 0) {
                System.out.println("Logout recorded for user: " + username);
            } else {
                System.out.println("No active session found for user: " + username);
            }
            
        } catch (SQLException e) {
            System.out.println("Error logging logout: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void updateDateTime(JLabel label) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, MMMM d, yyyy | hh:mm a");
        label.setText(dateFormat.format(new Date()));
    }
    
    private JButton createInteractiveButton(String text, Color baseColor, Color hoverColor, Color pressColor) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                if (getModel().isPressed()) {
                    g2d.setColor(pressColor);
                } else if (getModel().isRollover()) {
                    g2d.setColor(hoverColor);
                } else {
                    g2d.setColor(baseColor);
                }
                
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2d.dispose();
                super.paintComponent(g);
            }
        };
        
        button.setFont(new Font("Dialog", Font.BOLD, buttonFontSize));
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.WHITE, 2),
                    BorderFactory.createEmptyBorder(6, 16, 6, 16)
                ));
                button.repaint();
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
                button.repaint();
            }
        });
        
        return button;
    }
    
    private JPanel createBottomPanel() {
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(LIGHT_BG);
        bottomPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, BARANGAY_SECONDARY),
            BorderFactory.createEmptyBorder(12, 15, 10, 15)
        ));
        
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statusPanel.setBackground(LIGHT_BG);
        
        JLabel statusIcon = new JLabel("●");
        statusIcon.setFont(new Font("Dialog", Font.PLAIN, 12));
        statusIcon.setForeground(BARANGAY_SUCCESS);
        statusPanel.add(statusIcon);
        
        statusLabel = new JLabel("System Ready | Barangay e-Services Active");
        statusLabel.setFont(new Font("Dialog", Font.PLAIN, Math.max(12, mainFontSize - 1)));
        statusLabel.setForeground(BARANGAY_GRAY);
        statusPanel.add(statusLabel);
        
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        statsPanel.setBackground(LIGHT_BG);
        
        updateStatistics();
        
        JLabel statsIcon = new JLabel("📋");
        statsIcon.setFont(new Font("Dialog", Font.PLAIN, 14));
        statsPanel.add(statsIcon);
        
        recordCountLabel = new JLabel("Total Records: 0");
        recordCountLabel.setFont(new Font("Dialog", Font.PLAIN, Math.max(12, mainFontSize - 1)));
        recordCountLabel.setForeground(BARANGAY_GRAY);
        statsPanel.add(recordCountLabel);
        
        JLabel versionLabel = new JLabel("v1.0 | Barangay Management Information System");
        versionLabel.setFont(new Font("Dialog", Font.PLAIN, Math.max(11, mainFontSize - 2)));
        versionLabel.setForeground(BARANGAY_GRAY);
        statsPanel.add(versionLabel);
        
        bottomPanel.add(statusPanel, BorderLayout.WEST);
        bottomPanel.add(statsPanel, BorderLayout.EAST);
        
        return bottomPanel;
    }
    
    private void updateStatistics() {
        javax.swing.Timer statsTimer = new javax.swing.Timer(30000, e -> {
            int rowCount = tableModel.getRowCount();
            recordCountLabel.setText("Total Records: " + rowCount);
        });
        statsTimer.setRepeats(true);
        statsTimer.start();
    }
    
    private void exportToCSV() {
        if (tableModel.getRowCount() == 0) {
            showProfessionalDialog("Export Error", "No data available to export!", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Barangay Report");
        fileChooser.setSelectedFile(new File("barangay_login_report_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".csv"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Files", "csv"));
        
        if (fileChooser.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() {
                    exportData(fileChooser.getSelectedFile());
                    return null;
                }
            };
            worker.execute();
        }
    }
    
    private void exportData(File file) {
        try (PrintWriter writer = new PrintWriter(file)) {
            writer.println("# Barangay e-Services Login Activity Report");
            writer.println("# Generated: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            writer.println("# Total Records: " + tableModel.getRowCount());
            writer.println();
            
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < table.getColumnCount(); i++) {
                sb.append("\"").append(table.getColumnName(i)).append("\"");
                if (i < table.getColumnCount() - 1) sb.append(",");
            }
            writer.println(sb.toString());
            
            for (int i = 0; i < tableModel.getRowCount(); i++) {
                sb = new StringBuilder();
                for (int j = 0; j < table.getColumnCount(); j++) {
                    Object value = tableModel.getValueAt(i, j);
                    String cellValue = value != null ? escapeCsv(value.toString()) : "";
                    sb.append("\"").append(cellValue).append("\"");
                    if (j < table.getColumnCount() - 1) sb.append(",");
                }
                writer.println(sb.toString());
            }
            
            writer.println();
            writer.println("# End of Report - Barangay e-Services");
            
            SwingUtilities.invokeLater(() -> {
                updateStatus("Exported " + tableModel.getRowCount() + " records to CSV", true);
                showProfessionalDialog("Export Complete", 
                    "✓ Successfully exported " + tableModel.getRowCount() + " records!\n📁 File: " + file.getName(),
                    JOptionPane.INFORMATION_MESSAGE);
            });
            
        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> {
                updateStatus("Export failed", false);
                showProfessionalDialog("Export Error", "✗ Error exporting data:\n" + e.getMessage(), JOptionPane.ERROR_MESSAGE);
            });
        }
    }
    
    private String escapeCsv(String value) {
        if (value == null) return "";
        return value.replace("\"", "\"\"");
    }
    
    private void showHelpDialog() {
        JDialog helpDialog = new JDialog(frame, "Barangay e-Services - User Guide", true);
        helpDialog.setSize(950, 750);
        helpDialog.setLocationRelativeTo(frame);
        helpDialog.setMinimumSize(new Dimension(700, 600));
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));
        panel.setBackground(LIGHT_BG);
        
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(LIGHT_BG);
        titlePanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        
        JLabel titleLabel = new JLabel("🏛️ BARANGAY E-SERVICES - USER GUIDE");
        titleLabel.setFont(new Font("Dialog", Font.BOLD, 28));
        titleLabel.setForeground(BARANGAY_PRIMARY);
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        titlePanel.add(titleLabel, BorderLayout.CENTER);
        
        JLabel subtitleLabel = new JLabel("Login Activity Monitoring System Documentation");
        subtitleLabel.setFont(new Font("Dialog", Font.PLAIN, 16));
        subtitleLabel.setForeground(BARANGAY_GRAY);
        subtitleLabel.setHorizontalAlignment(JLabel.CENTER);
        titlePanel.add(subtitleLabel, BorderLayout.SOUTH);
        
        panel.add(titlePanel, BorderLayout.NORTH);
        
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("Dialog", Font.PLAIN, 14));
        textArea.setMargin(new Insets(15, 15, 15, 15));
        textArea.setBackground(LIGHT_SURFACE);
        textArea.setForeground(LIGHT_TEXT);
        
        String helpText = """
            ╔══════════════════════════════════════════════════════════════════════════════════╗
            ║                    BARANGAY LOGIN ACTIVITY MONITOR - USER GUIDE                                    ║   
            ╚══════════════════════════════════════════════════════════════════════════════════╝
            
            ┌─ 📋 SYSTEM OVERVIEW ──────────────────────────────────────────────────────────┐
            │  This system monitors and records all login activities for Barangay residents    					
            │  and officials accessing the e-Services portal. It provides real-time tracking   
            │  of authentication attempts, user sessions, and security events.                 
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ┌─ 🔍 SEARCH AND FILTER FUNCTIONS ──────────────────────────────────────────────┐
            │  • Enter resident's username in the search field                                 
            │  • Click "Search" button to filter records                                       
            │  • Click "Reset" to clear filters and show all records                           
            │  • Press Ctrl+F to quickly focus on search field                                 
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ┌─ 🔄 MONITORING CONTROLS ──────────────────────────────────────────────────────┐
            │  • Auto-refresh: Choose from 2s, 5s, 10s, 30s, 1min intervals                    
            │  • Manual Refresh: Click "Refresh Now" button or press F5                        
            │  • Stop Auto-refresh: Click "Stop" button or select "Off" from dropdown          
            │  • System automatically updates display at selected intervals                    
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ┌─ 📊 EXPORT FUNCTION ───────────────────────────────────────────────────────────┐
            │  • Export CSV: Save current view as CSV file for Excel/Spreadsheet analysis      
            │  • Files are timestamped for proper documentation                                
            │  • Exported files include Barangay header information                           
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ┌─ 🎨 INTERACTIVE FEATURES ──────────────────────────────────────────────────────┐
            │  • Buttons change color on hover and click with smooth animations                
            │  • Responsive Design: Window resizing automatically adjusts font sizes           
            │  • Color Coding: Green=Success, Red=Failed, Orange=Warning                       
            │  • Professional table header styling with column-specific colors                 
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ┌─ 📈 STATUS INDICATORS ─────────────────────────────────────────────────────────┐
            │  • ✓ Green - Successful barangay login                                           
            │  • ✗ Red - Failed login attempt                                                  
            │  • ⚠ Orange - Warning or suspicious activity                                    
            │  • Status bar shows current system state and last update time                   
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ┌─ ⌨️ KEYBOARD SHORTCUTS ──────────────────────────────────────────────────────┐
            │  • F5 - Manual refresh                                                          
            │  • Ctrl+F - Search field focus                                                   
            │  • Esc - Close dialogs                                                          
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ┌─ 🔒 SECURITY NOTES ─────────────────────────────────────────────────────────────┐
            │  • All login attempts are logged for audit purposes                             
            │  • IP addresses are recorded for security tracking                               
            │  • Session durations help monitor user activity                                 
            │  • Exported reports can be used for barangay documentation                      
            └──────────────────────────────────────────────────────────────────────────────────┘
            
            ══════════════════════════════════════════════════════════════════════════════════
            📞 For technical support, contact: Falcon Developer
            📧 Email: it-support@barangay.gov.ph
            🏛️ Version: 1.0 | Last Updated: 2026
            ══════════════════════════════════════════════════════════════════════════════════
            """;
        
        textArea.setText(helpText);
        textArea.setCaretPosition(0);
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(BARANGAY_SECONDARY, 2));
        scrollPane.getViewport().setBackground(LIGHT_SURFACE);
        
        JButton closeButton = createInteractiveButton("Close Guide", BARANGAY_PRIMARY, BARANGAY_PRIMARY_LIGHT, BARANGAY_PRIMARY_DARK);
        closeButton.addActionListener(e -> helpDialog.dispose());
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(15, 0, 0, 0));
        buttonPanel.setBackground(LIGHT_BG);
        buttonPanel.add(closeButton);
        
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        helpDialog.getContentPane().add(panel);
        helpDialog.setVisible(true);
    }
    
    private void showProfessionalDialog(String title, String message, int type) {
        UIManager.put("OptionPane.background", LIGHT_BG);
        UIManager.put("Panel.background", LIGHT_BG);
        UIManager.put("OptionPane.messageForeground", LIGHT_TEXT);
        
        JOptionPane optionPane = new JOptionPane(message, type);
        optionPane.setFont(new Font("Dialog", Font.PLAIN, 14));
        
        JDialog dialog = optionPane.createDialog(frame, title);
        
        for (Component comp : optionPane.getComponents()) {
            if (comp instanceof JButton) {
                JButton btn = (JButton) comp;
                btn.setFont(new Font("Dialog", Font.BOLD, 13));
                btn.setBackground(BARANGAY_INFO);
                btn.setForeground(Color.WHITE);
                btn.setFocusPainted(false);
                btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
        }
        
        dialog.setVisible(true);
    }
    
    private void applyLightMode() {
        mainPanel.setBackground(LIGHT_BG);
        topPanel.setBackground(LIGHT_BG);
        bottomPanel.setBackground(LIGHT_BG);
        
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    if (row % 2 == 0) {
                        c.setBackground(LIGHT_SURFACE);
                    } else {
                        c.setBackground(LIGHT_ALT_ROW);
                    }
                    c.setForeground(LIGHT_TEXT);
                } else {
                    c.setBackground(BARANGAY_SECONDARY);
                    c.setForeground(Color.BLACK);
                }
                return c;
            }
        });
        
        intervalCombo.setBackground(LIGHT_SURFACE);
        intervalCombo.setForeground(LIGHT_TEXT);
        
        table.repaint();
        frame.getContentPane().repaint();
    }
    
    private void setupKeyboardShortcuts() {
        frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke("F5"), "refresh");
        frame.getRootPane().getActionMap().put("refresh", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadLoginLogs();
            }
        });
        
        frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke("control F"), "focusSearch");
        frame.getRootPane().getActionMap().put("focusSearch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchField.requestFocus();
            }
        });
    }
    
    private void loadLoginLogs() {
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                loadLogsFromDatabase(null);
                return null;
            }
            
            @Override
            protected void done() {
                if (refreshButton != null) {
                    refreshButton.setEnabled(true);
                }
                updateStatus("Data updated at " + getCurrentTime(), true);
            }
        };
        if (refreshButton != null) {
            refreshButton.setEnabled(false);
            javax.swing.Timer enableTimer = new javax.swing.Timer(1000, e -> refreshButton.setEnabled(true));
            enableTimer.setRepeats(false);
            enableTimer.start();
        }
        worker.execute();
    }
    
    private void loadFilteredLogs(String username) {
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                loadLogsFromDatabase(username);
                return null;
            }
        };
        worker.execute();
    }
    
    private void loadLogsFromDatabase(String filterUsername) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();
            
            if (conn == null) {
                SwingUtilities.invokeLater(() -> {
                    updateStatus("Database connection failed", false);
                    showProfessionalDialog("Connection Error", 
                        "Cannot connect to Barangay database.\nPlease check your configuration.",
                        JOptionPane.ERROR_MESSAGE);
                });
                return;
            }
            
            String query = "SELECT log_id, username, COALESCE(full_name, username) as full_name, " +
                          "login_time, logout_time, ip_address, status, " +
                          "TIMESTAMPDIFF(MINUTE, login_time, COALESCE(logout_time, NOW())) as duration " +
                          "FROM login_logs WHERE 1=1";
            
            if (filterUsername != null && !filterUsername.isEmpty()) {
                query += " AND username LIKE ?";
            }
            query += " ORDER BY login_time DESC";
            
            pstmt = conn.prepareStatement(query);
            
            if (filterUsername != null && !filterUsername.isEmpty()) {
                pstmt.setString(1, "%" + filterUsername + "%");
            }
            
            rs = pstmt.executeQuery();
            
            SwingUtilities.invokeLater(() -> tableModel.setRowCount(0));
            
            int rowCount = 0;
            while (rs.next()) {
                final Object[] row = {
                    rs.getInt("log_id"),
                    rs.getString("username"),
                    rs.getString("full_name"),
                    formatTimestamp(rs.getTimestamp("login_time")),
                    formatTimestamp(rs.getTimestamp("logout_time")),
                    rs.getString("ip_address"),
                    rs.getString("status"),
                    rs.getInt("duration")
                };
                
                SwingUtilities.invokeLater(() -> tableModel.addRow(row));
                rowCount++;
            }
            
            final int finalRowCount = rowCount;
            SwingUtilities.invokeLater(() -> {
                recordCountLabel.setText("Total Records: " + finalRowCount);
            });
            
        } catch (SQLException e) {
            SwingUtilities.invokeLater(() -> {
                updateStatus("Database error occurred", false);
                showProfessionalDialog("Database Error", 
                    "Error accessing Barangay database.\n" + e.getMessage(),
                    JOptionPane.ERROR_MESSAGE);
            });
            e.printStackTrace();
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    private String formatTimestamp(Timestamp timestamp) {
        if (timestamp == null) return "";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return sdf.format(timestamp);
    }
    
    private String getCurrentTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss a");
        return sdf.format(new Date());
    }
    
    private void updateStatus(String message, boolean isSuccess) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("● " + message);
            if (isSuccess) {
                statusLabel.setForeground(BARANGAY_SUCCESS);
                javax.swing.Timer colorTimer = new javax.swing.Timer(3000, e -> {
                    statusLabel.setForeground(BARANGAY_GRAY);
                });
                colorTimer.setRepeats(false);
                colorTimer.start();
            } else {
                statusLabel.setForeground(BARANGAY_DANGER);
            }
        });
    }
    
    private void startAutoRefresh() {
        if (refreshTimer == null) {
            refreshTimer = new Timer(true);
            refreshTimer.scheduleAtFixedRate(new TimerTask() {
                @Override
                public void run() {
                    loadLoginLogs();
                }
            }, refreshInterval, refreshInterval);
        }
    }
    
    private void stopAutoRefresh() {
        if (refreshTimer != null) {
            refreshTimer.cancel();
            refreshTimer = null;
        }
    }
}
