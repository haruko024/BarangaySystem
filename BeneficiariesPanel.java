package codes;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.sql.*;
import java.text.SimpleDateFormat;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.table.*;
import javax.swing.event.*;
import java.io.File;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.Date;

import com.toedter.calendar.JDateChooser;
import org.opencv.core.*;
import org.opencv.videoio.*;
import org.opencv.imgproc.Imgproc;

@SuppressWarnings("serial")
public class BeneficiariesPanel extends JPanel {
    
    private JTable table;
    private DefaultTableModel model;
    private JSplitPane splitPane;
    private JPanel infoPanel;
    private JScrollPane infoScroll;
    private JLabel[] infoLabels;
    private ImageIcon defaultIcon;
    private JCheckBox[] filters;
    private JTextField searchField;
    private JComboBox<String> filterCombo;
    private JLabel profilePicLabel;
    private JLabel totalRecordsLabel;
    private JPopupMenu tableContextMenu;
    private JDialog addDialog;
    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton refreshButton;
    private CardLayout cardLayout;
    private JPanel centerPanel;
    private byte[] currentImageBytes;
    private JDialog cameraDialog;
    private VideoCapture camera;
    private Mat frame;
    private JLabel cameraLabel;
    private Timer cameraTimer;
    private TableRowSorter<DefaultTableModel> sorter;
    private JComboBox<String> cameraCombo;
    private JButton captureBtn;
    private JButton retryBtn;
    private JButton submitBtn;
    private JButton closeBtn;
    private boolean isCaptured = false;
    private Mat capturedFrame;
    
    static {
        try {
            System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
        } catch (Exception e) {
            System.out.println("OpenCV native library not loaded: " + e.getMessage());
        }
    }
    
