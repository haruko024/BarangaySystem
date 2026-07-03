package codes;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;

@SuppressWarnings("serial")
public class LoginLogsPanel extends JPanel {
    
    private JTable table;
    private DefaultTableModel model;
    private JTextField searchField;
    private JLabel totalRecordsLabel;
    
    public LoginLogsPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(240, 242, 245));
        
        createTableModel();
        setupTable();
        
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        
        add(createTopBar(), BorderLayout.NORTH);
        add(tableScroll, BorderLayout.CENTER);
        add(createBottomStatusBar(), BorderLayout.SOUTH);
        
        loadLogs();
    }
    
    private void createTableModel() {
        model = new DefaultTableModel(new Object[][]{}, new String[]{
            "LOG ID", "USERNAME", "FULL NAME", "LOGIN TIME", "LOGOUT TIME", 
            "STATUS", "IP ADDRESS", "DEVICE INFO", "DURATION (sec)"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
    
    private void setupTable() {
        table = new JTable(model);
        table.setRowHeight(30);
        table.setFont(new Font("Dialog", Font.PLAIN, 12));
        table.setSelectionBackground(new Color(52, 152, 219));
        table.setSelectionForeground(Color.WHITE);
        table.setShowGrid(true);
        table.setGridColor(new Color(220, 220, 220));
        
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Dialog", Font.BOLD, 12));
        header.setBackground(new Color(44, 62, 80));
        header.setForeground(Color.WHITE);
        
        TableColumnModel columnModel = table.getColumnModel();
        columnModel.getColumn(0).setPreferredWidth(60);
        columnModel.getColumn(1).setPreferredWidth(100);
        columnModel.getColumn(2).setPreferredWidth(150);
        columnModel.getColumn(3).setPreferredWidth(150);
        columnModel.getColumn(4).setPreferredWidth(150);
        columnModel.getColumn(5).setPreferredWidth(80);
        columnModel.getColumn(6).setPreferredWidth(120);
        columnModel.getColumn(7).setPreferredWidth(200);
        columnModel.getColumn(8).setPreferredWidth(100);
    }
    
    private JPanel createTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(52, 73, 94));
        top.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        JLabel title = new JLabel("Login History Logs");
        title.setFont(new Font("Dialog", Font.BOLD, 18));
        title.setForeground(Color.WHITE);
        
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightPanel.setBackground(new Color(52, 73, 94));
        
        searchField = new JTextField(15);
        searchField.setFont(new Font("Dialog", Font.PLAIN, 12));
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 210)),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        searchField.addActionListener(e -> searchLogs());
        
        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.setFont(new Font("Dialog", Font.BOLD, 12));
        refreshBtn.setBackground(new Color(46, 204, 113));
        refreshBtn.setForeground(Color.WHITE);
        refreshBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> loadLogs());
        
        JButton clearSearchBtn = new JButton("Clear Search");
        clearSearchBtn.setFont(new Font("Dialog", Font.BOLD, 12));
        clearSearchBtn.setBackground(new Color(149, 165, 166));
        clearSearchBtn.setForeground(Color.WHITE);
        clearSearchBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clearSearchBtn.addActionListener(e -> {
            searchField.setText("");
            loadLogs();
        });
        
        rightPanel.add(new JLabel("🔍 Search: "));
        rightPanel.add(searchField);
        rightPanel.add(refreshBtn);
        rightPanel.add(clearSearchBtn);
        
        top.add(title, BorderLayout.WEST);
        top.add(rightPanel, BorderLayout.EAST);
        
        return top;
    }
    
    private JPanel createBottomStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(new Color(52, 73, 94));
        statusBar.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        totalRecordsLabel = new JLabel("Total Records: 0");
        totalRecordsLabel.setFont(new Font("Dialog", Font.PLAIN, 12));
        totalRecordsLabel.setForeground(new Color(200, 200, 210));
        
        statusBar.add(totalRecordsLabel, BorderLayout.WEST);
        
        return statusBar;
    }
    
    public void loadLogs() {
        SwingUtilities.invokeLater(() -> {
            String sql = "SELECT * FROM login_logs ORDER BY LOGIN_TIME DESC LIMIT 100";
            
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                
                model.setRowCount(0);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                
                while (rs.next()) {
                    int logId = rs.getInt("LOG_ID");
                    String username = rs.getString("USERNAME");
                    String fullName = rs.getString("FULL_NAME");
                    if (fullName == null) fullName = "—";
                    Timestamp loginTime = rs.getTimestamp("LOGIN_TIME");
                    Timestamp logoutTime = rs.getTimestamp("LOGOUT_TIME");
                    String status = rs.getString("STATUS");
                    String ipAddress = rs.getString("IP_ADDRESS");
                    String deviceInfo = rs.getString("DEVICE_INFO");
                    int duration = rs.getInt("SESSION_DURATION");
                    
                    String loginTimeStr = loginTime != null ? sdf.format(loginTime) : "";
                    String logoutTimeStr = logoutTime != null ? sdf.format(logoutTime) : "";
                    
                    model.addRow(new Object[]{
                        logId, username, fullName, loginTimeStr, logoutTimeStr,
                        status, ipAddress, deviceInfo, duration
                    });
                }
                
                updateTotalRecords();
                
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error loading logs: " + e.getMessage(), 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
    
    private void searchLogs() {
        String searchText = searchField.getText().trim().toUpperCase();
        if (searchText.isEmpty()) {
            loadLogs();
            return;
        }
        
        String sql = "SELECT * FROM login_logs WHERE UPPER(USERNAME) LIKE ? OR UPPER(FULL_NAME) LIKE ? OR UPPER(STATUS) LIKE ? OR UPPER(IP_ADDRESS) LIKE ? ORDER BY LOGIN_TIME DESC";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            String pattern = "%" + searchText + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
            
            ResultSet rs = ps.executeQuery();
            model.setRowCount(0);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            
            while (rs.next()) {
                int logId = rs.getInt("LOG_ID");
                String username = rs.getString("USERNAME");
                String fullName = rs.getString("FULL_NAME");
                if (fullName == null) fullName = "—";
                Timestamp loginTime = rs.getTimestamp("LOGIN_TIME");
                Timestamp logoutTime = rs.getTimestamp("LOGOUT_TIME");
                String status = rs.getString("STATUS");
                String ipAddress = rs.getString("IP_ADDRESS");
                String deviceInfo = rs.getString("DEVICE_INFO");
                int duration = rs.getInt("SESSION_DURATION");
                
                String loginTimeStr = loginTime != null ? sdf.format(loginTime) : "";
                String logoutTimeStr = logoutTime != null ? sdf.format(logoutTime) : "";
                
                model.addRow(new Object[]{
                    logId, username, fullName, loginTimeStr, logoutTimeStr,
                    status, ipAddress, deviceInfo, duration
                });
            }
            
            updateTotalRecords();
            
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error searching logs: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateTotalRecords() {
        totalRecordsLabel.setText("Total Records: " + model.getRowCount());
    }
}