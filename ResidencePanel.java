package codes;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.event.*;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Desktop;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

@SuppressWarnings({ "serial", "unused" })
public class ResidencePanel extends JPanel {

    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField searchField;
    private JComboBox<String> filterCombo;
    private JLabel totalRecordsLabel;
    private JPopupMenu tableContextMenu;
    private JSplitPane splitPane;
    private JScrollPane infoScroll;
    private JPanel profilePanel;
    private CardLayout cardLayout;
    private JPanel centerPanel;
    private byte[] currentImageBytes;
    private JLabel profilePicLabel;
    private ImageIcon defaultIcon;
    
    private byte[] logoBytes;
    private String logoBase64 = "";
    
    private JLabel lblFullName, lblAddress, lblStatus, lblGender, lblAge;
    private JLabel lblBirthday, lblEducation, lblOccupation, lblContact;
    private JLabel lblEmail, lblDateRegistered, lblHouseNo, lblStreet, lblSeq;

    public ResidencePanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(240, 242, 245));
        
        defaultIcon = createDefaultIcon();
        
        loadLogoFromResources();
        
        createTableModel();
        setupTable();
        setupContextMenu();
        
        JScrollPane tableScroll = createTableScrollPane();
        
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(new Color(240, 242, 245));
        leftPanel.add(createTableHeaderPanel(), BorderLayout.NORTH);
        leftPanel.add(tableScroll, BorderLayout.CENTER);
        
        createProfilePanel();
        
        infoScroll = new JScrollPane(profilePanel);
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
    
    private void loadLogoFromResources() {
        try {
            String[] paths = {
                "resources/icon1.png",
                "src/resources/icon1.png",
                "icon1.png",
                "./icon1.png"
            };
            
            InputStream inputStream = null;
            for (String path : paths) {
                File file = new File(path);
                if (file.exists()) {
                    inputStream = new FileInputStream(file);
                    break;
                }
            }
            
            if (inputStream == null) {
                inputStream = getClass().getResourceAsStream("/resources/icon1.png");
            }
            
            if (inputStream != null) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    baos.write(buffer, 0, read);
                }
                logoBytes = baos.toByteArray();
                logoBase64 = "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(logoBytes);
                System.out.println("Logo loaded successfully");
                inputStream.close();
            } else {
                System.out.println("Logo not found, using text placeholder");
            }
        } catch (Exception e) {
            System.out.println("Error loading logo: " + e.getMessage());
        }
    }
    
    private void createTableModel() {
        model = new DefaultTableModel(new Object[][]{}, new String[]{
            "SEQ", "SURNAME", "FIRSTNAME", "MIDDLENAME", "HOUSE NO", "STREET",
            "STATUS", "GENDER", "BIRTHDAY", "AGE", "EDUCATION", "OCCUPATION",
            "EMAIL", "CONTACT", "DATE REGISTERED", "IMAGE"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
            
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class;
                if (columnIndex == 15) return byte[].class;
                return String.class;
            }
        };
    }
    
    private void setupTable() {
        table = new JTable(model);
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
                    JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    c.setBackground(new Color(52, 152, 219));
                    c.setForeground(Color.WHITE);
                } else {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 245));
                    c.setForeground(Color.BLACK);
                }
                ((JComponent) c).setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(220, 220, 220)),
                    BorderFactory.createEmptyBorder(5, 10, 5, 10)));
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
        
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        sorter.setComparator(0, (id1, id2) -> ((Integer) id1).compareTo((Integer) id2));
        sorter.setSortKeys(java.util.Arrays.asList(new RowSorter.SortKey(0, SortOrder.ASCENDING)));
    }
    
    private void setupColumnWidths() {
        TableColumnModel columnModel = table.getColumnModel();
        int[] widths = {80, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 150, 0};
        for (int i = 0; i < widths.length && i < columnModel.getColumnCount(); i++) {
            columnModel.getColumn(i).setPreferredWidth(widths[i]);
            columnModel.getColumn(i).setMinWidth(40);
            columnModel.getColumn(i).setMaxWidth(350);
        }
        columnModel.getColumn(15).setMinWidth(0);
        columnModel.getColumn(15).setMaxWidth(0);
        columnModel.getColumn(15).setPreferredWidth(0);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    }
    
    private JScrollPane createTableScrollPane() {
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        return tableScroll;
    }
    
    private JPanel createTableHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(240, 242, 245));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 10, 20));
        
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftPanel.setOpaque(false);
        
        JLabel title = new JLabel("Residence Records");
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
        
        filterCombo = new JComboBox<>(new String[]{"All Records", "Male", "Female", "Senior (60+)", "Adult (20-59)", "Teen (13-19)"});
        filterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        filterCombo.setBackground(Color.WHITE);
        filterCombo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 210)),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        filterCombo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        filterCombo.addActionListener(e -> applyFilter());
        
        JButton refreshButton = createStyledButton("⟳ Refresh", new Color(46, 204, 113), new Color(39, 174, 96));
        refreshButton.addActionListener(e -> loadTable());
        
        JButton addResidentButton = createStyledButton("+ Add Resident", new Color(52, 152, 219), new Color(41, 128, 185));
        addResidentButton.addActionListener(e -> openAddResidentDialog());
        
        leftControls.add(searchField);
        leftControls.add(filterCombo);
        leftControls.add(refreshButton);
        leftControls.add(addResidentButton);
        
        top.add(leftControls, BorderLayout.WEST);
        return top;
    }
    
    private JTextField createSearchField() {
        JTextField field = new JTextField(22);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 210)),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)));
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
    
    private void createProfilePanel() {
        profilePanel = new JPanel();
        profilePanel.setLayout(new BoxLayout(profilePanel, BoxLayout.Y_AXIS));
        profilePanel.setBackground(Color.WHITE);
        profilePanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(44, 62, 80));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        JLabel title = new JLabel("Resident Profile");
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
        profilePanel.add(headerPanel);
        
        JPanel picturePanel = new JPanel();
        picturePanel.setLayout(new BoxLayout(picturePanel, BoxLayout.Y_AXIS));
        picturePanel.setBackground(Color.WHITE);
        picturePanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));
        picturePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        
        profilePicLabel = new JLabel();
        profilePicLabel.setPreferredSize(new Dimension(110, 110));
        profilePicLabel.setMaximumSize(new Dimension(110, 110));
        profilePicLabel.setHorizontalAlignment(SwingConstants.CENTER);
        profilePicLabel.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 210), 2));
        profilePicLabel.setBackground(new Color(248, 249, 250));
        profilePicLabel.setOpaque(true);
        profilePicLabel.setIcon(defaultIcon);
        profilePicLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JPanel imageBtnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        imageBtnPanel.setOpaque(false);
        imageBtnPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JButton viewImageBtn = createSmallButton("🔍 View", new Color(52, 152, 219));
        viewImageBtn.addActionListener(e -> viewFullImage());
        JButton changePhotoBtn = createSmallButton("📷 Change", new Color(46, 204, 113));
        changePhotoBtn.addActionListener(e -> showImageOptions());
        JButton removePhotoBtn = createSmallButton("🗑 Remove", new Color(231, 76, 60));
        removePhotoBtn.addActionListener(e -> removeImage());
        
        imageBtnPanel.add(viewImageBtn);
        imageBtnPanel.add(changePhotoBtn);
        imageBtnPanel.add(removePhotoBtn);
        
        picturePanel.add(profilePicLabel);
        picturePanel.add(Box.createVerticalStrut(10));
        picturePanel.add(imageBtnPanel);
        profilePanel.add(picturePanel);
        
        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.weightx = 1.0;
        
        addInfoRow(contentPanel, gbc, "Full Name:", 0, true);
        addInfoRow(contentPanel, gbc, "Address:", 1, true);
        addInfoRow(contentPanel, gbc, "House No.:", 2, false);
        addInfoRow(contentPanel, gbc, "Street:", 3, false);
        addInfoRow(contentPanel, gbc, "Status:", 4, false);
        addInfoRow(contentPanel, gbc, "Gender:", 5, false);
        addInfoRow(contentPanel, gbc, "Age:", 6, false);
        addInfoRow(contentPanel, gbc, "Birthday:", 7, false);
        addInfoRow(contentPanel, gbc, "Education:", 8, false);
        addInfoRow(contentPanel, gbc, "Occupation:", 9, false);
        addInfoRow(contentPanel, gbc, "Contact:", 10, false);
        addInfoRow(contentPanel, gbc, "Email:", 11, false);
        addInfoRow(contentPanel, gbc, "Date Registered:", 12, false);
        addInfoRow(contentPanel, gbc, "SEQ Number:", 13, true);
        
        profilePanel.add(contentPanel);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 15));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(220, 220, 230)));
        buttonPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        JButton editButton = createActionButton("✏ Edit", new Color(52, 152, 219));
        editButton.addActionListener(e -> openEditDialog());
        JButton deleteButton = createActionButton("🗑 Delete", new Color(231, 76, 60));
        deleteButton.addActionListener(e -> deleteSelected());