    public BeneficiariesPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(240, 242, 245));
        
        defaultIcon = createDefaultIcon();
        
        createTableModel();
        table = new JTable(model);
        setupTableSorter();
        styleTable();
        setupContextMenu();
        
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(new Color(240, 242, 245));
        leftPanel.add(createTableHeaderPanel(), BorderLayout.NORTH);
        leftPanel.add(tableScroll, BorderLayout.CENTER);
        
        infoPanel = createInfoPanel();
        infoScroll = new JScrollPane(infoPanel);
        infoScroll.setBorder(BorderFactory.createEmptyBorder());
        infoScroll.getVerticalScrollBar().setUnitIncrement(16);
        infoScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        
        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(null);
        splitPane.setDividerLocation(950);
        splitPane.setDividerSize(6);
        splitPane.setContinuousLayout(true);
        splitPane.setBorder(null);
        
        cardLayout = new CardLayout();
        centerPanel = new JPanel(cardLayout);
        centerPanel.add(splitPane, "table");
        
        add(createTopBar(), BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(createBottomStatusBar(), BorderLayout.SOUTH);
        
        table.getSelectionModel().addListSelectionListener(this::onSelect);
        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openFullDetailsDialog();
                }
            }
        });
        
        loadTable();
        setupColumnWidths();
        setupKeyboardShortcuts();
        
    }
    
    private String getAgeCategory(int age) {
        if (age >= 0 && age <= 12) {
            return "Child";
        } else if (age >= 13 && age <= 19) {
            return "Teen";
        } else if (age >= 20 && age <= 59) {
            return "Adult";
        } else if (age >= 60) {
            return "Senior";
        }
        return "Unknown";
    }
    
    
    private String formatAgeWithCategory(String ageStr) {
        try {
            int age = Integer.parseInt(ageStr.trim());
            String category = getAgeCategory(age);
            return age + " years old (" + category + ")";
        } catch (NumberFormatException e) {
            return ageStr + " years old";
        }
    }
    
    private void setupTableSorter() {
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        
        sorter.setComparator(0, new Comparator<Integer>() {
            @Override
            public int compare(Integer id1, Integer id2) {
                return id1.compareTo(id2);
            }
        });
        
        sorter.setSortKeys(java.util.Arrays.asList(new RowSorter.SortKey(0, SortOrder.ASCENDING)));
    }
    
    private void setupColumnWidths() {
        TableColumnModel columnModel = table.getColumnModel();
        
        int[] widths = {80, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150};
        
        for (int i = 0; i < widths.length && i < columnModel.getColumnCount(); i++) {
            columnModel.getColumn(i).setPreferredWidth(widths[i]);
            columnModel.getColumn(i).setMinWidth(40);
            columnModel.getColumn(i).setMaxWidth(350);
        }
        
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    }
    
    private void setupContextMenu() {
        tableContextMenu = new JPopupMenu();
        
        JMenuItem viewItem = new JMenuItem("View Details");
        viewItem.addActionListener(e -> openFullDetailsDialog());
        
        JMenuItem editItem = new JMenuItem("Edit Record");
        editItem.addActionListener(e -> openUpdateDialog());
        
        JMenuItem deleteItem = new JMenuItem("Delete Record");
        deleteItem.addActionListener(e -> deleteSelected());
        
        JMenuItem refreshItem = new JMenuItem("Refresh");
        refreshItem.addActionListener(e -> loadTable());
        
        tableContextMenu.add(viewItem);
        tableContextMenu.add(editItem);
        tableContextMenu.add(deleteItem);
        tableContextMenu.addSeparator();
        tableContextMenu.add(refreshItem);
        
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    handleContextMenu(e);
                }
            }
            
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    handleContextMenu(e);
                }
            }
            
            private void handleContextMenu(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && !table.isRowSelected(row)) {
                    table.getSelectionModel().setSelectionInterval(row, row);
                }
                tableContextMenu.show(table, e.getX(), e.getY());
            }
        });
    }
    
    private void createTableModel() {
        model = new DefaultTableModel(new Object[][]{}, new String[]{
            "SEQ", "SURNAME", "FIRSTNAME", "MIDDLENAME", "HOUSE_NO", "STREET",
            "STATUS", "GENDER", "BIRTHDAY", "AGE", "EDUCATION", "OCCUPATION_SKILL",
            "CLASS_GROUP", "VOTING_CENTER", "HEALTH_RECORD", "ETHNICITY",
            "EMAIL", "FB_NAME", "CONTACT", "AMOUNT", "DATE_RECEIVED", "PICTURE", "TYPE_OF_ASSISTANCE"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
            
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class;
                if (columnIndex == 21) return byte[].class;
                return String.class;
            }
        };
    }
    
    private void styleTable() {
        table.setRowHeight(35);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setSelectionBackground(new Color(52, 152, 219));
        table.setSelectionForeground(Color.WHITE);
        table.setShowGrid(true);
        table.setGridColor(new Color(220, 220, 220));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(true);
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setFillsViewportHeight(true);
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(new Color(44, 62, 80));
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getWidth(), 40));
        header.setReorderingAllowed(false);
        
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column) {
                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    c.setBackground(new Color(52, 152, 219));
                    c.setForeground(Color.WHITE);
                } else {
                    if (row % 2 == 0) {
                        c.setBackground(Color.WHITE);
                    } else {
                        c.setBackground(new Color(245, 245, 245));
                    }
                    c.setForeground(Color.BLACK);
                }
                ((JComponent) c).setBorder(
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(220, 220, 220)),
                                BorderFactory.createEmptyBorder(5, 10, 5, 10)
                        )
                );
                return c;
            }
        });
        
        TableColumn idColumn = table.getColumnModel().getColumn(0);
        idColumn.setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setHorizontalAlignment(JLabel.CENTER);
                return label;
            }
        });
    }
    
    private JPanel createTableHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(240, 242, 245));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 10, 20));
        
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftPanel.setOpaque(false);
        
        JLabel title = new JLabel("Registered Beneficiaries");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(new Color(44, 62, 80));
        
        JLabel subtitle = new JLabel("Click on ID column header to sort (↑↓)");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(127, 140, 141));
        
        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        textPanel.setOpaque(false);
        textPanel.add(title);
        textPanel.add(subtitle);
        
        leftPanel.add(textPanel);
        
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightPanel.setOpaque(false);
        
        JButton resetColumnsBtn = new JButton("Reset Column Widths");
        resetColumnsBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        resetColumnsBtn.setBackground(new Color(108, 117, 125));
        resetColumnsBtn.setForeground(Color.WHITE);
        resetColumnsBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        resetColumnsBtn.addActionListener(e -> setupColumnWidths());
        
        JButton exportBtn = new JButton("Export CSV");
        exportBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        exportBtn.setBackground(new Color(46, 204, 113));
        exportBtn.setForeground(Color.WHITE);
        exportBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        exportBtn.addActionListener(e -> exportToCSV());
        
        rightPanel.add(resetColumnsBtn);
        rightPanel.add(exportBtn);
        
        panel.add(leftPanel, BorderLayout.WEST);
        panel.add(rightPanel, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(52, 73, 94));
        top.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        
        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftControls.setBackground(new Color(52, 73, 94));
        
        searchField = createSearchField();
        
        filterCombo = new JComboBox<>(new String[]{"All Categories", "Teen (13-19)", "Adult (20-59)", "Senior (60+)"});
        filterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        filterCombo.setBackground(Color.WHITE);
        filterCombo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 210)),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        filterCombo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        filterCombo.addActionListener(e -> loadTable());
        
        refreshButton = createStyledButton("⟳ Refresh", new Color(46, 204, 113), new Color(39, 174, 96));
        refreshButton.addActionListener(e -> loadTable());
        
        addButton = createStyledButton("+ Add Beneficiary", new Color(52, 152, 219), new Color(41, 128, 185));
        addButton.addActionListener(e -> openAddDialog());
        
        leftControls.add(searchField);
        leftControls.add(filterCombo);
        leftControls.add(refreshButton);
        leftControls.add(addButton);
        
        top.add(leftControls, BorderLayout.WEST);
        
        return top;
    }
    
    private JTextField createSearchField() {
        JTextField field = new JTextField(22);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 210)),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { performSearch(); }
            public void insertUpdate(DocumentEvent e) { performSearch(); }
            public void removeUpdate(DocumentEvent e) { performSearch(); }
        });
        
        return field;
    }
    
    private JButton createStyledButton(String text, Color bg, Color hoverBg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Dialog", Font.BOLD, 13));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(hoverBg); }
            public void mouseExited(MouseEvent e) { btn.setBackground(bg); }
        });
        
        return btn;
    }
    
    private JPanel createInfoPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(44, 62, 80));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        JLabel title = new JLabel("Beneficiary Profile");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        headerPanel.add(title, BorderLayout.WEST);
        
        JLabel closeLabel = new JLabel("✕");
        closeLabel.setFont(new Font("Dialog", Font.BOLD, 20));
        closeLabel.setForeground(Color.WHITE);
        closeLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeLabel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                splitPane.setRightComponent(null);
                table.clearSelection();
            }
        });
        headerPanel.add(closeLabel, BorderLayout.EAST);
        
        panel.add(headerPanel);
        
        JPanel picturePanel = new JPanel(new GridBagLayout());
        picturePanel.setBackground(Color.WHITE);
        picturePanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));
        picturePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        
        GridBagConstraints picConstraints = new GridBagConstraints();
        picConstraints.insets = new Insets(5, 5, 5, 5);
        picConstraints.gridx = 0;
        picConstraints.gridy = 0;
        picConstraints.gridwidth = 2;
        picConstraints.anchor = GridBagConstraints.CENTER;
        
        profilePicLabel = new JLabel();
        profilePicLabel.setPreferredSize(new Dimension(110, 110));
        profilePicLabel.setHorizontalAlignment(SwingConstants.CENTER);
        profilePicLabel.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 210), 2));
        profilePicLabel.setBackground(new Color(248, 249, 250));
        profilePicLabel.setOpaque(true);
        profilePicLabel.setIcon(defaultIcon);
        picturePanel.add(profilePicLabel, picConstraints);
        
        GridBagConstraints btnConstraints = new GridBagConstraints();
        btnConstraints.insets = new Insets(5, 5, 5, 5);
        btnConstraints.gridx = 0;
        btnConstraints.gridy = 1;
        btnConstraints.gridwidth = 2;
        btnConstraints.anchor = GridBagConstraints.CENTER;
        
        JButton changePicBtn = new JButton("Change Photo");
        changePicBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        changePicBtn.setBackground(new Color(52, 152, 219));
        changePicBtn.setForeground(Color.WHITE);
        changePicBtn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        changePicBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        changePicBtn.setFocusPainted(false);
        changePicBtn.addActionListener(e -> showImageOptions());
        picturePanel.add(changePicBtn, btnConstraints);
        
        panel.add(picturePanel);
        
        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.weightx = 1.0;
        
        String[][] fieldLabels = {
            {"Full Name:", ""},
            {"Address:", ""},
            {"Status:", ""},
            {"Gender:", ""},
            {"Age:", ""},
            {"Birthday:", ""},
            {"Education:", ""},
            {"Occupation:", ""},
            {"Contact:", ""},
            {"Email:", ""},
            {"Financial Aid:", ""},
            {"Date Received:", ""},
            {"Class Group:", ""},
            {"Voting Center:", ""},
            {"Ethnicity:", ""},
            {"Health Record:", ""},
            {"Type of Assistance:", ""}
        };
        
        infoLabels = new JLabel[fieldLabels.length];
        
        for (int i = 0; i < fieldLabels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.35;
            JLabel label = new JLabel(fieldLabels[i][0]);
            label.setFont(new Font("Segoe UI", Font.BOLD, 12));
            label.setForeground(new Color(80, 80, 90));
            contentPanel.add(label, gbc);
            
            gbc.gridx = 1;
            gbc.weightx = 0.65;
            infoLabels[i] = new JLabel("—");
            infoLabels[i].setFont(new Font("Segoe UI", Font.PLAIN, 12));
            infoLabels[i].setForeground(new Color(60, 60, 70));
            contentPanel.add(infoLabels[i], gbc);
        }
        
        panel.add(contentPanel);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 15));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(220, 220, 230)));
        buttonPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        editButton = createActionButton("✏ Edit", new Color(52, 152, 219));
        editButton.addActionListener(e -> openUpdateDialog());
        
        deleteButton = createActionButton("🗑 Delete", new Color(231, 76, 60));
        deleteButton.addActionListener(e -> deleteSelected());
        
