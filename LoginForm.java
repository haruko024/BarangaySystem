package codes;

import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.net.InetAddress;

import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.JPanel;
import java.awt.Font;
import java.awt.Color;
import javax.swing.JCheckBox;
import javax.swing.JButton;
import java.awt.Cursor;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.JPasswordField;

public class LoginForm {

    private JFrame frmLoginBarangay;
    private JTextField textUsername;
    private String currentUsername;
    private String currentFullName;
    private String currentUserRole;
    private long loginStartTime;
    private static String currentLoggedInUser = null;
    private static String currentLoggedInFullName = null;
    private static String currentLoggedInRole = null;

    public static String getCurrentLoggedInUser() {
        return currentLoggedInUser;
    }
    
    public static String getCurrentLoggedInFullName() {
        return currentLoggedInFullName;
    }
    
    public static String getCurrentLoggedInRole() {
        return currentLoggedInRole;
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    LoginForm window = new LoginForm();
                    window.frmLoginBarangay.setVisible(true);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public void db_connect(String user, String password) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();

            if (conn != null) {
                // Check in admin table first
                String query = "SELECT * FROM admin WHERE username=? AND password=?";
                ps = conn.prepareStatement(query);
                ps.setString(1, user);
                ps.setString(2, password);
                rs = ps.executeQuery();

                if (rs.next()) {
                    currentUsername = user;
                    currentFullName = rs.getString("full_name");
                    if (currentFullName == null || currentFullName.isEmpty()) {
                        currentFullName = user; // Fallback if full_name is null
                    }
                    currentUserRole = rs.getString("role") != null ? rs.getString("role") : "ADMIN";
                    currentLoggedInUser = user;
                    currentLoggedInFullName = currentFullName;
                    currentLoggedInRole = currentUserRole;
                    loginStartTime = System.currentTimeMillis();
                    
                    logLogin(user, currentFullName, "SUCCESS", getIpAddress(), getDeviceInfo(), currentUserRole);
                    
                    JOptionPane.showMessageDialog(frmLoginBarangay,
                            "Login Successful!\nWelcome " + currentFullName + "\nRole: " + currentUserRole,
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);

                    LandingPage.main(null);
                    frmLoginBarangay.dispose();
                    return;
                }
                
                // Close previous resources before checking monitor table
                rs.close();
                ps.close();
                
                // Check in admin_monitor table if not found in admin
                String monitorQuery = "SELECT * FROM admin_monitor WHERE username=? AND password=?";
                ps = conn.prepareStatement(monitorQuery);
                ps.setString(1, user);
                ps.setString(2, password);
                rs = ps.executeQuery();
                
                if (rs.next()) {
                    currentUsername = user;
                    currentFullName = rs.getString("full_name") != null ? rs.getString("full_name") : user;
                    currentUserRole = "MONITOR";
                    currentLoggedInUser = user;
                    currentLoggedInFullName = currentFullName;
                    currentLoggedInRole = currentUserRole;
                    loginStartTime = System.currentTimeMillis();
                    
                    logLogin(user, currentFullName, "SUCCESS", getIpAddress(), getDeviceInfo(), currentUserRole);
                    
                    JOptionPane.showMessageDialog(frmLoginBarangay,
                            "Login Successful!\nWelcome " + currentFullName + "\nRole: MONITOR",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);

                    // Open Monitor instead of LandingPage for monitor role
                    openAppropriateDashboard();
                    frmLoginBarangay.dispose();
                    return;
                }
                
                // If no user found in either table
                logLogin(user, null, "FAILED", getIpAddress(), getDeviceInfo(), null);
                
                JOptionPane.showMessageDialog(frmLoginBarangay,
                        "Invalid username or password.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(frmLoginBarangay,
                    "Database Error: " + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        } finally {
            try {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    private void openAppropriateDashboard() {
        if ("MONITOR".equals(currentUserRole)) {
            // Open Monitor for monitor role
            EventQueue.invokeLater(() -> {
                try {
                    Monitor monitor = new Monitor();
                    monitor.main(null);
                } catch (Exception e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(null,
                        "Error opening Monitor: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                }
            });
        } else {
            // Open LandingPage for admin role
            LandingPage.main(null);
        }
    }

    private void logLogin(String username, String fullName, String status, String ipAddress, String deviceInfo, String role) {
        String sql = "INSERT INTO login_logs (USERNAME, FULL_NAME, LOGIN_TIME, STATUS, IP_ADDRESS, DEVICE_INFO, ROLE) VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            pstmt.setString(2, fullName);
            pstmt.setTimestamp(3, new java.sql.Timestamp(new java.util.Date().getTime()));
            pstmt.setString(4, status);
            pstmt.setString(5, ipAddress);
            pstmt.setString(6, deviceInfo);
            pstmt.setString(7, role);
            pstmt.executeUpdate();
            
            System.out.println("Login logged: " + username + " - " + fullName + " - " + status + " - " + role);
            
        } catch (SQLException e) {
            System.out.println("Error logging login: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getIpAddress() {
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            return localHost.getHostAddress();
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private String getDeviceInfo() {
        try {
            String os = System.getProperty("os.name");
            String osVersion = System.getProperty("os.version");
            String javaVersion = System.getProperty("java.version");
            return os + " " + osVersion + " | Java: " + javaVersion;
        } catch (Exception e) {
            return "Unknown";
        }
    }

    public LoginForm() {
        initialize();
    }

    private void initialize() {
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        int x = (screenSize.width - 449) / 2;
        frmLoginBarangay = new JFrame();
        frmLoginBarangay.setResizable(false);
        frmLoginBarangay.setIconImage(Toolkit.getDefaultToolkit().getImage(LoginForm.class.getResource("/assets/logo.png")));
        frmLoginBarangay.setTitle("Login | Barangay 84 Information System");
        frmLoginBarangay.setBounds(x, 10, 449, 687);
        frmLoginBarangay.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frmLoginBarangay.getContentPane().setLayout(null);
        
        JPanel panel = new JPanel();
        panel.setBounds(0, 0, 433, 648);
        frmLoginBarangay.getContentPane().add(panel);
        
        ImageIcon icon = new ImageIcon(getClass().getResource("/assets/background_login.png"));
        Image img = icon.getImage().getScaledInstance(panel.getWidth(), panel.getHeight(), Image.SCALE_SMOOTH);
        ImageIcon stretchedIcon = new ImageIcon(img);
        panel.setLayout(null);
        
        textUsername = new JTextField();
        textUsername.setForeground(Color.GRAY);
        textUsername.setText("USERNAME");
        textUsername.setFont(new Font("Tahoma", Font.BOLD, 14));
        textUsername.setBounds(97, 294, 291, 38);
        panel.add(textUsername);
        textUsername.setColumns(10);
        textUsername.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (textUsername.getText().equals("USERNAME")) {
                    textUsername.setText("");
                    textUsername.setForeground(Color.BLACK);
                }
            }

            public void focusLost(FocusEvent e) {
                if (textUsername.getText().isEmpty()) {
                    textUsername.setForeground(Color.GRAY);
                    textUsername.setText("USERNAME");
                }
            }
        });
        
        JPasswordField pwdPassword = new JPasswordField();
        pwdPassword.setText("PASSWORD");
        pwdPassword.setForeground(Color.GRAY);
        pwdPassword.setFont(new Font("Tahoma", Font.BOLD, 14));
        pwdPassword.setBounds(97, 364, 291, 38);
        pwdPassword.setEchoChar((char) 0);

        pwdPassword.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (String.valueOf(pwdPassword.getPassword()).equals("PASSWORD")) {
                    pwdPassword.setText("");
                    pwdPassword.setForeground(null);
                    pwdPassword.setEchoChar('•'); 
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (pwdPassword.getPassword().length == 0) {
                    pwdPassword.setText("PASSWORD");
                    pwdPassword.setForeground(Color.GRAY);
                    pwdPassword.setEchoChar((char) 0);
                }
            }
        });

        panel.add(pwdPassword);
        
        JCheckBox chckbxNewCheckBox = new JCheckBox("Show Password");
        chckbxNewCheckBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chckbxNewCheckBox.setOpaque(false);
        chckbxNewCheckBox.setBounds(97, 409, 119, 23);
        panel.add(chckbxNewCheckBox);
        
        chckbxNewCheckBox.addActionListener(e -> {
            if (chckbxNewCheckBox.isSelected()) {
                pwdPassword.setEchoChar((char) 0);
            } else {
                if (!String.valueOf(pwdPassword.getPassword()).equals("PASSWORD")) {
                    pwdPassword.setEchoChar('•');
                }
            }
        });
        
        JButton btnSubmit = new JButton("Submit");
        btnSubmit.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String username = textUsername.getText();
                String password = new String(pwdPassword.getPassword());
                
                // Validate not empty
                if (username.isEmpty() || username.equals("USERNAME") || 
                    password.isEmpty() || password.equals("PASSWORD")) {
                    JOptionPane.showMessageDialog(frmLoginBarangay,
                        "Please enter username and password.",
                        "Input Required",
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }
                
                db_connect(username, password);
            }
        });
        
        frmLoginBarangay.getRootPane().setDefaultButton(btnSubmit);
        btnSubmit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSubmit.setForeground(new Color(255, 255, 255));
        btnSubmit.setFont(new Font("Tahoma", Font.BOLD, 14));
        btnSubmit.setBackground(new Color(0, 125, 33));
        btnSubmit.setBounds(97, 448, 291, 49);
        panel.add(btnSubmit);
        
        JLabel lblBackground = new JLabel(stretchedIcon);
        lblBackground.setBounds(0, 0, 432, 647);
        panel.add(lblBackground);
        
        // Add version label
        JLabel lblVersion = new JLabel("Version 2.0 | © 2026 Barangay 84");
        lblVersion.setFont(new Font("Tahoma", Font.PLAIN, 10));
        lblVersion.setForeground(Color.GRAY);
        lblVersion.setBounds(120, 620, 200, 15);
        panel.add(lblVersion);
    }
    
    public void setVisible(boolean b) {
        frmLoginBarangay.setVisible(b);
    }
}