//        JButton printBtn = createActionButton("🖨 Print", new Color(46, 204, 113));
//        printBtn.addActionListener(e -> printDetails());
        
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
//        buttonPanel.add(printBtn);
        
        profilePanel.add(buttonPanel);
        profilePanel.add(Box.createVerticalGlue());
    }
    
    private void addInfoRow(JPanel panel, GridBagConstraints gbc, String label, int row, boolean isBold) {
        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = 0;
        labelGbc.gridy = row;
        labelGbc.weightx = 0.35;
        labelGbc.fill = GridBagConstraints.HORIZONTAL;
        labelGbc.insets = new Insets(8, 10, 8, 10);
        
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(80, 80, 90));
        panel.add(lbl, labelGbc);
        
        GridBagConstraints valueGbc = new GridBagConstraints();
        valueGbc.gridx = 1;
        valueGbc.gridy = row;
        valueGbc.weightx = 0.65;
        valueGbc.fill = GridBagConstraints.HORIZONTAL;
        valueGbc.insets = new Insets(8, 10, 8, 10);
        
        JLabel value = new JLabel("—");
        value.setFont(new Font("Segoe UI", isBold ? Font.BOLD : Font.PLAIN, 12));
        value.setForeground(isBold ? new Color(44, 62, 80) : new Color(60, 60, 70));
        panel.add(value, valueGbc);
        
        switch(label) {
            case "Full Name:": lblFullName = value; break;
            case "Address:": lblAddress = value; break;
            case "House No.:": lblHouseNo = value; break;
            case "Street:": lblStreet = value; break;
            case "Status:": lblStatus = value; break;
            case "Gender:": lblGender = value; break;
            case "Age:": lblAge = value; break;
            case "Birthday:": lblBirthday = value; break;
            case "Education:": lblEducation = value; break;
            case "Occupation:": lblOccupation = value; break;
            case "Contact:": lblContact = value; break;
            case "Email:": lblEmail = value; break;
            case "Date Registered:": lblDateRegistered = value; break;
            case "SEQ Number:": lblSeq = value; break;
        }
    }
    
    private JButton createSmallButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Dialog", Font.PLAIN, 11));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(bg.darker()); }
            public void mouseExited(MouseEvent e) { btn.setBackground(bg); }
        });
        return btn;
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
    
    private void setupContextMenu() {
        tableContextMenu = new JPopupMenu();
        
        JMenuItem viewItem = new JMenuItem("View Details");
        viewItem.addActionListener(e -> openFullDetailsDialog());
        JMenuItem editItem = new JMenuItem("Edit Record");
        editItem.addActionListener(e -> openEditDialog());
        JMenuItem deleteItem = new JMenuItem("Delete Record");
        deleteItem.addActionListener(e -> deleteSelected());
        JMenuItem refreshItem = new JMenuItem("Refresh");
        refreshItem.addActionListener(e -> loadTable());
        JMenuItem viewImageItem = new JMenuItem("View Photo");
        viewImageItem.addActionListener(e -> viewFullImage());
        JMenuItem changeImageItem = new JMenuItem("Change Photo");
        changeImageItem.addActionListener(e -> showImageOptions());
        
        tableContextMenu.add(viewItem);
        tableContextMenu.add(editItem);
        tableContextMenu.add(deleteItem);
        tableContextMenu.addSeparator();
        tableContextMenu.add(viewImageItem);
        tableContextMenu.add(changeImageItem);
        tableContextMenu.addSeparator();
        tableContextMenu.add(refreshItem);
        
        table.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { if (e.isPopupTrigger()) handleContextMenu(e); }
            public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) handleContextMenu(e); }
            private void handleContextMenu(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && !table.isRowSelected(row)) {
                    table.getSelectionModel().setSelectionInterval(row, row);
                }
                tableContextMenu.show(table, e.getX(), e.getY());
            }
        });
    }
    
    private void onSelect(ListSelectionEvent e) {
        if (e.getValueIsAdjusting()) return;
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int modelRow = table.convertRowIndexToModel(viewRow);
        splitPane.setRightComponent(infoScroll);
        
        String fullName = getStringValue(model.getValueAt(modelRow, 1)) + ", " + 
                         getStringValue(model.getValueAt(modelRow, 2)) + " " + 
                         getStringValue(model.getValueAt(modelRow, 3));
        String address = getStringValue(model.getValueAt(modelRow, 4)) + " " + getStringValue(model.getValueAt(modelRow, 5));
        
        lblFullName.setText(fullName);
        lblAddress.setText(address);
        lblHouseNo.setText(getStringValue(model.getValueAt(modelRow, 4)));
        lblStreet.setText(getStringValue(model.getValueAt(modelRow, 5)));
        lblStatus.setText(getStringValue(model.getValueAt(modelRow, 6)));
        
        String gender = getStringValue(model.getValueAt(modelRow, 7));
        if ("M".equals(gender)) gender = "Male";
        else if ("F".equals(gender)) gender = "Female";
        lblGender.setText(gender);
        
        String ageStr = getStringValue(model.getValueAt(modelRow, 9));
        String ageCategory = getAgeCategory(ageStr);
        lblAge.setText(ageStr + " years old (" + ageCategory + ")");
        
        lblBirthday.setText(getStringValue(model.getValueAt(modelRow, 8)));
        lblEducation.setText(getStringValue(model.getValueAt(modelRow, 10)));
        lblOccupation.setText(getStringValue(model.getValueAt(modelRow, 11)));
        lblContact.setText(getStringValue(model.getValueAt(modelRow, 13)));
        lblEmail.setText(getStringValue(model.getValueAt(modelRow, 12)));
        lblDateRegistered.setText(getStringValue(model.getValueAt(modelRow, 14)));
        lblSeq.setText(getStringValue(model.getValueAt(modelRow, 0)));
        
        byte[] image = (byte[]) model.getValueAt(modelRow, 15);
        currentImageBytes = image;
        if (image != null && image.length > 0) {
            ImageIcon icon = new ImageIcon(image);
            Image img = icon.getImage().getScaledInstance(110, 110, Image.SCALE_SMOOTH);
            profilePicLabel.setIcon(new ImageIcon(img));
        } else {
            profilePicLabel.setIcon(defaultIcon);
        }
    }
    
    private String getAgeCategory(String ageStr) {
        try {
            int age = Integer.parseInt(ageStr);
            if (age >= 60) {
                return "Senior";
            } else if (age >= 20) {
                return "Adult";
            } else if (age >= 13) {
                return "Teen";
            } else if (age >= 0) {
                return "Child";
            }
        } catch (NumberFormatException e) {
            return "Unknown";
        }
        return "Unknown";
    }

    public void loadTable() {
        SwingUtilities.invokeLater(() -> {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT * FROM residence ORDER BY SEQ ASC");
                 ResultSet rs = ps.executeQuery()) {
                
                model.setRowCount(0);
                while (rs.next()) {
                    addRowToModel(rs);
                }
                updateTotalRecords();
                if (sorter != null) {
                    sorter.setSortKeys(java.util.Arrays.asList(new RowSorter.SortKey(0, SortOrder.ASCENDING)));
                }
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error loading data: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
    
    private void addRowToModel(ResultSet rs) throws SQLException {
        model.addRow(new Object[]{
            rs.getInt("SEQ"), rs.getString("SURNAME"), rs.getString("FIRSTNAME"), rs.getString("MIDDLENAME"),
            rs.getString("HOUSE_NO"), rs.getString("STREET"), rs.getString("STATUS"), rs.getString("GENDER"),
            rs.getString("BIRTHDAY"), rs.getString("AGE"), rs.getString("EDUCATION"), rs.getString("OCCUPATION_SKILL"),
            rs.getString("EMAIL"), rs.getString("CONTACT"), rs.getString("DATE_REGISTERED"), rs.getBytes("IMAGE")
        });
    }
    
    private void performSearch() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + searchText, 1, 2, 3, 4, 5, 12, 13));
        }
    }
    
    private void applyFilter() {
        String filter = (String) filterCombo.getSelectedItem();
        if ("All Records".equals(filter)) { 
            sorter.setRowFilter(null); 
            return; 
        }
        
        RowFilter<DefaultTableModel, Integer> rowFilter = new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                if ("Male".equals(filter)) {
                    String gender = getStringValue(entry.getValue(7));
                    return "M".equals(gender) || "MALE".equals(gender);
                } else if ("Female".equals(filter)) {
                    String gender = getStringValue(entry.getValue(7));
                    return "F".equals(gender) || "FEMALE".equals(gender);
                } else if ("Senior (60+)".equals(filter)) {
                    try { 
                        int age = Integer.parseInt(getStringValue(entry.getValue(9))); 
                        return age >= 60; 
                    } catch (NumberFormatException e) { return false; }
                } else if ("Adult (20-59)".equals(filter)) {
                    try { 
                        int age = Integer.parseInt(getStringValue(entry.getValue(9))); 
                        return age >= 20 && age <= 59; 
                    } catch (NumberFormatException e) { return false; }
                } else if ("Teen (13-19)".equals(filter)) {
                    try { 
                        int age = Integer.parseInt(getStringValue(entry.getValue(9))); 
                        return age >= 13 && age <= 19; 
                    } catch (NumberFormatException e) { return false; }
                }
                return true;
            }
        };
        sorter.setRowFilter(rowFilter);
    }
    
    private void openAddResidentDialog() {
        JDialog addDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Add New Resident", true);
        addDialog.setLayout(new BorderLayout());
        addDialog.setSize(500, 650);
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
        
        com.toedter.calendar.JDateChooser birthdayChooser = new com.toedter.calendar.JDateChooser();
        birthdayChooser.setDateFormatString("yyyy-MM-dd");
        birthdayChooser.setPreferredSize(new Dimension(200, 35));
        birthdayChooser.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        
        JTextField houseField = new JTextField(15);
        JTextField streetField = new JTextField(15);
        JTextField contactField = new JTextField(15);
        JTextField emailField = new JTextField(15);
        JTextField educationField = new JTextField(15);
        JTextField occupationField = new JTextField(15);
        
        JComboBox<String> statusCombo = new JComboBox<>(new String[]{"Single", "Married", "Widowed", "Divorced"});
        JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Male", "Female"});
        
        addFormField(formPanel, gbc, "Surname:*", surnameField, 0);
        addFormField(formPanel, gbc, "Firstname:*", firstnameField, 1);
        addFormField(formPanel, gbc, "Middlename:", middlenameField, 2);
        addFormField(formPanel, gbc, "Gender:*", genderCombo, 3);
        addFormField(formPanel, gbc, "Status:*", statusCombo, 4);
        addFormField(formPanel, gbc, "Birthday:", birthdayChooser, 5);
        addFormField(formPanel, gbc, "House No.:", houseField, 6);
        addFormField(formPanel, gbc, "Street:", streetField, 7);
        addFormField(formPanel, gbc, "Contact:*", contactField, 8);
        addFormField(formPanel, gbc, "Email:", emailField, 9);
        addFormField(formPanel, gbc, "Education:", educationField, 10);
        addFormField(formPanel, gbc, "Occupation:", occupationField, 11);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        buttonPanel.setBackground(Color.WHITE);
        
        JButton saveBtn = createActionButton("Save Resident", new Color(46, 204, 113));
        JButton cancelBtn = createActionButton("Cancel", new Color(149, 165, 166));
        
        saveBtn.addActionListener(e -> {
            if (surnameField.getText().trim().isEmpty() || firstnameField.getText().trim().isEmpty() ||
                genderCombo.getSelectedIndex() == -1 || statusCombo.getSelectedIndex() == -1 ||
                contactField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(addDialog, "Please fill all required fields (*)", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO residence (SURNAME, FIRSTNAME, MIDDLENAME, GENDER, STATUS, BIRTHDAY, AGE, HOUSE_NO, STREET, CONTACT, EMAIL, EDUCATION, OCCUPATION_SKILL, DATE_REGISTERED) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                
                ps.setString(1, surnameField.getText().trim().toUpperCase());
                ps.setString(2, firstnameField.getText().trim().toUpperCase());
                ps.setString(3, middlenameField.getText().trim().toUpperCase());
                ps.setString(4, ((String) genderCombo.getSelectedItem()).substring(0, 1));
                ps.setString(5, (String) statusCombo.getSelectedItem());
                
                Date birthday = birthdayChooser.getDate();
                String birthdayStr = null;
                int age = 0;
                
                if (birthday != null) {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                    birthdayStr = sdf.format(birthday);
                    age = calculateAge(birthday);
                }
                
                ps.setString(6, birthdayStr);
                ps.setInt(7, age);
                ps.setString(8, houseField.getText().trim().toUpperCase());
                ps.setString(9, streetField.getText().trim().toUpperCase());
                ps.setString(10, contactField.getText().trim());
                ps.setString(11, emailField.getText().trim());
                ps.setString(12, educationField.getText().trim().toUpperCase());
                ps.setString(13, occupationField.getText().trim().toUpperCase());
                ps.setString(14, new SimpleDateFormat("dd-MMM-yy").format(new Date()));
                ps.executeUpdate();
                
                loadTable();
                addDialog.dispose();
                JOptionPane.showMessageDialog(this, "Resident added successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(addDialog, "Error saving resident: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancelBtn.addActionListener(e -> addDialog.dispose());
        buttonPanel.add(saveBtn);
        buttonPanel.add(cancelBtn);
        
        JScrollPane scrollPane = new JScrollPane(formPanel);
        scrollPane.setBorder(null);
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
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        panel.add(lbl, gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 0.65;
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        if (field instanceof JTextField) {
            ((JTextField) field).setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        }
        if (field instanceof JComboBox) {
            ((JComboBox<?>) field).setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        }
        if (field instanceof com.toedter.calendar.JDateChooser) {
            ((com.toedter.calendar.JDateChooser) field).setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 210)),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        }
        panel.add(field, gbc);
    }
    
    private void showImageOptions() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a resident first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String[] options = {"Upload from File"};
        int choice = JOptionPane.showOptionDialog(this, "Choose image source:", "Update Profile Picture",
            JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        
        if (choice == 0) uploadImageFromFile();
    }
    
    private void uploadImageFromFile() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png", "gif", "bmp"));
        
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (FileInputStream fis = new FileInputStream(fileChooser.getSelectedFile());
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                
                byte[] buffer = new byte[1024];
                int read;
                while ((read = fis.read(buffer)) != -1) {
                    bos.write(buffer, 0, read);
                }
                currentImageBytes = bos.toByteArray();
                
                ImageIcon icon = new ImageIcon(currentImageBytes);
                Image img = icon.getImage().getScaledInstance(110, 110, Image.SCALE_SMOOTH);
                profilePicLabel.setIcon(new ImageIcon(img));
                updateImageInDatabase(viewRow, currentImageBytes);
                
                JOptionPane.showMessageDialog(this, "Photo updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error uploading image: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void viewFullImage() {
        if (currentImageBytes == null || currentImageBytes.length == 0) {
            JOptionPane.showMessageDialog(this, "No image available for this resident.", "No Image", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        JDialog imageDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Resident Photo", true);
        imageDialog.setLayout(new BorderLayout());
        imageDialog.setSize(500, 550);
        imageDialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.BLACK);
        ImageIcon icon = new ImageIcon(currentImageBytes);
        Image img = icon.getImage();
        
        int maxWidth = 450, maxHeight = 450;
        int width = img.getWidth(null), height = img.getHeight(null);
        double ratio = Math.min((double) maxWidth / width, (double) maxHeight / height);
        int newWidth = (int) (width * ratio), newHeight = (int) (height * ratio);
        
        JLabel imageLabel = new JLabel(new ImageIcon(img.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH)));
        panel.add(imageLabel);
        
        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        closeBtn.setBackground(new Color(52, 152, 219));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.addActionListener(e -> imageDialog.dispose());
        
        JPanel btnPanel = new JPanel();
        btnPanel.add(closeBtn);
        imageDialog.add(panel, BorderLayout.CENTER);
        imageDialog.add(btnPanel, BorderLayout.SOUTH);
        imageDialog.setVisible(true);
    }
    
    private void removeImage() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int confirm = JOptionPane.showConfirmDialog(this, "Remove profile photo?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            updateImageInDatabase(viewRow, null);
            profilePicLabel.setIcon(defaultIcon);
            currentImageBytes = null;
        }
    }
    
    private void updateImageInDatabase(int viewRow, byte[] imageBytes) {
        try {
            int modelRow = table.convertRowIndexToModel(viewRow);
            int seq = (int) model.getValueAt(modelRow, 0);
            
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE residence SET IMAGE=? WHERE SEQ=?")) {
                if (imageBytes != null) {
                    ps.setBytes(1, imageBytes);
                } else {
                    ps.setNull(1, java.sql.Types.BLOB);
                }
                ps.setInt(2, seq);
                ps.executeUpdate();
            }
            loadTable();
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error updating image: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void openFullDetailsDialog() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int modelRow = table.convertRowIndexToModel(viewRow);
        
        JDialog detailDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Resident Details", true);
        detailDialog.setSize(600, 700);
        detailDialog.setLocationRelativeTo(this);
        
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(44, 62, 80));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        String name = getStringValue(model.getValueAt(modelRow, 1)) + ", " + getStringValue(model.getValueAt(modelRow, 2));
        JLabel nameLabel = new JLabel(name);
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
        
        String[][] details = {
            {"SEQ Number:", getStringValue(model.getValueAt(modelRow, 0))},
            {"Surname:", getStringValue(model.getValueAt(modelRow, 1))},
            {"Firstname:", getStringValue(model.getValueAt(modelRow, 2))},
            {"Middlename:", getStringValue(model.getValueAt(modelRow, 3))},
            {"House No.:", getStringValue(model.getValueAt(modelRow, 4))},
            {"Street:", getStringValue(model.getValueAt(modelRow, 5))},
            {"Status:", getStringValue(model.getValueAt(modelRow, 6))},
            {"Gender:", getStringValue(model.getValueAt(modelRow, 7))},
            {"Birthday:", getStringValue(model.getValueAt(modelRow, 8))},
            {"Age:", getStringValue(model.getValueAt(modelRow, 9))},
            {"Education:", getStringValue(model.getValueAt(modelRow, 10))},
            {"Occupation:", getStringValue(model.getValueAt(modelRow, 11))},
            {"Email:", getStringValue(model.getValueAt(modelRow, 12))},
            {"Contact:", getStringValue(model.getValueAt(modelRow, 13))},
            {"Date Registered:", getStringValue(model.getValueAt(modelRow, 14))}
        };
        
        for (int i = 0; i < details.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.35;
            JLabel label = new JLabel(details[i][0]);
            label.setFont(new Font("Segoe UI", Font.BOLD, 13));
            contentPanel.add(label, gbc);
            gbc.gridx = 1;
            gbc.weightx = 0.65;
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
        closeBtn.addActionListener(e -> detailDialog.dispose());
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(closeBtn);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        detailDialog.add(mainPanel);
        detailDialog.setVisible(true);
    }
    
    private void openEditDialog() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to edit.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Edit Resident", true);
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
        JTextField houseField = new JTextField(getStringValue(model.getValueAt(modelRow, 4)));
        JTextField streetField = new JTextField(getStringValue(model.getValueAt(modelRow, 5)));
        JTextField contactField = new JTextField(getStringValue(model.getValueAt(modelRow, 13)));
        JTextField emailField = new JTextField(getStringValue(model.getValueAt(modelRow, 12)));
        JTextField educationField = new JTextField(getStringValue(model.getValueAt(modelRow, 10)));
        JTextField occupationField = new JTextField(getStringValue(model.getValueAt(modelRow, 11)));
        
        JComboBox<String> statusCombo = new JComboBox<>(new String[]{"Single", "Married", "Widowed", "Divorced"});
        String currentStatus = getStringValue(model.getValueAt(modelRow, 6));
        if (!"—".equals(currentStatus)) {
            statusCombo.setSelectedItem(currentStatus);
        }
        
        JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Male", "Female"});
        String currentGender = getStringValue(model.getValueAt(modelRow, 7));
        if ("M".equals(currentGender)) {
            genderCombo.setSelectedItem("Male");
        } else if ("F".equals(currentGender)) {
            genderCombo.setSelectedItem("Female");
        }
        
        com.toedter.calendar.JDateChooser birthdayChooser = new com.toedter.calendar.JDateChooser();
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
        
        addFormField(formPanel, gbc, "Surname:", surnameField, 0);
        addFormField(formPanel, gbc, "Firstname:", firstnameField, 1);
        addFormField(formPanel, gbc, "Middlename:", middlenameField, 2);
        addFormField(formPanel, gbc, "Gender:", genderCombo, 3);
        addFormField(formPanel, gbc, "Status:", statusCombo, 4);
        addFormField(formPanel, gbc, "Birthday:", birthdayChooser, 5);
        addFormField(formPanel, gbc, "House No.:", houseField, 6);
        addFormField(formPanel, gbc, "Street:", streetField, 7);
        addFormField(formPanel, gbc, "Contact:", contactField, 8);
        addFormField(formPanel, gbc, "Email:", emailField, 9);
        addFormField(formPanel, gbc, "Education:", educationField, 10);
        addFormField(formPanel, gbc, "Occupation:", occupationField, 11);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        buttonPanel.setBackground(Color.WHITE);
        
        JButton saveBtn = createActionButton("Save Changes", new Color(46, 204, 113));
        JButton cancelBtn = createActionButton("Cancel", new Color(149, 165, 166));
        
        saveBtn.addActionListener(e -> {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                    "UPDATE residence SET SURNAME=?, FIRSTNAME=?, MIDDLENAME=?, GENDER=?, STATUS=?, BIRTHDAY=?, AGE=?, HOUSE_NO=?, STREET=?, CONTACT=?, EMAIL=?, EDUCATION=?, OCCUPATION_SKILL=? WHERE SEQ=?")) {
                
                ps.setString(1, surnameField.getText().trim().toUpperCase());
                ps.setString(2, firstnameField.getText().trim().toUpperCase());
                ps.setString(3, middlenameField.getText().trim().toUpperCase());
                
                String gender = ((String) genderCombo.getSelectedItem()).substring(0, 1);
                ps.setString(4, gender);
                ps.setString(5, (String) statusCombo.getSelectedItem());
                
                Date birthday = birthdayChooser.getDate();
                String birthdayStrValue = null;
                int age = 0;
                
                if (birthday != null) {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                    birthdayStrValue = sdf.format(birthday);
                    age = calculateAge(birthday);
                }
                
                ps.setString(6, birthdayStrValue);
                ps.setInt(7, age);
                ps.setString(8, houseField.getText().trim().toUpperCase());
                ps.setString(9, streetField.getText().trim().toUpperCase());
                ps.setString(10, contactField.getText().trim());
                ps.setString(11, emailField.getText().trim());
                ps.setString(12, educationField.getText().trim().toUpperCase());
                ps.setString(13, occupationField.getText().trim().toUpperCase());
                ps.setInt(14, (int) model.getValueAt(modelRow, 0));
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
        int confirm = JOptionPane.showConfirmDialog(this, "⚠ Are you sure you want to delete this record?\n\nThis action cannot be undone!", "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        
        try {
            int modelRow = table.convertRowIndexToModel(viewRow);
            int seq = (int) model.getValueAt(modelRow, 0);
            
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM residence WHERE SEQ=?")) {
                ps.setInt(1, seq);
                ps.executeUpdate();
            }
            loadTable();
            splitPane.setRightComponent(null);
            table.clearSelection();
            JOptionPane.showMessageDialog(this, "Record deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error deleting record: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void printDetails() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to print.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        
        String[] options = {"Print Preview", "Save as PDF", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this, "Choose an option:", "Resident Certificate",
            JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        
        if (choice == 0) showPrintPreview(modelRow);
        else if (choice == 1) saveCertificateAsPDF(modelRow);
    }
    
    private void showPrintPreview(int modelRow) {
        String surname = getStringValue(model.getValueAt(modelRow, 1));
        String firstname = getStringValue(model.getValueAt(modelRow, 2));
        String middlename = getStringValue(model.getValueAt(modelRow, 3));
        String fullName = surname + ", " + firstname + " " + middlename;
        String houseNo = getStringValue(model.getValueAt(modelRow, 4));
        String street = getStringValue(model.getValueAt(modelRow, 5));
        String fullAddress = houseNo + " " + street;
        String status = getStringValue(model.getValueAt(modelRow, 6));
        String gender = getStringValue(model.getValueAt(modelRow, 7));
        if ("M".equals(gender)) gender = "MALE";
        else if ("F".equals(gender)) gender = "FEMALE";
        String age = getStringValue(model.getValueAt(modelRow, 9));
        String birthday = getStringValue(model.getValueAt(modelRow, 8));
        String education = getStringValue(model.getValueAt(modelRow, 10));
        String occupation = getStringValue(model.getValueAt(modelRow, 11));
        String contact = getStringValue(model.getValueAt(modelRow, 13));
        String email = getStringValue(model.getValueAt(modelRow, 12));
        String dateRegistered = getStringValue(model.getValueAt(modelRow, 14));
        String seq = getStringValue(model.getValueAt(modelRow, 0));
        
        String html = generateCertificateHTML(fullName, fullAddress, houseNo, street, status, gender, 
                                               age, birthday, education, occupation, contact, email, 
                                               dateRegistered, seq);
        
        JEditorPane editorPane = new JEditorPane("text/html", html);
        editorPane.setEditable(false);
        editorPane.setBackground(Color.WHITE);
        
        JScrollPane scrollPane = new JScrollPane(editorPane);
        scrollPane.setPreferredSize(new Dimension(900, 800));
        
        JButton printBtn = new JButton("🖨 Print");
        printBtn.setBackground(new Color(184, 134, 11));
        printBtn.setForeground(Color.WHITE);
        JButton pdfBtn = new JButton("📄 Save as PDF");
        pdfBtn.setBackground(new Color(52, 152, 219));
        pdfBtn.setForeground(Color.WHITE);
        JButton closeBtn = new JButton("✖ Close");
        
        JDialog previewDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Print Preview", true);
        previewDialog.setLayout(new BorderLayout());
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        btnPanel.setBackground(new Color(240, 242, 245));
        btnPanel.add(printBtn);
        btnPanel.add(pdfBtn);
        btnPanel.add(closeBtn);
        previewDialog.add(scrollPane, BorderLayout.CENTER);
        previewDialog.add(btnPanel, BorderLayout.SOUTH);
        previewDialog.setSize(950, 900);
        previewDialog.setLocationRelativeTo(this);
        
        printBtn.addActionListener(e -> {
            try {
                editorPane.print();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
        
        pdfBtn.addActionListener(e -> {
            previewDialog.dispose();
            saveCertificateAsPDF(modelRow);
        });
        
        closeBtn.addActionListener(e -> previewDialog.dispose());
        previewDialog.setVisible(true);
    }
    
    private String generateCertificateHTML(String fullName, String fullAddress, String houseNo, String street,
                                            String status, String gender, String age, String birthday,
                                            String education, String occupation, String contact, 
                                            String email, String dateRegistered, String seq) {
        
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("    <meta charset=\"UTF-8\">\n");
        html.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        html.append("    <title>Resident Certificate</title>\n");
        html.append("    <style>\n");
        html.append("        body {\n");
        html.append("            background: #e5e5e5;\n");
        html.append("            font-family: \"Times New Roman\", serif;\n");
        html.append("            margin: 0;\n");
        html.append("            padding: 20px;\n");
        html.append("        }\n");
        html.append("        .certificate {\n");
        html.append("            width: 800px;\n");
        html.append("            margin: 30px auto;\n");
        html.append("            background: #fff;\n");
        html.append("            padding: 40px 50px;\n");
        html.append("            color: #000;\n");
        html.append("            position: relative;\n");
        html.append("            box-shadow: 0 0 10px rgba(0,0,0,0.1);\n");
        html.append("        }\n");
        html.append("        .header {\n");
        html.append("            display: flex;\n");
        html.append("            align-items: center;\n");
        html.append("            justify-content: center;\n");
        html.append("            gap: 20px;\n");
        html.append("        }\n");
        html.append("        .logo {\n");
        html.append("            width: 100px;\n");
        html.append("            height: 90px;\n");
        html.append("            border-radius: 50%;\n");
        html.append("            object-fit: cover;\n");
        html.append("        }\n");
        html.append("        .logo-placeholder {\n");
        html.append("            width: 100px;\n");
        html.append("            height: 90px;\n");
        html.append("            border-radius: 50%;\n");
        html.append("            background: #f0f0f0;\n");
        html.append("            display: flex;\n");
        html.append("            align-items: center;\n");
        html.append("            justify-content: center;\n");
        html.append("            font-size: 40px;\n");
        html.append("        }\n");
        html.append("        .header-text {\n");
        html.append("            text-align: center;\n");
        html.append("        }\n");
        html.append("        .header-text h1 {\n");
        html.append("            margin: 0;\n");
        html.append("            font-size: 32px;\n");
        html.append("            font-weight: bold;\n");
        html.append("        }\n");
        html.append("        .header-text p {\n");
        html.append("            margin: 0;\n");
        html.append("            font-size: 16px;\n");
        html.append("        }\n");
        html.append("        .title {\n");
        html.append("            text-align: center;\n");
        html.append("            margin-top: 40px;\n");
        html.append("        }\n");
        html.append("        .title h2 {\n");
        html.append("            margin: 0;\n");
        html.append("            font-size: 34px;\n");
        html.append("            font-weight: bold;\n");
        html.append("        }\n");
        html.append("        .issued {\n");
        html.append("            text-align: center;\n");
        html.append("            margin-top: 20px;\n");
        html.append("            font-size: 14px;\n");
        html.append("        }\n");
        html.append("        .fullname {\n");
        html.append("            text-align: center;\n");
        html.append("            margin-top: 15px;\n");
        html.append("            font-size: 32px;\n");
        html.append("            font-weight: bold;\n");
        html.append("        }\n");
        html.append("        .content {\n");
        html.append("            margin-top: 40px;\n");
        html.append("            font-size: 16px;\n");
        html.append("            line-height: 1.8;\n");
        html.append("        }\n");
        html.append("        .purpose {\n");
        html.append("            margin-top: 30px;\n");
        html.append("            text-align: justify;\n");
        html.append("            font-style: italic;\n");
        html.append("            color: #8b5a2b;\n");
        html.append("            font-size: 14px;\n");
        html.append("        }\n");
        html.append("        .signatures {\n");
        html.append("            margin-top: 80px;\n");
        html.append("            display: flex;\n");
        html.append("            justify-content: space-between;\n");
        html.append("        }\n");
        html.append("        .signature-box {\n");
        html.append("            text-align: center;\n");
        html.append("            width: 220px;\n");
        html.append("        }\n");
        html.append("        .line {\n");
        html.append("            border-top: 2px solid #000;\n");
        html.append("            margin-bottom: 5px;\n");
        html.append("        }\n");
        html.append("        .date-issued {\n");
        html.append("            margin-top: 70px;\n");
        html.append("            text-align: center;\n");
        html.append("        }\n");
        html.append("        .footer {\n");
        html.append("            margin-top: 70px;\n");
        html.append("            display: flex;\n");
        html.append("            justify-content: space-between;\n");
        html.append("            font-size: 14px;\n");
        html.append("        }\n");
        html.append("        @media print {\n");
        html.append("            body { background: white; padding: 0; }\n");
        html.append("            .certificate { box-shadow: none; margin: 0; }\n");
        html.append("        }\n");
        html.append("    </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");
        html.append("    <div class=\"certificate\">\n");
        html.append("        <div class=\"header\">\n");
        
        if (!logoBase64.isEmpty()) {
            html.append("            <img src=\"" + logoBase64 + "\" alt=\"Barangay Logo\" class=\"logo\">\n");
        } else {
            html.append("            <div class=\"logo-placeholder\">🏛️</div>\n");
        }
        
        html.append("            <div class=\"header-text\">\n");
        html.append("                <h1>Barangay 84 Zone 10</h1>\n");
        html.append("                <p>City of Pasay</p>\n");
        html.append("            </div>\n");
        html.append("        </div>\n");
        html.append("        <div class=\"title\">\n");
        html.append("            <h2>RESIDENT CERTIFICATE</h2>\n");
        html.append("        </div>\n");
        html.append("        <div class=\"issued\">\n");
        html.append("            THIS CERTIFICATE IS ISSUED TO:\n");
        html.append("        </div>\n");
        html.append("        <div class=\"fullname\">\n");
        html.append("            " + fullName.toUpperCase() + "\n");
        html.append("        </div>\n");
        html.append("        <div class=\"content\">\n");
        html.append("            <strong>Complete Address:</strong> " + fullAddress + "<br>\n");
        html.append("            <strong>House No:</strong> " + houseNo + "<br>\n");
        html.append("            <strong>Street:</strong> " + street + "<br>\n");
        html.append("            <strong>Civil Status:</strong> " + status + "<br>\n");
        html.append("            <strong>Sex:</strong> " + gender + "<br>\n");
        html.append("            <strong>Age:</strong> " + age + " years old<br>\n");
        html.append("            <strong>Date of Birth:</strong> " + birthday + "<br>\n");
        html.append("            <strong>Educational Attainment:</strong> " + education + "<br>\n");
        html.append("            <strong>Occupation:</strong> " + occupation + "<br>\n");
        html.append("            <strong>Contact Number:</strong> " + contact + "<br>\n");
        html.append("            <strong>Email Address:</strong> " + email + "<br>\n");
        html.append("            <strong>Date of Registration:</strong> " + dateRegistered + "<br>\n");
        html.append("            <strong>Resident ID No.:</strong> " + seq + "\n");
        html.append("        </div>\n");
        html.append("        <div class=\"purpose\">\n");
        html.append("            This certifies that the above-named person, whose information appears on the certificate,\n");
        html.append("            is a bona fide resident of Barangay 84 Zone 10, City of Manila. This certification is issued\n");
        html.append("            upon the request of the said resident for whatever legal purpose it may serve.\n");
        html.append("        </div>\n");
        html.append("        <div class=\"signatures\">\n");
        html.append("            <div class=\"signature-box\">\n");
        html.append("                <div class=\"line\"></div>\n");
        html.append("                Resident's Signature\n");
        html.append("            </div>\n");
        html.append("            <div class=\"signature-box\">\n");
        html.append("                <div class=\"line\"></div>\n");
        html.append("                Barangay Captain\n");
        html.append("            </div>\n");
        html.append("        </div>\n");
        html.append("        <div class=\"date-issued\">\n");
        html.append("            <div class=\"signature-box\" style=\"margin:auto;\">\n");
        html.append("                <div class=\"line\"></div>\n");
        html.append("                Date Issued\n");
        html.append("            </div>\n");
        html.append("        </div>\n");
        html.append("        <div class=\"footer\">\n");
        html.append("            <div>OR No : _______________________</div>\n");
        html.append("            <div>Issued on: " + new SimpleDateFormat("MMMM dd, yyyy").format(new Date()) + "</div>\n");
        html.append("        </div>\n");
        html.append("        <div style=\"text-align:center; font-size:12px; margin-top:10px;\">\n");
        html.append("            Document ID: " + seq + " " + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()) + "\n");
        html.append("        </div>\n");
        html.append("    </div>\n");
        html.append("</body>\n");
        html.append("</html>");
        
        return html.toString();
    }
    
    private void saveCertificateAsPDF(int modelRow) {
        try {
            String surname = getStringValue(model.getValueAt(modelRow, 1));
            String firstname = getStringValue(model.getValueAt(modelRow, 2));
            String middlename = getStringValue(model.getValueAt(modelRow, 3));
            String fullName = surname + ", " + firstname + " " + middlename;
            String houseNo = getStringValue(model.getValueAt(modelRow, 4));
            String street = getStringValue(model.getValueAt(modelRow, 5));
            String fullAddress = houseNo + " " + street;
            String status = getStringValue(model.getValueAt(modelRow, 6));
            String gender = getStringValue(model.getValueAt(modelRow, 7));
            if ("M".equals(gender)) gender = "MALE";
            else if ("F".equals(gender)) gender = "FEMALE";
            String age = getStringValue(model.getValueAt(modelRow, 9));
            String birthday = getStringValue(model.getValueAt(modelRow, 8));
            String education = getStringValue(model.getValueAt(modelRow, 10));
            String occupation = getStringValue(model.getValueAt(modelRow, 11));
            String contact = getStringValue(model.getValueAt(modelRow, 13));
            String email = getStringValue(model.getValueAt(modelRow, 12));
            String dateRegistered = getStringValue(model.getValueAt(modelRow, 14));
            String seq = getStringValue(model.getValueAt(modelRow, 0));
            
            String html = generateCertificateHTML(fullName, fullAddress, houseNo, street, status, gender, 
                                                   age, birthday, education, occupation, contact, email, 
                                                   dateRegistered, seq);
            
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Save PDF Certificate");
            fileChooser.setSelectedFile(new File("Resident_Certificate_" + surname + "_" + firstname + ".pdf"));
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File pdfFile = fileChooser.getSelectedFile();
                if (!pdfFile.getName().toLowerCase().endsWith(".pdf")) {
                    pdfFile = new File(pdfFile.getAbsolutePath() + ".pdf");
                }
                
                try {
                    com.itextpdf.text.Document document = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.LETTER);
                    com.itextpdf.text.pdf.PdfWriter writer = com.itextpdf.text.pdf.PdfWriter.getInstance(document, new FileOutputStream(pdfFile));
                    document.open();
                    
                    org.jsoup.nodes.Document jsoupDoc = org.jsoup.Jsoup.parse(html);
                    String formattedHtml = jsoupDoc.html();
                    
                    @SuppressWarnings("deprecation")
                    com.itextpdf.text.html.simpleparser.HTMLWorker htmlWorker = new com.itextpdf.text.html.simpleparser.HTMLWorker(document);
                    htmlWorker.parse(new java.io.StringReader(formattedHtml));
                    
                    document.close();
                    
                    JOptionPane.showMessageDialog(this, "PDF saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    
                    int openOption = JOptionPane.showConfirmDialog(this, "Do you want to open the file?", "PDF Saved", JOptionPane.YES_NO_OPTION);
                    if (openOption == JOptionPane.YES_OPTION) {
                        Desktop.getDesktop().open(pdfFile);
                    }
                } catch (Exception e) {
                    String htmlFile = pdfFile.getAbsolutePath().replace(".pdf", ".html");
                    try (FileOutputStream fos = new FileOutputStream(htmlFile)) {
                        fos.write(html.getBytes());
                        JOptionPane.showMessageDialog(this, "HTML file saved successfully!\n(Please open in browser to print)", "Success", JOptionPane.INFORMATION_MESSAGE);
                        Desktop.getDesktop().open(new File(htmlFile));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error creating PDF: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void exportToCSV() {
        try {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Save CSV File");
            String defaultFilename = "residence_export_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".csv";
            fileChooser.setSelectedFile(new File(defaultFilename));
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File fileToSave = fileChooser.getSelectedFile();
                String filePath = fileToSave.getAbsolutePath();
                if (!filePath.toLowerCase().endsWith(".csv")) filePath += ".csv";
                
                try (java.io.FileWriter writer = new java.io.FileWriter(filePath)) {
                    for (int i = 0; i < model.getColumnCount() - 1; i++) {
                        writer.append(model.getColumnName(i));
                        if (i < model.getColumnCount() - 2) writer.append(',');
                    }
                    writer.append('\n');
                    
                    for (int i = 0; i < model.getRowCount(); i++) {
                        for (int j = 0; j < model.getColumnCount() - 1; j++) {
                            Object value = model.getValueAt(i, j);
                            String stringValue = (value != null && !(value instanceof byte[])) ? value.toString().trim() : "";
                            if ("—".equals(stringValue)) stringValue = "";
                            if (stringValue.contains(",") || stringValue.contains("\"") || stringValue.contains("\n")) {
                                stringValue = "\"" + stringValue.replace("\"", "\"\"") + "\"";
                            }
                            writer.append(stringValue);
                            if (j < model.getColumnCount() - 2) writer.append(',');
                        }
                        writer.append('\n');
                    }
                }
                JOptionPane.showMessageDialog(this, "Data exported successfully!", "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error exporting data: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateTotalRecords() {
        totalRecordsLabel.setText("Total Records: " + model.getRowCount());
    }
    
    private String getStringValue(Object obj) {
        return obj != null && !obj.toString().isEmpty() ? obj.toString() : "—";
    }
    
    private ImageIcon createDefaultIcon() {
        BufferedImage img = new BufferedImage(110, 110, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();
        g2d.setColor(new Color(200, 200, 210));
        g2d.fillOval(0, 0, 105, 105);
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Dialog", Font.BOLD, 40));
        g2d.drawString("📷", 35, 65);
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