//        JButton printBtn = createActionButton("🖨 Print", new Color(46, 204, 113));
//        printBtn.addActionListener(e -> printBeneficiaryDetails());
        
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
//        buttonPanel.add(printBtn);s
        
        panel.add(buttonPanel);
        panel.add(Box.createVerticalGlue());
        
        return panel;
    }
    
    private void showImageOptions() {
        String[] options = {"Upload from File", "Capture from Camera"};
        int choice = JOptionPane.showOptionDialog(this, 
            "Choose image source:", "Update Profile Picture",
            JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
            null, options, options[0]);
        
        if (choice == 0) {
            uploadImageFromFile();
        } else if (choice == 1) {
            captureImageFromCamera();
        }
    }
    
    private void uploadImageFromFile() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a beneficiary first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png", "gif", "bmp"));
        
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File file = fileChooser.getSelectedFile();
                BufferedImage originalImage = ImageIO.read(file);
                BufferedImage resizedImage = resizeImage(originalImage, 200, 200);
                
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(resizedImage, "jpg", baos);
                currentImageBytes = baos.toByteArray();
                
                ImageIcon icon = new ImageIcon(resizedImage);
                profilePicLabel.setIcon(icon);
                
                updateImageInDatabase(row, currentImageBytes);
                
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error uploading image: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void captureImageFromCamera() {
        try {
            java.util.List<Integer> availableCameras = new java.util.ArrayList<>();
            for (int i = 0; i < 5; i++) {
                VideoCapture testCamera = new VideoCapture(i);
                if (testCamera.isOpened()) {
                    availableCameras.add(i);
                    testCamera.release();
                }
            }
            
            if (availableCameras.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No cameras detected.", "Camera Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            camera = new VideoCapture(0);
            if (!camera.isOpened()) {
                JOptionPane.showMessageDialog(this, "Cannot open camera.", "Camera Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            camera.set(Videoio.CAP_PROP_FRAME_WIDTH, 640);
            camera.set(Videoio.CAP_PROP_FRAME_HEIGHT, 480);
            
            frame = new Mat();
            
            cameraDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Capture Photo", true);
            cameraDialog.setLayout(new BorderLayout());
            cameraDialog.setSize(700, 620);
            cameraDialog.setLocationRelativeTo(this);
            
            JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            topPanel.setBackground(new Color(52, 73, 94));
            
            JLabel cameraLabel_text = new JLabel("Select Camera:");
            cameraLabel_text.setFont(new Font("Segoe UI", Font.BOLD, 12));
            cameraLabel_text.setForeground(Color.WHITE);
            
            cameraCombo = new JComboBox<>();
            cameraCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            cameraCombo.setBackground(Color.WHITE);
            cameraCombo.setPreferredSize(new Dimension(200, 30));
            
            for (int camIndex : availableCameras) {
                cameraCombo.addItem("Camera " + camIndex);
            }
            
            cameraCombo.addActionListener(e -> switchCamera());
            
            topPanel.add(cameraLabel_text);
            topPanel.add(cameraCombo);
            
            JPanel feedPanel = new JPanel(new BorderLayout());
            feedPanel.setBackground(Color.BLACK);
            feedPanel.setBorder(BorderFactory.createLineBorder(new Color(100, 100, 120), 2));
            
            cameraLabel = new JLabel();
            cameraLabel.setHorizontalAlignment(JLabel.CENTER);
            cameraLabel.setPreferredSize(new Dimension(640, 480));
            cameraLabel.setBackground(Color.BLACK);
            cameraLabel.setOpaque(true);
            
            feedPanel.add(cameraLabel, BorderLayout.CENTER);
            
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
            controlPanel.setBackground(new Color(52, 73, 94));
            
            captureBtn = new JButton("📸 CAPTURE");
            captureBtn.setFont(new Font("Dialog", Font.BOLD, 14));
            captureBtn.setBackground(new Color(46, 204, 113));
            captureBtn.setForeground(Color.WHITE);
            captureBtn.setFocusPainted(false);
            captureBtn.setPreferredSize(new Dimension(140, 45));
            
            retryBtn = new JButton("🔄 RETRY");
            retryBtn.setFont(new Font("Dialog", Font.BOLD, 14));
            retryBtn.setBackground(new Color(241, 196, 15));
            retryBtn.setForeground(Color.WHITE);
            retryBtn.setFocusPainted(false);
            retryBtn.setPreferredSize(new Dimension(120, 45));
            retryBtn.setVisible(false);
            
            submitBtn = new JButton("✓ SUBMIT");
            submitBtn.setFont(new Font("Dialog", Font.BOLD, 14));
            submitBtn.setBackground(new Color(52, 152, 219));
            submitBtn.setForeground(Color.WHITE);
            submitBtn.setFocusPainted(false);
            submitBtn.setPreferredSize(new Dimension(120, 45));
            submitBtn.setVisible(false);
            
            closeBtn = new JButton("✖ CLOSE");
            closeBtn.setFont(new Font("Dialog", Font.BOLD, 14));
            closeBtn.setBackground(new Color(231, 76, 60));
            closeBtn.setForeground(Color.WHITE);
            closeBtn.setFocusPainted(false);
            closeBtn.setPreferredSize(new Dimension(120, 45));
            
            controlPanel.add(captureBtn);
            controlPanel.add(retryBtn);
            controlPanel.add(submitBtn);
            controlPanel.add(closeBtn);
            
            cameraDialog.add(topPanel, BorderLayout.NORTH);
            cameraDialog.add(feedPanel, BorderLayout.CENTER);
            cameraDialog.add(controlPanel, BorderLayout.SOUTH);
            
            cameraTimer = new Timer(33, e -> updateCameraFeed());
            cameraTimer.start();
            
            captureBtn.addActionListener(e -> pauseAndCapture());
            retryBtn.addActionListener(e -> retryCapture());
            submitBtn.addActionListener(e -> submitPhoto());
            closeBtn.addActionListener(e -> stopCameraAndClose());
            
            cameraDialog.addWindowListener(new WindowAdapter() {
                public void windowClosing(WindowEvent e) {
                    stopCameraAndClose();
                }
            });
            
            cameraDialog.setVisible(true);
            
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error accessing camera: " + e.getMessage(), "Camera Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void switchCamera() {
        if (cameraTimer != null) {
            cameraTimer.stop();
        }
        
        if (camera != null && camera.isOpened()) {
            camera.release();
        }
        
        int selectedIndex = cameraCombo.getSelectedIndex();
        camera = new VideoCapture(selectedIndex);
        
        if (camera.isOpened()) {
            camera.set(Videoio.CAP_PROP_FRAME_WIDTH, 640);
            camera.set(Videoio.CAP_PROP_FRAME_HEIGHT, 480);
            
            isCaptured = false;
            capturedFrame = null;
            cameraLabel.setIcon(null);
            captureBtn.setVisible(true);
            retryBtn.setVisible(false);
            submitBtn.setVisible(false);
            
            cameraTimer = new Timer(33, e -> updateCameraFeed());
            cameraTimer.start();
        }
    }
    
    private void updateCameraFeed() {
        if (!isCaptured && camera != null && camera.isOpened() && cameraDialog != null && cameraDialog.isVisible()) {
            try {
                camera.read(frame);
                if (!frame.empty()) {
                    Mat rgbFrame = new Mat();
                    Imgproc.cvtColor(frame, rgbFrame, Imgproc.COLOR_BGR2RGB);
                    
                    BufferedImage bufferedImage = matToBufferedImage(rgbFrame);
                    
                    if (bufferedImage != null) {
                        Image scaledImage = bufferedImage.getScaledInstance(640, 480, Image.SCALE_SMOOTH);
                        ImageIcon icon = new ImageIcon(scaledImage);
                        cameraLabel.setIcon(icon);
                    }
                }
            } catch (Exception e) {}
        }
    }
    
    private void pauseAndCapture() {
        if (frame != null && !frame.empty()) {
            isCaptured = true;
            
            if (cameraTimer != null) {
                cameraTimer.stop();
            }
            
            capturedFrame = frame.clone();
            
            Mat rgbFrame = new Mat();
            Imgproc.cvtColor(capturedFrame, rgbFrame, Imgproc.COLOR_BGR2RGB);
            
            BufferedImage bufferedImage = matToBufferedImage(rgbFrame);
            
            if (bufferedImage != null) {
                Image scaledImage = bufferedImage.getScaledInstance(640, 480, Image.SCALE_SMOOTH);
                ImageIcon icon = new ImageIcon(scaledImage);
                cameraLabel.setIcon(icon);
            }
            
            captureBtn.setVisible(false);
            retryBtn.setVisible(true);
            submitBtn.setVisible(true);
            cameraCombo.setEnabled(false);
        }
    }
    
    private void retryCapture() {
        isCaptured = false;
        capturedFrame = null;
        
        captureBtn.setVisible(true);
        retryBtn.setVisible(false);
        submitBtn.setVisible(false);
        cameraCombo.setEnabled(true);
        
        if (cameraTimer != null) {
            cameraTimer.stop();
        }
        cameraTimer = new Timer(33, e -> updateCameraFeed());
        cameraTimer.start();
        
        cameraLabel.setIcon(null);
    }
    
    private void submitPhoto() {
        if (capturedFrame != null && !capturedFrame.empty()) {
            try {
                Mat rgbFrame = new Mat();
                Imgproc.cvtColor(capturedFrame, rgbFrame, Imgproc.COLOR_BGR2RGB);
                
                BufferedImage bufferedImage = matToBufferedImage(rgbFrame);
                
                if (bufferedImage != null) {
                    BufferedImage resizedImage = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
                    Graphics2D g2d = resizedImage.createGraphics();
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2d.drawImage(bufferedImage, 0, 0, 200, 200, null);
                    g2d.dispose();
                    
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    ImageIO.write(resizedImage, "jpg", baos);
                    currentImageBytes = baos.toByteArray();
                    
                    ImageIcon icon = new ImageIcon(resizedImage);
                    profilePicLabel.setIcon(icon);
                    
                    int row = table.getSelectedRow();
                    if (row >= 0) {
                        updateImageInDatabase(row, currentImageBytes);
                    }
                    
                    JOptionPane.showMessageDialog(cameraDialog, "Photo saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    stopCameraAndClose();
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(cameraDialog, "Error saving photo: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private BufferedImage matToBufferedImage(Mat mat) {
        try {
            int width = mat.width();
            int height = mat.height();
            int type = mat.channels() == 3 ? BufferedImage.TYPE_3BYTE_BGR : BufferedImage.TYPE_BYTE_GRAY;
            
            BufferedImage image = new BufferedImage(width, height, type);
            
            if (mat.channels() == 3) {
                byte[] data = new byte[width * height * 3];
                mat.get(0, 0, data);
                
                byte[] targetData = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
                
                for (int i = 0; i < data.length; i += 3) {
                    targetData[i] = data[i + 2];
                    targetData[i + 1] = data[i + 1];
                    targetData[i + 2] = data[i];
                }
            } else {
                byte[] data = new byte[width * height];
                mat.get(0, 0, data);
                byte[] targetData = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
                System.arraycopy(data, 0, targetData, 0, data.length);
            }
            
            return image;
        } catch (Exception e) {
            return null;
        }
    }
    
    private void stopCameraAndClose() {
        if (cameraTimer != null) {
            cameraTimer.stop();
            cameraTimer = null;
        }
        
        if (camera != null && camera.isOpened()) {
            camera.release();
            camera = null;
        }
        
        if (frame != null) {
            frame.release();
            frame = null;
        }
        
        if (capturedFrame != null) {
            capturedFrame.release();
            capturedFrame = null;
        }
        
        if (cameraDialog != null) {
            cameraDialog.dispose();
            cameraDialog = null;
        }
        
        isCaptured = false;
    }
    
    private void updateImageInDatabase(int viewRow, byte[] imageBytes) {
        try {
            int modelRow = table.convertRowIndexToModel(viewRow);
            
            Connection conn = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement("UPDATE beneficiaries SET PICTURE=? WHERE SEQ=?");
            ps.setBytes(1, imageBytes);
            ps.setInt(2, (int) model.getValueAt(modelRow, 0));
            ps.executeUpdate();
            
            loadTable();
            JOptionPane.showMessageDialog(this, "Profile picture updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error updating picture: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private BufferedImage resizeImage(BufferedImage original, int targetWidth, int targetHeight) {
        Image resultingImage = original.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH);
        BufferedImage outputImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        outputImage.getGraphics().drawImage(resultingImage, 0, 0, null);
        return outputImage;
    }
    
    private JButton createActionButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Dialog", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(bg.darker()); }
            public void mouseExited(MouseEvent e) { btn.setBackground(bg); }
        });
        
        return btn;
    }
    
    private void onSelect(ListSelectionEvent e) {
        if (e.getValueIsAdjusting()) return;
        
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        
        int modelRow = table.convertRowIndexToModel(viewRow);
        
        splitPane.setRightComponent(infoScroll);
        
        infoLabels[0].setText(getStringValue(model.getValueAt(modelRow, 1)) + ", " + 
                             getStringValue(model.getValueAt(modelRow, 2)) + " " + 
                             getStringValue(model.getValueAt(modelRow, 3)));
        infoLabels[1].setText(getStringValue(model.getValueAt(modelRow, 4)) + " " + getStringValue(model.getValueAt(modelRow, 5)));
        infoLabels[2].setText(getStringValue(model.getValueAt(modelRow, 6)));
        String gender = getStringValue(model.getValueAt(modelRow, 7)).trim();
        if ("M".equalsIgnoreCase(gender) || "MALE".equalsIgnoreCase(gender)) {
            gender = "Male";
        } else if ("F".equalsIgnoreCase(gender) || "FEMALE".equalsIgnoreCase(gender)) {
            gender = "Female";
        }
        infoLabels[3].setText(gender);
        
        String ageValue = getStringValue(model.getValueAt(modelRow, 9));
        infoLabels[4].setText(formatAgeWithCategory(ageValue));
        
        infoLabels[5].setText(getStringValue(model.getValueAt(modelRow, 8)));
        infoLabels[6].setText(getStringValue(model.getValueAt(modelRow, 10)));
        infoLabels[7].setText(getStringValue(model.getValueAt(modelRow, 11)));
        infoLabels[8].setText(getStringValue(model.getValueAt(modelRow, 18)));
        infoLabels[9].setText(getStringValue(model.getValueAt(modelRow, 16)));
        infoLabels[10].setText("₱" + getStringValue(model.getValueAt(modelRow, 19)));
        infoLabels[11].setText(getStringValue(model.getValueAt(modelRow, 20)));
        infoLabels[12].setText(getStringValue(model.getValueAt(modelRow, 12)));
        infoLabels[13].setText(getStringValue(model.getValueAt(modelRow, 13)));
        infoLabels[14].setText(getStringValue(model.getValueAt(modelRow, 15)));
        infoLabels[15].setText(getStringValue(model.getValueAt(modelRow, 14)));
        infoLabels[16].setText(getStringValue(model.getValueAt(modelRow, 22)));
        
        byte[] picture = (byte[]) model.getValueAt(modelRow, 21);
        if (picture != null && picture.length > 0) {
            ImageIcon icon = new ImageIcon(new ImageIcon(picture).getImage().getScaledInstance(110, 110, Image.SCALE_SMOOTH));
            profilePicLabel.setIcon(icon);
        } else {
            profilePicLabel.setIcon(defaultIcon);
        }
    }
    
    private void performSearch() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            loadTable();
            return;
        }
        
        try {
            Connection conn = DBConnection.getConnection();
            StringBuilder query = new StringBuilder("SELECT * FROM beneficiaries WHERE ");
            
            boolean hasFilter = false;
            if (filters != null) {
                for (int i = 0; i < filters.length; i++) {
                    if (filters[i].isSelected()) {
                        if (hasFilter) query.append(" OR ");
                        switch (i) {
                            case 0: query.append("SURNAME LIKE ?"); break;
                            case 1: query.append("FIRSTNAME LIKE ?"); break;
                            case 2: query.append("AGE LIKE ?"); break;
                            case 3: query.append("GENDER LIKE ?"); break;
                            case 4: query.append("STATUS LIKE ?"); break;
                            case 5: query.append("CONCAT(HOUSE_NO, ' ', STREET) LIKE ?"); break;
                        }
                        hasFilter = true;
                    }
                }
            }
            
            if (!hasFilter) {
                query = new StringBuilder("SELECT * FROM beneficiaries WHERE SURNAME LIKE ? OR FIRSTNAME LIKE ? OR CONTACT LIKE ? OR EMAIL LIKE ?");
                PreparedStatement ps = conn.prepareStatement(query.toString());
                String searchPattern = "%" + searchText + "%";
                ps.setString(1, searchPattern);
                ps.setString(2, searchPattern);
                ps.setString(3, searchPattern);
                ps.setString(4, searchPattern);
                loadTableData(ps);
            } else {
                PreparedStatement ps = conn.prepareStatement(query.toString());
                int index = 1;
                String searchPattern = "%" + searchText + "%";
                for (int i = 0; i < filters.length; i++) {
                    if (filters[i].isSelected()) {
                        ps.setString(index++, searchPattern);
                    }
                }
                loadTableData(ps);
            }
            
            updateTotalRecords();
            
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
    
    private void loadTableData(PreparedStatement ps) {
        try {
            ResultSet rs = ps.executeQuery();
            model.setRowCount(0);
            while (rs.next()) {
                addRowToModel(rs);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
    
    void loadTable() {
        try {
            Connection conn = DBConnection.getConnection();
            String query = "SELECT * FROM beneficiaries ORDER BY SEQ";
            
            String category = (String) filterCombo.getSelectedItem();
            
            if ("Teen (13-19)".equals(category)) {
                query = "SELECT * FROM beneficiaries WHERE CAST(AGE AS UNSIGNED) BETWEEN 13 AND 19 ORDER BY SEQ";
            } else if ("Adult (20-59)".equals(category)) {
                query = "SELECT * FROM beneficiaries WHERE CAST(AGE AS UNSIGNED) BETWEEN 20 AND 59 ORDER BY SEQ";
            } else if ("Senior (60+)".equals(category)) {
                query = "SELECT * FROM beneficiaries WHERE CAST(AGE AS UNSIGNED) >= 60 ORDER BY SEQ";
            }
            
            PreparedStatement ps = conn.prepareStatement(query);
            ResultSet rs = ps.executeQuery();
            
            model.setRowCount(0);
            while (rs.next()) {
                addRowToModel(rs);
            }
            
            updateTotalRecords();
            
            if (sorter != null) {
                sorter.setSortKeys(java.util.Arrays.asList(new RowSorter.SortKey(0, SortOrder.ASCENDING)));
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
            loadAllDataFallback();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading data: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAllDataFallback() {
        try {
            Connection conn = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM beneficiaries ORDER BY SEQ");
            ResultSet rs = ps.executeQuery();
            
            model.setRowCount(0);
            while (rs.next()) {
                addRowToModel(rs);
            }
            
            updateTotalRecords();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
    
    private void addRowToModel(ResultSet rs) throws SQLException {
        model.addRow(new Object[]{
            rs.getInt("SEQ"),
            rs.getString("SURNAME"),
            rs.getString("FIRSTNAME"),
            rs.getString("MIDDLENAME"),
            rs.getString("HOUSE_NO"),
            rs.getString("STREET"),
            rs.getString("STATUS"),
            rs.getString("GENDER"),
            rs.getString("BIRTHDAY"),
            rs.getString("AGE"),
            rs.getString("EDUCATION"),
            rs.getString("OCCUPATION_SKILL"),
            rs.getString("CLASS_GROUP"),
            rs.getString("VOTING_CENTER"),
            rs.getString("HEALTH_RECORD"),
            rs.getString("ETHNICITY"),
            rs.getString("EMAIL"),
            rs.getString("FB_NAME"),
            rs.getString("CONTACT"),
            rs.getString("AMOUNT"),
            rs.getString("DATE_RECEIVED"),
            rs.getBytes("PICTURE"),
            rs.getString("TYPE_OF_ASSISTANCE")
        });
    }
    
    private void updateTotalRecords() {
        totalRecordsLabel.setText("Total Records: " + model.getRowCount());
    }
    
    private void openAddDialog() {
        addDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Add New Beneficiary", true);
        addDialog.setLayout(new BorderLayout());
        addDialog.setSize(550, 750);
        addDialog.setLocationRelativeTo(this);
        
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        formPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 8, 8, 8);
        
        JTextField surnameField = new JTextField(15);
        JTextField firstnameField = new JTextField(15);
        JTextField middlenameField = new JTextField(15);
        JTextField ageField = new JTextField(15);
        ageField.setEditable(false);
        ageField.setBackground(new Color(240, 240, 240));
        
        JDateChooser birthdayChooser = new JDateChooser();
        birthdayChooser.setDateFormatString("yyyy-MM-dd");
        birthdayChooser.setPreferredSize(new Dimension(200, 35));
        birthdayChooser.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        
        birthdayChooser.getDateEditor().addPropertyChangeListener("date", evt -> {
            Date selectedDate = birthdayChooser.getDate();
            if (selectedDate != null) {
                int age = calculateAge(selectedDate);
                ageField.setText(String.valueOf(age));
            } else {
                ageField.setText("");
            }
        });
        
        JTextField contactField = new JTextField(15);
        JTextField emailField = new JTextField(15);
        JTextField amountField = new JTextField(15);
        JTextField houseField = new JTextField(15);
        JTextField streetField = new JTextField(15);
        JTextField educationField = new JTextField(15);
        JTextField occupationField = new JTextField(15);
        JTextField classGroupField = new JTextField(15);
        JTextField votingCenterField = new JTextField(15);
        JTextField healthRecordField = new JTextField(15);
        JTextField ethnicityField = new JTextField(15);
        JTextField fbNameField = new JTextField(15);
        JTextField dateReceivedField = new JTextField(15);
        JTextField typeOfAssistanceField = new JTextField(15);
        
        JComboBox<String> statusCombo = new JComboBox<>(new String[]{"Single", "Married", "Widowed", "Divorced"});
        JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        
        addFormField(formPanel, gbc, "Surname:*", surnameField, 0);
        addFormField(formPanel, gbc, "Firstname:*", firstnameField, 1);
        addFormField(formPanel, gbc, "Middlename:", middlenameField, 2);
        addFormField(formPanel, gbc, "Birthday:*", birthdayChooser, 3);
        addFormField(formPanel, gbc, "Age:", ageField, 4);
        addFormField(formPanel, gbc, "Gender:*", genderCombo, 5);
        addFormField(formPanel, gbc, "Status:*", statusCombo, 6);
        addFormField(formPanel, gbc, "House No:", houseField, 7);
        addFormField(formPanel, gbc, "Street:", streetField, 8);
        addFormField(formPanel, gbc, "Education:", educationField, 9);
        addFormField(formPanel, gbc, "Occupation/Skill:", occupationField, 10);
        addFormField(formPanel, gbc, "Class Group:", classGroupField, 11);
        addFormField(formPanel, gbc, "Voting Center:", votingCenterField, 12);
        addFormField(formPanel, gbc, "Health Record:", healthRecordField, 13);
        addFormField(formPanel, gbc, "Ethnicity:", ethnicityField, 14);
        addFormField(formPanel, gbc, "Contact No:*", contactField, 15);
        addFormField(formPanel, gbc, "Email:", emailField, 16);
        addFormField(formPanel, gbc, "Facebook Name:", fbNameField, 17);
        addFormField(formPanel, gbc, "Amount (₱):", amountField, 18);
        addFormField(formPanel, gbc, "Date Received:", dateReceivedField, 19);
        addFormField(formPanel, gbc, "Type of Assistance:", typeOfAssistanceField, 20);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        buttonPanel.setBackground(Color.WHITE);
        
        JButton saveBtn = createActionButton("Save Beneficiary", new Color(46, 204, 113));
        JButton cancelBtn = createActionButton("Cancel", new Color(149, 165, 166));
        
        saveBtn.addActionListener(e -> {
            if (surnameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(addDialog, "Surname is required!", "Validation Error", JOptionPane.WARNING_MESSAGE);
                surnameField.requestFocus();
                return;
            }
            if (firstnameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(addDialog, "Firstname is required!", "Validation Error", JOptionPane.WARNING_MESSAGE);
                firstnameField.requestFocus();
                return;
            }
            if (birthdayChooser.getDate() == null) {
                JOptionPane.showMessageDialog(addDialog, "Birthday is required!", "Validation Error", JOptionPane.WARNING_MESSAGE);
                birthdayChooser.requestFocus();
                return;
            }
            
            try {
                Connection conn = DBConnection.getConnection();
                String sql = "INSERT INTO beneficiaries (SURNAME, FIRSTNAME, MIDDLENAME, BIRTHDAY, AGE, GENDER, STATUS, " +
                            "HOUSE_NO, STREET, EDUCATION, OCCUPATION_SKILL, CLASS_GROUP, VOTING_CENTER, " +
                            "HEALTH_RECORD, ETHNICITY, CONTACT, EMAIL, FB_NAME, AMOUNT, DATE_RECEIVED, TYPE_OF_ASSISTANCE) " +
                            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
                
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, surnameField.getText().trim().toUpperCase());
                ps.setString(2, firstnameField.getText().trim().toUpperCase());
                ps.setString(3, middlenameField.getText().trim().toUpperCase());
                
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                String birthdayStr = sdf.format(birthdayChooser.getDate());
                ps.setString(4, birthdayStr);
                ps.setInt(5, Integer.parseInt(ageField.getText().trim()));
                ps.setString(6, (String) genderCombo.getSelectedItem());
                ps.setString(7, (String) statusCombo.getSelectedItem());
                ps.setString(8, houseField.getText().trim().toUpperCase());
                ps.setString(9, streetField.getText().trim().toUpperCase());
                ps.setString(10, educationField.getText().trim().toUpperCase());
                ps.setString(11, occupationField.getText().trim().toUpperCase());
                ps.setString(12, classGroupField.getText().trim().toUpperCase());
                ps.setString(13, votingCenterField.getText().trim().toUpperCase());
                ps.setString(14, healthRecordField.getText().trim().toUpperCase());
                ps.setString(15, ethnicityField.getText().trim().toUpperCase());
                ps.setString(16, contactField.getText().trim());
                ps.setString(17, emailField.getText().trim());
                ps.setString(18, fbNameField.getText().trim());
                ps.setString(19, amountField.getText().trim());
                ps.setString(20, dateReceivedField.getText().trim());
                ps.setString(21, typeOfAssistanceField.getText().trim().toUpperCase());
                
                int result = ps.executeUpdate();
                
                if (result > 0) {
                    loadTable();
                    addDialog.dispose();
                    JOptionPane.showMessageDialog(this, "Beneficiary added successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(addDialog, "Failed to add beneficiary!", "Error", JOptionPane.ERROR_MESSAGE);
                }
                
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(addDialog, "Database Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(addDialog, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancelBtn.addActionListener(e -> addDialog.dispose());
        
        buttonPanel.add(saveBtn);
        buttonPanel.add(cancelBtn);
        
        JScrollPane scrollPane = new JScrollPane(formPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        addDialog.add(scrollPane, BorderLayout.CENTER);
        addDialog.add(buttonPanel, BorderLayout.SOUTH);
        addDialog.setVisible(true);
    }
    
    private int calculateAge(Date birthDate) {
        if (birthDate == null) return 0;
        Calendar dob = Calendar.getInstance();
        dob.setTime(birthDate);
        Calendar today = Calendar.getInstance();
        
        int age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR);
        
        if (today.get(Calendar.MONTH) < dob.get(Calendar.MONTH) ||
            (today.get(Calendar.MONTH) == dob.get(Calendar.MONTH) &&
             today.get(Calendar.DAY_OF_MONTH) < dob.get(Calendar.DAY_OF_MONTH))) {
            age--;
        }
        
        return age;
    }

    private void addFormField(JPanel panel, GridBagConstraints gbc, String label, JComponent field, int row) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        gbc.anchor = GridBagConstraints.WEST;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        panel.add(lbl, gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 0.65;
        gbc.anchor = GridBagConstraints.CENTER;
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        if (field instanceof JTextField) {
            ((JTextField) field).setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
            ));
        }
        if (field instanceof JComboBox) {
            ((JComboBox<?>) field).setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
            ));
        }
        if (field instanceof JDateChooser) {
            ((JDateChooser) field).setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
            ));
        }
        panel.add(field, gbc);
    }
    
    private void openFullDetailsDialog() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        
        int modelRow = table.convertRowIndexToModel(viewRow);
        
        JDialog detailDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Beneficiary Details", true);
        detailDialog.setSize(700, 800);
        detailDialog.setLocationRelativeTo(this);
        
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(44, 62, 80));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel nameLabel = new JLabel(getStringValue(model.getValueAt(modelRow, 1)) + ", " + getStringValue(model.getValueAt(modelRow, 2)));
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        nameLabel.setForeground(Color.WHITE);
        headerPanel.add(nameLabel, BorderLayout.WEST);
        
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        
        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        contentPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 10, 10, 10);
        
        String ageValue = getStringValue(model.getValueAt(modelRow, 9));
        String formattedAge = formatAgeWithCategory(ageValue);
        
        String[][] details = {
            {"SEQ:", getStringValue(model.getValueAt(modelRow, 0))},
            {"SURNAME:", getStringValue(model.getValueAt(modelRow, 1))},
            {"FIRSTNAME:", getStringValue(model.getValueAt(modelRow, 2))},
            {"MIDDLENAME:", getStringValue(model.getValueAt(modelRow, 3))},
            {"HOUSE_NO:", getStringValue(model.getValueAt(modelRow, 4))},
            {"STREET:", getStringValue(model.getValueAt(modelRow, 5))},
            {"STATUS:", getStringValue(model.getValueAt(modelRow, 6))},
            {"GENDER:", getStringValue(model.getValueAt(modelRow, 7))},
            {"BIRTHDAY:", getStringValue(model.getValueAt(modelRow, 8))},
            {"AGE:", formattedAge},
            {"EDUCATION:", getStringValue(model.getValueAt(modelRow, 10))},
            {"OCCUPATION_SKILL:", getStringValue(model.getValueAt(modelRow, 11))},
            {"CLASS_GROUP:", getStringValue(model.getValueAt(modelRow, 12))},
            {"VOTING_CENTER:", getStringValue(model.getValueAt(modelRow, 13))},
            {"HEALTH_RECORD:", getStringValue(model.getValueAt(modelRow, 14))},
            {"ETHNICITY:", getStringValue(model.getValueAt(modelRow, 15))},
            {"EMAIL:", getStringValue(model.getValueAt(modelRow, 16))},
            {"FB_NAME:", getStringValue(model.getValueAt(modelRow, 17))},
            {"CONTACT:", getStringValue(model.getValueAt(modelRow, 18))},
            {"AMOUNT:", "₱" + getStringValue(model.getValueAt(modelRow, 19))},
            {"DATE_RECEIVED:", getStringValue(model.getValueAt(modelRow, 20))},
            {"TYPE_OF_ASSISTANCE:", getStringValue(model.getValueAt(modelRow, 22))}
        };
        
        for (int i = 0; i < details.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.3;
            JLabel label = new JLabel(details[i][0]);
            label.setFont(new Font("Segoe UI", Font.BOLD, 13));
            contentPanel.add(label, gbc);
            
            gbc.gridx = 1;
            gbc.weightx = 0.7;
            JLabel value = new JLabel(details[i][1]);
            value.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            contentPanel.add(value, gbc);
        }
        
        JScrollPane scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        
        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        closeBtn.setBackground(new Color(52, 152, 219));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        closeBtn.addActionListener(e -> detailDialog.dispose());
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 20, 0));
        buttonPanel.add(closeBtn);
        
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        detailDialog.add(mainPanel);
        detailDialog.setVisible(true);
    }
    
    private void openUpdateDialog() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to update.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int modelRow = table.convertRowIndexToModel(viewRow);
        
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Update Beneficiary", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(550, 750);
        dialog.setLocationRelativeTo(this);
        
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        formPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 8, 8, 8);
        
        JTextField surnameField = new JTextField(getStringValue(model.getValueAt(modelRow, 1)));
        JTextField firstnameField = new JTextField(getStringValue(model.getValueAt(modelRow, 2)));
        JTextField middlenameField = new JTextField(getStringValue(model.getValueAt(modelRow, 3)));
        JTextField ageField = new JTextField(getStringValue(model.getValueAt(modelRow, 9)));
        JTextField contactField = new JTextField(getStringValue(model.getValueAt(modelRow, 18)));
        JTextField emailField = new JTextField(getStringValue(model.getValueAt(modelRow, 16)));
        JTextField amountField = new JTextField(getStringValue(model.getValueAt(modelRow, 19)));
        JTextField houseField = new JTextField(getStringValue(model.getValueAt(modelRow, 4)));
        JTextField streetField = new JTextField(getStringValue(model.getValueAt(modelRow, 5)));
        
        JDateChooser birthdayChooser = new JDateChooser();
        birthdayChooser.setDateFormatString("yyyy-MM-dd");
        birthdayChooser.setPreferredSize(new Dimension(200, 35));
        birthdayChooser.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        
        String birthdayStr = getStringValue(model.getValueAt(modelRow, 8));
        if (birthdayStr != null && !"—".equals(birthdayStr)) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date birthDate = sdf.parse(birthdayStr);
                birthdayChooser.setDate(birthDate);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        birthdayChooser.getDateEditor().addPropertyChangeListener("date", evt -> {
            Date selectedDate = birthdayChooser.getDate();
            if (selectedDate != null) {
                int age = calculateAge(selectedDate);
                ageField.setText(String.valueOf(age));
            } else {
                ageField.setText("");
            }
        });
        
        JTextField educationField = new JTextField(getStringValue(model.getValueAt(modelRow, 10)));
        JTextField occupationField = new JTextField(getStringValue(model.getValueAt(modelRow, 11)));
        JTextField classGroupField = new JTextField(getStringValue(model.getValueAt(modelRow, 12)));
        JTextField votingCenterField = new JTextField(getStringValue(model.getValueAt(modelRow, 13)));
        JTextField healthRecordField = new JTextField(getStringValue(model.getValueAt(modelRow, 14)));
        JTextField ethnicityField = new JTextField(getStringValue(model.getValueAt(modelRow, 15)));
        JTextField fbNameField = new JTextField(getStringValue(model.getValueAt(modelRow, 17)));
        JTextField dateReceivedField = new JTextField(getStringValue(model.getValueAt(modelRow, 20)));
        JTextField typeOfAssistanceField = new JTextField(getStringValue(model.getValueAt(modelRow, 22)));
        
        JComboBox<String> statusCombo = new JComboBox<>(new String[]{"Single", "Married", "Widowed", "Divorced"});
        statusCombo.setSelectedItem(getStringValue(model.getValueAt(modelRow, 6)));
        
        JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        String dbGender = getStringValue(model.getValueAt(modelRow, 7));
        if ("M".equals(dbGender)) {
            genderCombo.setSelectedItem("Male");
        } else if ("F".equals(dbGender)) {
            genderCombo.setSelectedItem("Female");
        } else {
            genderCombo.setSelectedItem(dbGender);
        }
        
        addFormField(formPanel, gbc, "Surname:", surnameField, 0);
        addFormField(formPanel, gbc, "Firstname:", firstnameField, 1);
        addFormField(formPanel, gbc, "Middlename:", middlenameField, 2);
        addFormField(formPanel, gbc, "Birthday:", birthdayChooser, 3);
        addFormField(formPanel, gbc, "Age:", ageField, 4);
        addFormField(formPanel, gbc, "Gender:", genderCombo, 5);
        addFormField(formPanel, gbc, "Status:", statusCombo, 6);
        addFormField(formPanel, gbc, "House No:", houseField, 7);
        addFormField(formPanel, gbc, "Street:", streetField, 8);
        addFormField(formPanel, gbc, "Education:", educationField, 9);
        addFormField(formPanel, gbc, "Occupation:", occupationField, 10);
        addFormField(formPanel, gbc, "Class Group:", classGroupField, 11);
        addFormField(formPanel, gbc, "Voting Center:", votingCenterField, 12);
        addFormField(formPanel, gbc, "Health Record:", healthRecordField, 13);
        addFormField(formPanel, gbc, "Ethnicity:", ethnicityField, 14);
        addFormField(formPanel, gbc, "Contact:", contactField, 15);
        addFormField(formPanel, gbc, "Email:", emailField, 16);
        addFormField(formPanel, gbc, "FB Name:", fbNameField, 17);
        addFormField(formPanel, gbc, "Amount:", amountField, 18);
        addFormField(formPanel, gbc, "Date Received:", dateReceivedField, 19);
        addFormField(formPanel, gbc, "Type of Assistance:", typeOfAssistanceField, 20);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        buttonPanel.setBackground(Color.WHITE);
        
        JButton saveBtn = createActionButton("Save Changes", new Color(46, 204, 113));
        JButton cancelBtn = createActionButton("Cancel", new Color(149, 165, 166));
        
        saveBtn.addActionListener(e -> {
            try {
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(
                    "UPDATE beneficiaries SET SURNAME=?, FIRSTNAME=?, MIDDLENAME=?, BIRTHDAY=?, AGE=?, GENDER=?, STATUS=?, " +
                    "HOUSE_NO=?, STREET=?, EDUCATION=?, OCCUPATION_SKILL=?, CLASS_GROUP=?, VOTING_CENTER=?, " +
                    "HEALTH_RECORD=?, ETHNICITY=?, CONTACT=?, EMAIL=?, FB_NAME=?, AMOUNT=?, DATE_RECEIVED=?, TYPE_OF_ASSISTANCE=? WHERE SEQ=?"
                );
                
                ps.setString(1, surnameField.getText().trim().toUpperCase());
                ps.setString(2, firstnameField.getText().trim().toUpperCase());
                ps.setString(3, middlenameField.getText().trim().toUpperCase());
                
                String birthday = null;
                if (birthdayChooser.getDate() != null) {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                    birthday = sdf.format(birthdayChooser.getDate());
                }
                ps.setString(4, birthday);
                ps.setInt(5, Integer.parseInt(ageField.getText().trim()));
                
                String selectedGender = (String) genderCombo.getSelectedItem();
                String genderCode;
                if ("Male".equals(selectedGender)) {
                    genderCode = "M";
                } else if ("Female".equals(selectedGender)) {
                    genderCode = "F";
                } else {
                    genderCode = selectedGender;
                }
                ps.setString(6, genderCode);
                
                ps.setString(7, (String) statusCombo.getSelectedItem());
                ps.setString(8, houseField.getText().trim().toUpperCase());
                ps.setString(9, streetField.getText().trim().toUpperCase());
                ps.setString(10, educationField.getText().trim().toUpperCase());
                ps.setString(11, occupationField.getText().trim().toUpperCase());
                ps.setString(12, classGroupField.getText().trim().toUpperCase());
                ps.setString(13, votingCenterField.getText().trim().toUpperCase());
                ps.setString(14, healthRecordField.getText().trim().toUpperCase());
                ps.setString(15, ethnicityField.getText().trim().toUpperCase());
                ps.setString(16, contactField.getText().trim());
                ps.setString(17, emailField.getText().trim());
                ps.setString(18, fbNameField.getText().trim());
                ps.setString(19, amountField.getText().trim());
                ps.setString(20, dateReceivedField.getText().trim());
                ps.setString(21, typeOfAssistanceField.getText().trim().toUpperCase());
                ps.setInt(22, (int) model.getValueAt(modelRow, 0));
                ps.executeUpdate();
                
                loadTable();
                dialog.dispose();
                JOptionPane.showMessageDialog(this, "Record updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(dialog, "Error updating record: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancelBtn.addActionListener(e -> dialog.dispose());
        
        buttonPanel.add(saveBtn);
        buttonPanel.add(cancelBtn);
        
        JScrollPane scrollPane = new JScrollPane(formPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        dialog.add(scrollPane, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }
    
    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int modelRow = table.convertRowIndexToModel(viewRow);
        
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "⚠ Are you sure you want to delete this beneficiary record?\n\nThis action cannot be undone!",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        
        if (confirm != JOptionPane.YES_OPTION) return;
        
        try {
            Connection conn = DBConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement("DELETE FROM beneficiaries WHERE SEQ=?");
            ps.setInt(1, (int) model.getValueAt(modelRow, 0));
            ps.executeUpdate();
            
            loadTable();
            splitPane.setRightComponent(null);
            table.clearSelection();
            
            JOptionPane.showMessageDialog(this, "Record deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error deleting record: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
//    private void printBeneficiaryDetails() {
//        int viewRow = table.getSelectedRow();
//        if (viewRow < 0) {
//            JOptionPane.showMessageDialog(this, "Please select a beneficiary to print.", "No Selection", JOptionPane.WARNING_MESSAGE);
//            return;
//        }
//        
//        int modelRow = table.convertRowIndexToModel(viewRow);
//        
//        String ageValue = getStringValue(model.getValueAt(modelRow, 9));
//        String formattedAge = formatAgeWithCategory(ageValue);
//        
//        StringBuilder details = new StringBuilder();
//        details.append("╔══════════════════════════════════════════════════════════════╗\n");
//        details.append("║                    BENEFICIARY DETAILS                       ║\n");
//        details.append("╚══════════════════════════════════════════════════════════════╝\n\n");
//        details.append("SEQ: ").append(getStringValue(model.getValueAt(modelRow, 0))).append("\n");
//        details.append("Name: ").append(getStringValue(model.getValueAt(modelRow, 1))).append(", ").append(getStringValue(model.getValueAt(modelRow, 2))).append("\n");
//        details.append("Address: ").append(getStringValue(model.getValueAt(modelRow, 4))).append(" ").append(getStringValue(model.getValueAt(modelRow, 5))).append("\n");
//        details.append("Status: ").append(getStringValue(model.getValueAt(modelRow, 6))).append("\n");
//        details.append("Gender: ").append(getStringValue(model.getValueAt(modelRow, 7))).append("\n");
//        details.append("Age: ").append(formattedAge).append("\n");
//        details.append("Birthday: ").append(getStringValue(model.getValueAt(modelRow, 8))).append("\n");
//        details.append("Education: ").append(getStringValue(model.getValueAt(modelRow, 10))).append("\n");
//        details.append("Occupation: ").append(getStringValue(model.getValueAt(modelRow, 11))).append("\n");
//        details.append("Contact: ").append(getStringValue(model.getValueAt(modelRow, 18))).append("\n");
//        details.append("Email: ").append(getStringValue(model.getValueAt(modelRow, 16))).append("\n");
//        details.append("Amount: ₱").append(getStringValue(model.getValueAt(modelRow, 19))).append("\n");
//        details.append("Date Received: ").append(getStringValue(model.getValueAt(modelRow, 20))).append("\n");
//        details.append("Type of Assistance: ").append(getStringValue(model.getValueAt(modelRow, 22))).append("\n\n");
//        details.append("═══════════════════════════════════════════════════════════════\n");
//        details.append("Printed: ").append(new java.util.Date()).append("\n");
//        
//        JTextArea textArea = new JTextArea(details.toString());
//        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
//        textArea.setEditable(false);
//        textArea.setBackground(Color.WHITE);
//        
//        JScrollPane scrollPane = new JScrollPane(textArea);
//        scrollPane.setPreferredSize(new Dimension(550, 500));
//        
//        JOptionPane.showMessageDialog(this, scrollPane, "Print Preview", JOptionPane.INFORMATION_MESSAGE);
//    }
    
    private void exportToCSV() {
        try {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Save CSV File");
            fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
            
            String defaultFilename = "beneficiaries_export_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".csv";
            fileChooser.setSelectedFile(new File(defaultFilename));
            
            int userSelection = fileChooser.showSaveDialog(this);
            
            if (userSelection == JFileChooser.APPROVE_OPTION) {
                File fileToSave = fileChooser.getSelectedFile();
                String filePath = fileToSave.getAbsolutePath();
                
                if (!filePath.toLowerCase().endsWith(".csv")) {
                    filePath += ".csv";
                    fileToSave = new File(filePath);
                }
                
                java.io.FileWriter writer = new java.io.FileWriter(fileToSave);
                
                for (int i = 0; i < model.getColumnCount(); i++) {
                    if (i != 21) {
                        writer.append(model.getColumnName(i));
                        if (i < model.getColumnCount() - 1) writer.append(',');
                    }
                }
                writer.append('\n');
                
                for (int i = 0; i < model.getRowCount(); i++) {
                    for (int j = 0; j < model.getColumnCount(); j++) {
                        if (j != 21) {
                            Object value = model.getValueAt(i, j);
                            String stringValue = "";
                            
                            if (value != null && !(value instanceof byte[])) {
                                stringValue = value.toString().trim();
                                if ("—".equals(stringValue)) {
                                    stringValue = "";
                                }
                            }
                            
                            if (j == 9 && !stringValue.isEmpty() && !stringValue.equals("—")) {
                                stringValue = formatAgeWithCategory(stringValue);
                            }
                            
                            if (stringValue.contains(",") || stringValue.contains("\"") || stringValue.contains("\n")) {
                                stringValue = "\"" + stringValue.replace("\"", "\"\"") + "\"";
                            }
                            
                            writer.append(stringValue);
                            if (j < model.getColumnCount() - 1) writer.append(',');
                        }
                    }
                    writer.append('\n');
                }
                
                writer.flush();
                writer.close();
                
                JOptionPane.showMessageDialog(this, 
                    "Data exported successfully to:\n" + fileToSave.getAbsolutePath(), 
                    "Export Complete", 
                    JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error exporting data: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private String getStringValue(Object obj) {
        return obj != null && !obj.toString().isEmpty() ? obj.toString() : "—";
    }
    
    private JPanel createBottomStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(new Color(52, 73, 94));
        statusBar.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        totalRecordsLabel = new JLabel("Total Records: 0");
        totalRecordsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        totalRecordsLabel.setForeground(new Color(200, 200, 210));
        
        JLabel statusLabel = new JLabel("✓ Ready | Sort by ID (1 → 10) | Use horizontal scroll to view all columns");
        statusLabel.setFont(new Font("Dialog", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(46, 204, 113));
        
        statusBar.add(totalRecordsLabel, BorderLayout.WEST);
        statusBar.add(statusLabel, BorderLayout.EAST);
        
        return statusBar;
    }
    
    private ImageIcon createDefaultIcon() {
        BufferedImage img = new BufferedImage(110, 110, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();
        g2d.setColor(new Color(200, 200, 210));
        g2d.fillOval(0, 0, 105, 105);
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Dialog", Font.BOLD, 40));
        g2d.drawString("📸", 35, 65);
        g2d.dispose();
        return new ImageIcon(img);
    }
    private void setupKeyboardShortcuts() {
        InputMap inputMap = table.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = table.getActionMap();
        
        // F5 - Refresh
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refresh");
        actionMap.put("refresh", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadTable();
                JOptionPane.showMessageDialog(table, "Data refreshed successfully!", "Refresh", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        
        // Ctrl+F - Focus search field
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK), "focusSearch");
        actionMap.put("focusSearch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchField.requestFocus();
                searchField.selectAll();
            }
        });
        
        // Delete - Delete selected record
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "delete");
        actionMap.put("delete", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (table.getSelectedRow() >= 0) {
                    deleteSelected();
                }
            }
        });
        
        // Enter - Open selected record
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "openDetails");
        actionMap.put("openDetails", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (table.getSelectedRow() >= 0) {
                    openFullDetailsDialog();
                }
            }
        });
    }
}