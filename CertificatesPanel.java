package codes;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import javax.imageio.ImageIO;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.printing.PDFPageable;

import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Cursor;
import java.io.ByteArrayOutputStream;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

// OpenCV imports
import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;

@SuppressWarnings({ "serial", "unused" })
public class CertificatesPanel extends JPanel {
    
    static {
        boolean loaded = false;
        
        try {
            System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
            System.out.println("OpenCV loaded successfully from system path");
            loaded = true;
        } catch (UnsatisfiedLinkError e) {
            System.err.println("OpenCV not found in system path");
        }
        
        if (!loaded) {
            try {
                java.net.URL resource = CertificatesPanel.class.getResource("opencv_java455.dll");
                if (resource != null) {
                    String opencvPath = resource.getPath();
                    System.load(opencvPath);
                    System.out.println("OpenCV loaded from classpath: " + opencvPath);
                    loaded = true;
                } else {
                    String opencvPath = "C:/opencv/build/java/x64/opencv_java455.dll";
                    File file = new File(opencvPath);
                    if (file.exists()) {
                        System.load(opencvPath);
                        System.out.println("OpenCV loaded from: " + opencvPath);
                        loaded = true;
                    } else {
                        System.err.println("OpenCV native library not found. Camera functionality disabled.");
                    }
                }
            } catch (Exception ex) {
                System.err.println("Failed to load OpenCV: " + ex.getMessage());
            }
        }
        
        openCVAvailable = loaded;
    }
    
    // Constants
    private static final Color COLOR_PRIMARY = new Color(33, 150, 243);
    private static final Color COLOR_SUCCESS = new Color(76, 175, 80);
    private static final Color COLOR_WARNING = new Color(255, 193, 7);
    private static final Color COLOR_DARK = new Color(33, 33, 33);
    private static final Color COLOR_GRAY = new Color(117, 117, 117);
    private static final Color COLOR_BG_LIGHT = new Color(248, 249, 250);
    private static final Color COLOR_WHITE = new Color(255, 255, 255);
    private static final Color COLOR_INDIGENCY = new Color(63, 81, 181);
    private static final Color COLOR_RESIDENCY = new Color(0, 150, 136);
    private static final Color COLOR_BUSINESS = new Color(255, 87, 34);
    
    // Common components
    private JTextField txtFullName;
    private JTextField txtPurpose;
    private JTextField txtDay;
    private JComboBox<String> cmbMonth;
    private JTextField txtYear;
    private JButton btnGenerate;
    private JButton btnPrint;
    private JButton btnSave;
    private JButton btnClear;
    private JButton btnUploadImage;
    private JButton btnCaptureImage;
    private JPanel pdfPreviewPanel;
    private JLabel lblImagePreview;
    private JScrollPane mainScrollPane;
    private JPanel mainContent;
    private JPanel controlPanel;
    private JPanel cardPanel;
    private CardLayout cardLayout;
    private JLabel lblDetails;
    
    // Certificate type panels
    private BarangayClearancePanel clearancePanel;
    private IndigencyPanel indigencyPanel;
    private ResidencyPanel residencyPanel;
    private BusinessPermitPanel businessPanel;
    
    // Common data
    private File generatedPDF;
    private PDDocument document;
    private byte[] currentPicture;
    private byte[] defaultPicture;
    
    private enum CertificateType {
        BARANGAY_CLEARANCE,
        INDIGENCY,
        RESIDENCY,
        BUSINESS_PERMIT
    }
    private CertificateType currentCertificateType = CertificateType.BARANGAY_CLEARANCE;
    
    private VideoCapture camera;
    private Thread cameraThread;
    private boolean cameraRunning;
    private JLabel cameraPreviewLabel;
    private JDialog cameraDialog;
    private static boolean openCVAvailable = false;
    
    private String[] months = {
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    };
    
    public CertificatesPanel() {
        setLayout(new BorderLayout());
        setBackground(COLOR_BG_LIGHT);
        initializeUI();
        loadDefaultPicture();
        checkOpenCV();
        setupResponsiveListener();
    }
    
    // ==================== INNER PANEL CLASSES ====================
    
    /**
     * Panel for Barangay Clearance - Single field: Address
     */
    private class BarangayClearancePanel extends JPanel {
        private JTextField txtAddress;
        
        public BarangayClearancePanel() {
            setOpaque(false);
            setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(2, 0, 2, 0);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.12;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            JLabel lblAddress = new JLabel("Address:");
            lblAddress.setFont(new Font("Dialog", Font.BOLD, 13));
            lblAddress.setPreferredSize(new Dimension(80, 30));
            add(lblAddress, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = 0;
            gbc.weightx = 0.88;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            txtAddress = new JTextField();
            txtAddress.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtAddress.setPreferredSize(new Dimension(400, 35));
            txtAddress.setToolTipText("Enter the complete address");
            add(txtAddress, gbc);
        }
        
        public String getAddress() {
            return txtAddress.getText().trim();
        }
        
        public void clearFields() {
            txtAddress.setText("");
        }
        
        public void setAddress(String address) {
            txtAddress.setText(address);
        }
    }
    
    /**
     * Panel for Certificate of Indigency - Single field: Birthday
     */
    private class IndigencyPanel extends JPanel {
        private JTextField txtBirthday;
        
        public IndigencyPanel() {
            setOpaque(false);
            setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(2, 0, 2, 0);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.12;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            JLabel lblBirthday = new JLabel("Birthday:");
            lblBirthday.setFont(new Font("Dialog", Font.BOLD, 13));
            lblBirthday.setPreferredSize(new Dimension(80, 30));
            add(lblBirthday, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = 0;
            gbc.weightx = 0.88;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            txtBirthday = new JTextField();
            txtBirthday.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtBirthday.setPreferredSize(new Dimension(400, 35));
            txtBirthday.setToolTipText("Enter birthday (e.g., February 24, 2000)");
            add(txtBirthday, gbc);
        }
        
        public String getBirthday() {
            return txtBirthday.getText().trim();
        }
        
        public void clearFields() {
            txtBirthday.setText("");
        }
        
        public void setBirthday(String birthday) {
            txtBirthday.setText(birthday);
        }
    }
    
    /**
     * Panel for Certificate of Residency - Three fields in one row
     */
    private class ResidencyPanel extends JPanel {
        private JTextField txtAge;
        private JTextField txtNo;
        private JTextField txtStreet;
        
        public ResidencyPanel() {
            setOpaque(false);
            setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(2, 0, 2, 0);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            
            // Age
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.06;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            JLabel lblAge = new JLabel("Age:");
            lblAge.setFont(new Font("Dialog", Font.BOLD, 13));
            lblAge.setPreferredSize(new Dimension(40, 30));
            add(lblAge, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = 0;
            gbc.weightx = 0.10;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            txtAge = new JTextField(5);
            txtAge.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtAge.setPreferredSize(new Dimension(80, 35));
            txtAge.setToolTipText("Enter age");
            txtAge.setName("txtAge");
            add(txtAge, gbc);
            
            // No.
            gbc.gridx = 2;
            gbc.gridy = 0;
            gbc.weightx = 0.06;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            JLabel lblNo = new JLabel("No.:");
            lblNo.setFont(new Font("Dialog", Font.BOLD, 13));
            lblNo.setPreferredSize(new Dimension(35, 30));
            add(lblNo, gbc);
            
            gbc.gridx = 3;
            gbc.gridy = 0;
            gbc.weightx = 0.15;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            txtNo = new JTextField(10);
            txtNo.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtNo.setPreferredSize(new Dimension(120, 35));
            txtNo.setToolTipText("Enter house/street number");
            txtNo.setName("txtNo");
            add(txtNo, gbc);
            
            // Street
            gbc.gridx = 4;
            gbc.gridy = 0;
            gbc.weightx = 0.08;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            JLabel lblStreet = new JLabel("Street:");
            lblStreet.setFont(new Font("Dialog", Font.BOLD, 13));
            lblStreet.setPreferredSize(new Dimension(55, 30));
            add(lblStreet, gbc);
            
            gbc.gridx = 5;
            gbc.gridy = 0;
            gbc.weightx = 0.55;
            gbc.gridwidth = 1;
            gbc.anchor = GridBagConstraints.WEST;
            txtStreet = new JTextField(15);
            txtStreet.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtStreet.setPreferredSize(new Dimension(200, 35));
            txtStreet.setToolTipText("Enter street name");
            txtStreet.setName("txtStreet");
            add(txtStreet, gbc);
        }
        
        public String getAge() {
            return txtAge.getText().trim();
        }
        
        public String getHouseNumber() {
            return txtNo.getText().trim();
        }
        
        public String getStreet() {
            return txtStreet.getText().trim();
        }
        
        public String getFullAddress() {
            String no = getHouseNumber();
            String street = getStreet();
            if (no.isEmpty() && street.isEmpty()) return "";
            return no + " " + street;
        }
        
        public int getAgeValue() throws NumberFormatException {
            return Integer.parseInt(txtAge.getText().trim());
        }
        
        public void clearFields() {
            txtAge.setText("");
            txtNo.setText("");
            txtStreet.setText("");
        }
        
        public void setAge(String age) {
            txtAge.setText(age);
        }
        
        public void setHouseNumber(String number) {
            txtNo.setText(number);
        }
        
        public void setStreet(String street) {
            txtStreet.setText(street);
        }
    }
    
    /**
     * Panel for Barangay Business Permit - Multiple fields
     */
    private class BusinessPermitPanel extends JPanel {
        private JTextField txtBusinessName;
        private JTextField txtProprietor;
        private JTextField txtPermitNumber;
        private JTextField txtBusinessAddress;
        private JTextField txtBusinessLocation;
        private JTextField txtStatus;
        private JTextField txtValidUntil;
        private JTextField txtAmountPaid;
        private JCheckBox chkSameAsProprietor;
        
        public BusinessPermitPanel() {
            setOpaque(false);
            setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(3, 5, 3, 5);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            
            int row = 0;
            
            // Business Name
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblBusinessName = new JLabel("Business Name:");
            lblBusinessName.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblBusinessName, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.78;
            gbc.gridwidth = 5;
            txtBusinessName = new JTextField();
            txtBusinessName.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtBusinessName.setPreferredSize(new Dimension(250, 35));
            txtBusinessName.setToolTipText("Enter business name");
            txtBusinessName.setName("txtBusinessName");
            add(txtBusinessName, gbc);
            row++;
            
            // Proprietor
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblProprietor = new JLabel("Proprietor:");
            lblProprietor.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblProprietor, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.50;
            gbc.gridwidth = 3;
            txtProprietor = new JTextField();
            txtProprietor.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtProprietor.setPreferredSize(new Dimension(200, 35));
            txtProprietor.setToolTipText("Enter proprietor name");
            txtProprietor.setName("txtProprietor");
            add(txtProprietor, gbc);
            
            gbc.gridx = 4;
            gbc.gridy = row;
            gbc.weightx = 0.28;
            gbc.gridwidth = 2;
            chkSameAsProprietor = new JCheckBox("Same as Owner");
            chkSameAsProprietor.setFont(new Font("Dialog", Font.PLAIN, 11));
            chkSameAsProprietor.setToolTipText("Check if proprietor is the same as the owner");
            add(chkSameAsProprietor, gbc);
            row++;
            
            // Permit Number
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblPermitNumber = new JLabel("Permit Number:");
            lblPermitNumber.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblPermitNumber, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.78;
            gbc.gridwidth = 5;
            txtPermitNumber = new JTextField();
            txtPermitNumber.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtPermitNumber.setPreferredSize(new Dimension(250, 35));
            txtPermitNumber.setToolTipText("Enter permit number");
            txtPermitNumber.setName("txtPermitNumber");
            add(txtPermitNumber, gbc);
            row++;
            
            // Business Address
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblBusinessAddress = new JLabel("Business Address:");
            lblBusinessAddress.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblBusinessAddress, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.78;
            gbc.gridwidth = 5;
            txtBusinessAddress = new JTextField();
            txtBusinessAddress.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtBusinessAddress.setPreferredSize(new Dimension(250, 35));
            txtBusinessAddress.setToolTipText("Enter business address");
            txtBusinessAddress.setName("txtBusinessAddress");
            add(txtBusinessAddress, gbc);
            row++;
            
            // Business Location
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblBusinessLocation = new JLabel("Business Location:");
            lblBusinessLocation.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblBusinessLocation, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.78;
            gbc.gridwidth = 5;
            txtBusinessLocation = new JTextField();
            txtBusinessLocation.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtBusinessLocation.setPreferredSize(new Dimension(250, 35));
            txtBusinessLocation.setToolTipText("Enter business location");
            txtBusinessLocation.setName("txtBusinessLocation");
            add(txtBusinessLocation, gbc);
            row++;
            
            // Status
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblStatus = new JLabel("Status:");
            lblStatus.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblStatus, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.78;
            gbc.gridwidth = 5;
            txtStatus = new JTextField();
            txtStatus.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtStatus.setPreferredSize(new Dimension(250, 35));
            txtStatus.setToolTipText("Enter status (e.g., Active, Pending)");
            txtStatus.setName("txtStatus");
            add(txtStatus, gbc);
            row++;
            
            // Valid Until
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblValidUntil = new JLabel("Valid Until:");
            lblValidUntil.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblValidUntil, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.78;
            gbc.gridwidth = 5;
            txtValidUntil = new JTextField();
            txtValidUntil.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtValidUntil.setPreferredSize(new Dimension(250, 35));
            txtValidUntil.setToolTipText("Enter valid until date");
            txtValidUntil.setName("txtValidUntil");
            add(txtValidUntil, gbc);
            row++;
            
            // Amount Paid
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0.22;
            gbc.gridwidth = 1;
            JLabel lblAmountPaid = new JLabel("Amount Paid:");
            lblAmountPaid.setFont(new Font("Dialog", Font.BOLD, 12));
            add(lblAmountPaid, gbc);
            
            gbc.gridx = 1;
            gbc.gridy = row;
            gbc.weightx = 0.78;
            gbc.gridwidth = 5;
            txtAmountPaid = new JTextField();
            txtAmountPaid.setFont(new Font("Dialog", Font.PLAIN, 13));
            txtAmountPaid.setPreferredSize(new Dimension(250, 35));
            txtAmountPaid.setToolTipText("Enter amount paid");
            txtAmountPaid.setName("txtAmountPaid");
            add(txtAmountPaid, gbc);
        }
        
        public String getBusinessName() {
            return txtBusinessName.getText().trim();
        }
        
        public String getProprietor() {
            return txtProprietor.getText().trim();
        }
        
        public String getPermitNumber() {
            return txtPermitNumber.getText().trim();
        }
        
        public String getBusinessAddress() {
            return txtBusinessAddress.getText().trim();
        }
        
        public String getBusinessLocation() {
            return txtBusinessLocation.getText().trim();
        }
        
        public String getStatus() {
            return txtStatus.getText().trim();
        }
        
        public String getValidUntil() {
            return txtValidUntil.getText().trim();
        }
        
        public String getAmountPaid() {
            return txtAmountPaid.getText().trim();
        }
        
        public boolean isSameAsProprietor() {
            return chkSameAsProprietor.isSelected();
        }
        
        public void clearFields() {
            txtBusinessName.setText("");
            txtProprietor.setText("");
            txtPermitNumber.setText("");
            txtBusinessAddress.setText("");
            txtBusinessLocation.setText("");
            txtStatus.setText("");
            txtValidUntil.setText("");
            txtAmountPaid.setText("");
            chkSameAsProprietor.setSelected(false);
        }
        
        public void setBusinessName(String name) {
            txtBusinessName.setText(name);
        }
        
        public void setProprietor(String proprietor) {
            txtProprietor.setText(proprietor);
        }
        
        public void setPermitNumber(String number) {
            txtPermitNumber.setText(number);
        }
        
        public void setBusinessAddress(String address) {
            txtBusinessAddress.setText(address);
        }
        
        public void setBusinessLocation(String location) {
            txtBusinessLocation.setText(location);
        }
        
        public void setStatus(String status) {
            txtStatus.setText(status);
        }
        
        public void setValidUntil(String validUntil) {
            txtValidUntil.setText(validUntil);
        }
        
        public void setAmountPaid(String amount) {
            txtAmountPaid.setText(amount);
        }
        
        public void setSameAsProprietor(boolean selected) {
            chkSameAsProprietor.setSelected(selected);
        }
        
        public void syncProprietorWithOwner(String ownerName) {
            if (chkSameAsProprietor.isSelected()) {
                txtProprietor.setText(ownerName);
                txtProprietor.setEnabled(false);
            } else {
                txtProprietor.setEnabled(true);
            }
        }
        
        public void setupProprietorSync(JTextField ownerField) {
            chkSameAsProprietor.addActionListener(e -> {
                if (chkSameAsProprietor.isSelected()) {
                    txtProprietor.setText(ownerField.getText());
                    txtProprietor.setEnabled(false);
                } else {
                    txtProprietor.setEnabled(true);
                    txtProprietor.setText("");
                }
            });
            
            ownerField.addActionListener(e -> {
                if (chkSameAsProprietor.isSelected()) {
                    txtProprietor.setText(ownerField.getText());
                }
            });
        }
    }
    
    // ==================== END INNER PANEL CLASSES ====================
    
    private void setupResponsiveListener() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustForScreenSize();
            }
        });
    }
    
    private void adjustForScreenSize() {
        Dimension screenSize = getSize();
        int width = screenSize.width;
        
        if (width < 900) {
            setSmallScreenLayout();
        } else if (width < 1200) {
            setMediumScreenLayout();
        } else {
            setLargeScreenLayout();
        }
        
        adjustFontSizes(width);
        revalidate();
        repaint();
    }
    
    private void setSmallScreenLayout() {
        if (controlPanel != null) {
            controlPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(224, 224, 224), 1),
                new EmptyBorder(10, 10, 10, 10)
            ));
        }
        
        if (pdfPreviewPanel != null) {
            pdfPreviewPanel.setPreferredSize(new Dimension(getWidth() - 40, 300));
        }
    }
    
    private void setMediumScreenLayout() {
        if (controlPanel != null) {
            controlPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(224, 224, 224), 1),
                new EmptyBorder(15, 15, 15, 15)
            ));
        }
        
        if (pdfPreviewPanel != null) {
            pdfPreviewPanel.setPreferredSize(new Dimension(getWidth() - 40, 400));
        }
    }
    
    private void setLargeScreenLayout() {
        if (controlPanel != null) {
            controlPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(224, 224, 224), 1),
                new EmptyBorder(20, 25, 20, 25)
            ));
        }
        
        if (pdfPreviewPanel != null) {
            pdfPreviewPanel.setPreferredSize(new Dimension(850, 550));
        }
    }
    
    private void adjustFontSizes(int screenWidth) {
        int titleSize, subtitleSize, labelSize, buttonSize;
        
        if (screenWidth < 900) {
            titleSize = 16;
            subtitleSize = 11;
            labelSize = 11;
            buttonSize = 11;
        } else if (screenWidth < 1200) {
            titleSize = 18;
            subtitleSize = 12;
            labelSize = 12;
            buttonSize = 12;
        } else {
            titleSize = 20;
            subtitleSize = 13;
            labelSize = 13;
            buttonSize = 13;
        }
        
        for (Component comp : getComponents()) {
            updateComponentFonts(comp, titleSize, subtitleSize, labelSize, buttonSize);
        }
    }
    
    private void updateComponentFonts(Component comp, int titleSize, int subtitleSize, int labelSize, int buttonSize) {
        if (comp instanceof JLabel) {
            JLabel label = (JLabel) comp;
            Font currentFont = label.getFont();
            if (currentFont.getSize() >= 18) {
                label.setFont(new Font("Dialog", Font.BOLD, titleSize));
            } else if (currentFont.getSize() >= 16) {
                label.setFont(new Font("Dialog", Font.BOLD, titleSize - 2));
            } else if (currentFont.getSize() == 13 && currentFont.getStyle() == Font.PLAIN) {
                label.setFont(new Font("Dialog", Font.PLAIN, subtitleSize));
            } else if (currentFont.getSize() == 13 && currentFont.getStyle() == Font.BOLD) {
                label.setFont(new Font("Dialog", Font.BOLD, labelSize));
            }
        } else if (comp instanceof JButton) {
            JButton button = (JButton) comp;
            button.setFont(new Font("Dialog", Font.BOLD, buttonSize));
        } else if (comp instanceof JTextField) {
            JTextField textField = (JTextField) comp;
            textField.setFont(new Font("Dialog", Font.PLAIN, labelSize));
        } else if (comp instanceof JComboBox) {
            JComboBox<?> comboBox = (JComboBox<?>) comp;
            comboBox.setFont(new Font("Dialog", Font.PLAIN, labelSize));
        } else if (comp instanceof Container) {
            Container container = (Container) comp;
            for (Component child : container.getComponents()) {
                updateComponentFonts(child, titleSize, subtitleSize, labelSize, buttonSize);
            }
        }
    }
    
    private void checkOpenCV() {
        try {
            Mat testMat = new Mat();
            openCVAvailable = true;
            System.out.println("OpenCV is available for camera capture");
        } catch (UnsatisfiedLinkError e) {
            openCVAvailable = false;
            btnCaptureImage.setEnabled(false);
            btnCaptureImage.setToolTipText("OpenCV not installed. Please install OpenCV to use camera capture.");
        } catch (Exception e) {
            openCVAvailable = false;
            btnCaptureImage.setEnabled(false);
            btnCaptureImage.setToolTipText("OpenCV not installed. Please install OpenCV to use camera capture.");
        }
    }
    
    private void initializeUI() {
        mainContent = new JPanel();
        mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
        mainContent.setBackground(COLOR_BG_LIGHT);
        mainContent.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        mainContent.add(createControlPanel());
        mainContent.add(Box.createRigidArea(new Dimension(0, 20)));
        
        pdfPreviewPanel = new JPanel(new BorderLayout());
        pdfPreviewPanel.setBackground(COLOR_WHITE);
        pdfPreviewPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(224, 224, 224), 1),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        pdfPreviewPanel.setPreferredSize(new Dimension(850, 550));
        
        JLabel previewLabel = new JLabel("Certificate Preview", SwingConstants.CENTER);
        previewLabel.setFont(new Font("Dialog", Font.BOLD, 16));
        previewLabel.setForeground(COLOR_GRAY);
        previewLabel.setBorder(BorderFactory.createEmptyBorder(50, 0, 50, 0));
        pdfPreviewPanel.add(previewLabel, BorderLayout.CENTER);
        
        mainContent.add(pdfPreviewPanel);
        mainContent.add(Box.createVerticalGlue());
        
        mainScrollPane = new JScrollPane(mainContent);
        mainScrollPane.setBorder(null);
        mainScrollPane.setBackground(COLOR_BG_LIGHT);
        mainScrollPane.getViewport().setBackground(COLOR_BG_LIGHT);
        mainScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        mainScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        mainScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        add(mainScrollPane, BorderLayout.CENTER);
    }
    
    private JPanel createControlPanel() {
        controlPanel = new JPanel(new BorderLayout(15, 15));
        controlPanel.setBackground(COLOR_WHITE);
        controlPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(224, 224, 224), 1),
            new EmptyBorder(20, 25, 20, 25)
        ));
        
        // Header Section
        controlPanel.add(createHeaderPanel(), BorderLayout.NORTH);
        
        // Certificate Type Selection
        controlPanel.add(createCertificateTypePanel(), BorderLayout.CENTER);
        
        // Form Panel
        controlPanel.add(createFormPanel(), BorderLayout.SOUTH);
        
        return controlPanel;
    }
    
    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new BorderLayout(10, 5));
        headerPanel.setOpaque(false);
        
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);
        
        JLabel title = new JLabel("🏛️ Barangay Certificate Generator");
        title.setFont(new Font("Dialog", Font.BOLD, 20));
        title.setForeground(COLOR_DARK);
        
        JLabel subtitle = new JLabel("Generate Official Barangay Certificates - Enter Required Information");
        subtitle.setFont(new Font("Dialog", Font.PLAIN, 13));
        subtitle.setForeground(COLOR_GRAY);
        
        titlePanel.add(title);
        titlePanel.add(Box.createRigidArea(new Dimension(0, 3)));
        titlePanel.add(subtitle);
        
        // Action Buttons
        JPanel actionButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionButtonPanel.setOpaque(false);
        
        btnClear = createStyledButton("🗑️ Clear", COLOR_WARNING, COLOR_WHITE);
        btnClear.addActionListener(e -> clearForm());
        
        btnGenerate = createStyledButton("📄 Generate", COLOR_PRIMARY, COLOR_WHITE);
        btnGenerate.addActionListener(e -> generateCertificate());
        
        btnPrint = createStyledButton("🖨️ Print", COLOR_SUCCESS, COLOR_WHITE);
        btnPrint.addActionListener(e -> printCertificate());
        btnPrint.setEnabled(false);
        
        btnSave = createStyledButton("💾 Save", new Color(156, 39, 176), COLOR_WHITE);
        btnSave.addActionListener(e -> saveAsPDF());
        btnSave.setEnabled(false);
        
        actionButtonPanel.add(btnClear);
        actionButtonPanel.add(btnGenerate);
        actionButtonPanel.add(btnPrint);
        actionButtonPanel.add(btnSave);
        
        headerPanel.add(titlePanel, BorderLayout.WEST);
        headerPanel.add(actionButtonPanel, BorderLayout.EAST);
        
        return headerPanel;
    }
    
    private JPanel createCertificateTypePanel() {
        JPanel certTypePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        certTypePanel.setOpaque(false);
        certTypePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(224, 224, 224)), 
            "Select Certificate Type", 
            TitledBorder.LEFT, 
            TitledBorder.TOP,
            new Font("Dialog", Font.BOLD, 12),
            COLOR_GRAY
        ));
        
        JButton btnBarangayClearance = createCertTypeButton("Barangay Clearance", COLOR_PRIMARY);
        JButton btnIndigency = createCertTypeButton("Certificate of Indigency", COLOR_INDIGENCY);
        JButton btnResidency = createCertTypeButton("Certificate of Residency", COLOR_RESIDENCY);
        JButton btnBusinessPermit = createCertTypeButton("Barangay Business Permit", COLOR_BUSINESS);
        
        // Certificate Type Button Actions
        btnBarangayClearance.addActionListener(e -> {
            currentCertificateType = CertificateType.BARANGAY_CLEARANCE;
            cardLayout.show(cardPanel, "CLEARANCE");
            lblDetails.setText("Address:");
            showStatusMessage("Switched to Barangay Clearance mode", COLOR_PRIMARY);
        });
        
        btnIndigency.addActionListener(e -> {
            currentCertificateType = CertificateType.INDIGENCY;
            cardLayout.show(cardPanel, "INDIGENCY");
            lblDetails.setText("Birthday:");
            showStatusMessage("Switched to Certificate of Indigency mode", COLOR_INDIGENCY);
        });
        
        btnResidency.addActionListener(e -> {
            currentCertificateType = CertificateType.RESIDENCY;
            cardLayout.show(cardPanel, "RESIDENCY");
            lblDetails.setText("Residency Details:");
            showStatusMessage("Switched to Certificate of Residency mode", COLOR_RESIDENCY);
        });
        
        btnBusinessPermit.addActionListener(e -> {
            currentCertificateType = CertificateType.BUSINESS_PERMIT;
            cardLayout.show(cardPanel, "BUSINESS");
            lblDetails.setText("Business Details:");
            showStatusMessage("Switched to Barangay Business Permit mode", COLOR_BUSINESS);
        });
        
        certTypePanel.add(btnBarangayClearance);
        certTypePanel.add(btnIndigency);
        certTypePanel.add(btnResidency);
        certTypePanel.add(btnBusinessPermit);
        
        return certTypePanel;
    }
    
    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        int row = 0;
        int labelWidth = 100;
        
        // ==================== ROW 0: Full Name ====================
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.12;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;
        JLabel lblName = new JLabel("Full Name:");
        lblName.setFont(new Font("Dialog", Font.BOLD, 13));
        lblName.setPreferredSize(new Dimension(labelWidth, 30));
        formPanel.add(lblName, gbc);
        
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 0.88;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        txtFullName = new JTextField();
        txtFullName.setFont(new Font("Dialog", Font.PLAIN, 13));
        txtFullName.setPreferredSize(new Dimension(400, 35));
        txtFullName.setToolTipText("Enter the complete name");
        formPanel.add(txtFullName, gbc);
        row++;
        
        // ==================== ROW 1: Details (Dynamic) ====================
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.12;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;
        lblDetails = new JLabel("Address:");
        lblDetails.setFont(new Font("Dialog", Font.BOLD, 13));
        lblDetails.setPreferredSize(new Dimension(labelWidth, 30));
        formPanel.add(lblDetails, gbc);
        
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 0.88;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        cardPanel.setOpaque(false);
        
        // Initialize certificate panels
        clearancePanel = new BarangayClearancePanel();
        indigencyPanel = new IndigencyPanel();
        residencyPanel = new ResidencyPanel();
        businessPanel = new BusinessPermitPanel();
        
        // Setup proprietor sync for business panel
        businessPanel.setupProprietorSync(txtFullName);
        
        cardPanel.add(clearancePanel, "CLEARANCE");
        cardPanel.add(indigencyPanel, "INDIGENCY");
        cardPanel.add(residencyPanel, "RESIDENCY");
        cardPanel.add(businessPanel, "BUSINESS");
        
        formPanel.add(cardPanel, gbc);
        row++;
        
        // ==================== ROW 2: Purpose ====================
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.12;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;
        JLabel lblPurpose = new JLabel("Purpose:");
        lblPurpose.setFont(new Font("Dialog", Font.BOLD, 13));
        lblPurpose.setPreferredSize(new Dimension(labelWidth, 30));
        lblPurpose.setName("lblPurpose");
        formPanel.add(lblPurpose, gbc);
        
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 0.88;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        txtPurpose = new JTextField();
        txtPurpose.setFont(new Font("Dialog", Font.PLAIN, 13));
        txtPurpose.setPreferredSize(new Dimension(400, 35));
        txtPurpose.setText("For legal purposes and transactions");
        txtPurpose.setToolTipText("Enter the purpose of the certificate");
        txtPurpose.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (txtPurpose.getText().equals("For legal purposes and transactions")) {
                    txtPurpose.setText("");
                }
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (txtPurpose.getText().trim().isEmpty()) {
                    txtPurpose.setText("For legal purposes and transactions");
                }
            }
        });
        formPanel.add(txtPurpose, gbc);
        row++;
        
        // ==================== ROW 3: Issue Date ====================
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.12;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;
        JLabel lblDate = new JLabel("Issue Date:");
        lblDate.setFont(new Font("Dialog", Font.BOLD, 13));
        lblDate.setPreferredSize(new Dimension(labelWidth, 30));
        formPanel.add(lblDate, gbc);
        
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 0.88;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        JPanel datePanel = createDatePanel();
        formPanel.add(datePanel, gbc);
        row++;
        
        // ==================== ROW 4: Picture ====================
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.12;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        JLabel lblPicture = new JLabel("Picture:");
        lblPicture.setFont(new Font("Dialog", Font.BOLD, 13));
        lblPicture.setPreferredSize(new Dimension(labelWidth, 30));
        formPanel.add(lblPicture, gbc);
        
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 0.88;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.WEST;
        JPanel picturePanel = createPicturePanel();
        formPanel.add(picturePanel, gbc);
        
        return formPanel;
    }
    
    private JPanel createDatePanel() {
        JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        datePanel.setOpaque(false);
        
        JLabel lblDay = new JLabel("Day:");
        lblDay.setFont(new Font("Dialog", Font.BOLD, 12));
        datePanel.add(lblDay);
        
        txtDay = new JTextField(3);
        txtDay.setFont(new Font("Dialog", Font.BOLD, 14));
        txtDay.setForeground(COLOR_PRIMARY);
        txtDay.setPreferredSize(new Dimension(55, 35));
        txtDay.setText(String.valueOf(new Date().getDate()));
        datePanel.add(txtDay);
        
        JLabel lblMonth = new JLabel("Month:");
        lblMonth.setFont(new Font("Dialog", Font.BOLD, 12));
        datePanel.add(lblMonth);
        
        cmbMonth = new JComboBox<>(months);
        cmbMonth.setFont(new Font("Dialog", Font.BOLD, 13));
        cmbMonth.setForeground(COLOR_PRIMARY);
        cmbMonth.setPreferredSize(new Dimension(140, 35));
        cmbMonth.setSelectedIndex(new Date().getMonth());
        datePanel.add(cmbMonth);
        
        JLabel lblYear = new JLabel("Year:");
        lblYear.setFont(new Font("Dialog", Font.BOLD, 12));
        datePanel.add(lblYear);
        
        txtYear = new JTextField(5);
        txtYear.setFont(new Font("Dialog", Font.BOLD, 14));
        txtYear.setForeground(COLOR_PRIMARY);
        txtYear.setPreferredSize(new Dimension(80, 35));
        txtYear.setText(String.valueOf(new Date().getYear() + 1900));
        datePanel.add(txtYear);
        
        return datePanel;
    }
    
    private JPanel createPicturePanel() {
        JPanel picturePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        picturePanel.setOpaque(false);
        
        btnUploadImage = createSmallStyledButton("📁 Upload", COLOR_PRIMARY, COLOR_WHITE);
        btnUploadImage.addActionListener(e -> uploadImage());
        btnUploadImage.setToolTipText("Upload an image from your computer");
        
        btnCaptureImage = createSmallStyledButton("📷 Camera", COLOR_SUCCESS, COLOR_WHITE);
        btnCaptureImage.addActionListener(e -> openCamera());
        btnCaptureImage.setToolTipText("Capture a photo using your webcam");
        
        picturePanel.add(btnUploadImage);
        picturePanel.add(btnCaptureImage);
        
        lblImagePreview = new JLabel("No image selected");
        lblImagePreview.setFont(new Font("Dialog", Font.ITALIC, 11));
        lblImagePreview.setForeground(COLOR_GRAY);
        lblImagePreview.setBorder(BorderFactory.createLineBorder(new Color(224, 224, 224), 1));
        lblImagePreview.setPreferredSize(new Dimension(100, 100));
        lblImagePreview.setHorizontalAlignment(SwingConstants.CENTER);
        picturePanel.add(lblImagePreview);
        
        return picturePanel;
    }
    
    private JButton createCertTypeButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Dialog", Font.BOLD, 12));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(color.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(color);
            }
        });
        return button;
    }
    
    private void showStatusMessage(String message, Color color) {
        JOptionPane optionPane = new JOptionPane(message, JOptionPane.INFORMATION_MESSAGE);
        JDialog dialog = optionPane.createDialog("Certificate Type Changed");
        dialog.setAlwaysOnTop(true);
        dialog.setVisible(true);
    }
    
    private JButton createSmallStyledButton(String text, Color bgColor, Color fgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Dialog", Font.BOLD, 11));
        button.setBackground(bgColor);
        button.setForeground(fgColor);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) { button.setBackground(bgColor.darker()); }
            public void mouseExited(java.awt.event.MouseEvent evt) { button.setBackground(bgColor); }
        });
        return button;
    }
    
    private JButton createStyledButton(String text, Color bgColor, Color fgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Dialog", Font.BOLD, 12));
        button.setBackground(bgColor);
        button.setForeground(fgColor);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) { button.setBackground(bgColor.darker()); }
            public void mouseExited(java.awt.event.MouseEvent evt) { button.setBackground(bgColor); }
        });
        return button;
    }
    
    // ==================== DATA ACCESS METHODS ====================
    
    private String getFullName() {
        return txtFullName.getText().trim();
    }
    
    private String getPurpose() {
        String purpose = txtPurpose.getText().trim();
        if (purpose.isEmpty() || purpose.equals("For legal purposes and transactions")) {
            return "For legal purposes and transactions";
        }
        return purpose;
    }
    
    private String getDay() {
        return txtDay.getText().trim();
    }
    
    private String getMonth() {
        return (String) cmbMonth.getSelectedItem();
    }
    
    private String getYear() {
        return txtYear.getText().trim();
    }
    
    private String getMonthYear() {
        return getMonth() + " " + getYear();
    }
    
    // ==================== CLEAR FORM ====================
    
    private void clearForm() {
        txtFullName.setText("");
        clearancePanel.clearFields();
        indigencyPanel.clearFields();
        residencyPanel.clearFields();
        businessPanel.clearFields();
        
        txtPurpose.setText("For legal purposes and transactions");
        txtPurpose.setEnabled(true);
        txtPurpose.setEditable(true);
        txtPurpose.setVisible(true);
        
        txtDay.setText(String.valueOf(new Date().getDate()));
        cmbMonth.setSelectedIndex(new Date().getMonth());
        txtYear.setText(String.valueOf(new Date().getYear() + 1900));
        
        btnPrint.setEnabled(false);
        btnSave.setEnabled(false);
        
        currentPicture = defaultPicture;
        lblImagePreview.setIcon(null);
        lblImagePreview.setText("No image selected");
        
        pdfPreviewPanel.removeAll();
        JLabel previewLabel = new JLabel("Certificate Preview", SwingConstants.CENTER);
        previewLabel.setFont(new Font("Dialog", Font.BOLD, 16));
        previewLabel.setForeground(COLOR_GRAY);
        previewLabel.setBorder(BorderFactory.createEmptyBorder(50, 0, 50, 0));
        pdfPreviewPanel.add(previewLabel, BorderLayout.CENTER);
        pdfPreviewPanel.revalidate();
        pdfPreviewPanel.repaint();
        
        SwingUtilities.invokeLater(() -> mainScrollPane.getVerticalScrollBar().setValue(0));
        JOptionPane.showMessageDialog(this, "Form cleared successfully!", "Form Cleared", JOptionPane.INFORMATION_MESSAGE);
    }
    
    // ==================== VALIDATION ====================
    
    private boolean validateForm() {
        if (getFullName().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter the Full Name.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            txtFullName.requestFocus();
            return false;
        }
        
        switch (currentCertificateType) {
            case BARANGAY_CLEARANCE:
                if (clearancePanel.getAddress().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Address.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                break;
                
            case INDIGENCY:
                if (indigencyPanel.getBirthday().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Birthday.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (getPurpose().isEmpty() || getPurpose().equals("For legal purposes and transactions")) {
                    JOptionPane.showMessageDialog(this, "Please enter the Purpose for Indigency certificate.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    txtPurpose.requestFocus();
                    return false;
                }
                break;
                
            case RESIDENCY:
                if (residencyPanel.getAge().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Age.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (residencyPanel.getHouseNumber().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the House/Street Number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (residencyPanel.getStreet().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Street Name.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                try {
                    int age = residencyPanel.getAgeValue();
                    if (age < 0 || age > 150) {
                        JOptionPane.showMessageDialog(this, "Please enter a valid age (0-150).", "Validation Error", JOptionPane.WARNING_MESSAGE);
                        return false;
                    }
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid number for Age.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                break;
                
            case BUSINESS_PERMIT:
                if (businessPanel.getBusinessName().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Business Name.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (businessPanel.getProprietor().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Proprietor name.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (businessPanel.getPermitNumber().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Permit Number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (businessPanel.getBusinessAddress().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Business Address.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (businessPanel.getBusinessLocation().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Business Location.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (businessPanel.getStatus().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Status.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (businessPanel.getValidUntil().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Valid Until date.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                if (businessPanel.getAmountPaid().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter the Amount Paid.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
                break;
        }
        
        String day = getDay();
        String year = getYear();
        if (day.isEmpty() || year.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter valid Day and Year.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        
        try {
            int dayInt = Integer.parseInt(day);
            int yearInt = Integer.parseInt(year);
            if (dayInt < 1 || dayInt > 31) throw new NumberFormatException();
            if (yearInt < 2000 || yearInt > 2100) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter valid numbers for Day and Year.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        
        return true;
    }
    
    // ==================== GENERATE CERTIFICATE ====================
    
    private void generateCertificate() {
        if (!validateForm()) return;
        
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                switch (currentCertificateType) {
                    case BARANGAY_CLEARANCE:
                        generateBarangayClearance();
                        break;
                    case INDIGENCY:
                        generateIndigency();
                        break;
                    case RESIDENCY:
                        generateResidency();
                        break;
                    case BUSINESS_PERMIT:
                        generateBusinessPermit();
                        break;
                }
                return null;
            }
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                btnPrint.setEnabled(true);
                btnSave.setEnabled(true);
            }
        };
        worker.execute();
    }
    
    private void generateBarangayClearance() throws Exception {
        String templatePath = "/resources/BarangayClearance_2025.pdf";
        InputStream inputStream = getClass().getResourceAsStream(templatePath);
        if (inputStream == null) {
            throw new Exception("Barangay Clearance template not found!");
        }
        
        document = PDDocument.load(inputStream);
        inputStream.close();
        
        replaceTextOnPage(document, 0, getFullName(), 345, 473, 190, 18);
        replaceTextOnPage(document, 0, clearancePanel.getAddress(), 230, 444, 210, 18);
        replaceTextOnPage(document, 0, getDay(), 310, 245, 30, 14);
        replaceTextOnPage(document, 0, getMonthYear(), 415, 245, 120, 14);
        replaceTextOnPage(document, 0, getPurpose(), 303, 286, 170, 18);
        
        addPictureToDocument(document, 0);
        
        saveAndShowPDF("Barangay_Clearance_");
    }
    
    private void generateIndigency() throws Exception {
        String templatePath = "/resources/BarangayIndigency.pdf";
        InputStream inputStream = getClass().getResourceAsStream(templatePath);
        if (inputStream == null) {
            throw new Exception("Indigency template not found!");
        }
        
        document = PDDocument.load(inputStream);
        inputStream.close();
        
        replaceTextOnPage(document, 0, getFullName(), 345, 473, 200, 18);
        replaceTextOnPage(document, 0, indigencyPanel.getBirthday(), 342, 445, 100, 18);
        replaceTextOnPage(document, 0, getPurpose(), 302, 287, 175, 18);
        replaceTextOnPage(document, 0, getDay(), 320, 245, 30, 14);
        replaceTextOnPage(document, 0, getMonthYear(), 410, 245, 120, 14);
        
        addPictureToDocument(document, 0);
        
        saveAndShowPDF("Indigency_");
    }
    
    private void generateResidency() throws Exception {
        String templatePath = "/resources/BarangayResidency.pdf";
        InputStream inputStream = getClass().getResourceAsStream(templatePath);
        if (inputStream == null) {
            throw new Exception("Residency template not found!");
        }
        
        document = PDDocument.load(inputStream);
        inputStream.close();
        
        String fullAddress = residencyPanel.getFullAddress();
        String ageWithSuffix = residencyPanel.getAgeValue() + " Years Old";
        
        replaceTextOnPage(document, 0, getFullName(), 350, 475, 190, 18);
        replaceTextOnPage(document, 0, fullAddress, 440, 444, 100, 18);
        replaceTextOnPage(document, 0, ageWithSuffix, 207, 444, 70, 18);
        replaceTextOnPage(document, 0, getDay(), 330, 300, 30, 14);
        replaceTextOnPage(document, 0, getMonthYear(), 420, 300, 120, 14);
        
        addPictureToDocument(document, 0);
        
        saveAndShowPDF("Residency_");
    }
    
    private void generateBusinessPermit() throws Exception {
        String templatePath = "/resources/BarangayBusinessPermit.pdf";
        InputStream inputStream = getClass().getResourceAsStream(templatePath);
        if (inputStream == null) {
            throw new Exception("Business Permit template not found!");
        }
        
        document = PDDocument.load(inputStream);
        inputStream.close();
        
        replaceTextOnPage(document, 0, getFullName(), 87, 115, 180, 16);
        replaceTextOnPage(document, 0, businessPanel.getBusinessName(), 280, 515, 220, 16);
        replaceTextOnPage(document, 0, businessPanel.getProprietor(), 280, 485, 220, 16);
        replaceTextOnPage(document, 0, businessPanel.getPermitNumber(), 280, 455, 220, 16);
        replaceTextOnPage(document, 0, businessPanel.getBusinessAddress(), 280, 428, 220, 16);
        replaceTextOnPage(document, 0, businessPanel.getBusinessLocation(), 280, 400, 220, 16);
        replaceTextOnPage(document, 0, businessPanel.getStatus(), 280, 370, 220, 16);
        replaceTextOnPage(document, 0, businessPanel.getValidUntil(), 280, 345, 220, 16);
        replaceTextOnPage(document, 0, businessPanel.getAmountPaid(), 280, 315, 220, 16);
        replaceTextOnPage(document, 0, getDay(), 120, 187, 30, 14);
        replaceTextOnPage(document, 0, getMonthYear(), 175, 187, 80, 14);
        
        saveAndShowPDF("Business_Permit_");
    }
    
    private void addPictureToDocument(PDDocument document, int pageIndex) throws Exception {
        byte[] pictureToUse = (currentPicture != null && currentPicture.length > 0) ? currentPicture : defaultPicture;
        if (pictureToUse != null && pictureToUse.length > 0) {
            addPictureToPDF(document, pageIndex, pictureToUse, 215, 55, 110, 110);
        }
    }
    
    private void saveAndShowPDF(String prefix) throws Exception {
        generatedPDF = File.createTempFile(prefix, ".pdf");
        document.save(generatedPDF);
        showPDFInPanel(generatedPDF.getAbsolutePath());
        document.close();
        JOptionPane.showMessageDialog(this, "Certificate generated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
    }
    
    // ==================== PDF HELPER METHODS ====================
    
    private void replaceTextOnPage(
            PDDocument document,
            int pageIndex,
            String replacementText,
            float x,
            float y,
            float width,
            float height) throws IOException {

        if (replacementText == null || replacementText.trim().isEmpty()) {
            return;
        }

        PDPage page = document.getPage(pageIndex);

        try (PDPageContentStream contentStream = new PDPageContentStream(
                document,
                page,
                PDPageContentStream.AppendMode.APPEND,
                true,
                true)) {

            // Create resources if they don't exist
            PDResources resources = page.getResources();
            if (resources == null) {
                resources = new PDResources();
                page.setResources(resources);
            }

            // 60% opaque white background
//            PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
//            gs.setNonStrokingAlphaConstant(0.6f);
//
//            contentStream.saveGraphicsState();
//            contentStream.setGraphicsStateParameters(gs);
//
//            contentStream.setNonStrokingColor(Color.WHITE);
//            contentStream.addRect(x, y, width, height);
//            contentStream.fill();
//
//            contentStream.restoreGraphicsState();

            // Write replacement text
            float fontSize = 11f;

            contentStream.beginText();
            contentStream.setFont(PDType1Font.TIMES_BOLD, fontSize);
            contentStream.setNonStrokingColor(Color.BLACK);

            // Position text
            contentStream.newLineAtOffset(
                    x + 4,
                    y + (height - fontSize) / 2 + 2);

            contentStream.showText(replacementText);
            contentStream.endText();
        }
    }
    
    private void addPictureToPDF(PDDocument document, int pageIndex, byte[] imageBytes,
            float x, float y, float width, float height) throws Exception {
        PDPage page = document.getPage(pageIndex);
        BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(imageBytes));
        float imageWidth = img.getWidth();
        float imageHeight = img.getHeight();
        float boxWidth = width;
        float boxHeight = height;
        float scale = Math.min(boxWidth / imageWidth, boxHeight / imageHeight);
        float displayWidth = imageWidth * scale;
        float displayHeight = imageHeight * scale;
        float displayX = x + (boxWidth - displayWidth) / 2;
        float displayY = y + (boxHeight - displayHeight) / 2;
        
        PDPageContentStream contentStream = new PDPageContentStream(document, page, 
            PDPageContentStream.AppendMode.APPEND, true, true);
        PDImageXObject pdImage = PDImageXObject.createFromByteArray(document, imageBytes, "certificate-image");
        contentStream.drawImage(pdImage, displayX, displayY, displayWidth, displayHeight);
        contentStream.close();
    }
    
    private byte[] compressImageToHD(byte[] imageBytes, int maxDimension, float quality) throws Exception {
        BufferedImage original = ImageIO.read(new java.io.ByteArrayInputStream(imageBytes));
        int width = original.getWidth();
        int height = original.getHeight();
        if (width > maxDimension || height > maxDimension) {
            double scale = Math.min((double) maxDimension / width, (double) maxDimension / height);
            width = (int) (width * scale);
            height = (int) (height * scale);
        }
        BufferedImage scaledImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = scaledImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.drawImage(original, 0, 0, width, height, null);
        g2d.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        javax.imageio.ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        javax.imageio.ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);
        javax.imageio.stream.ImageOutputStream ios = ImageIO.createImageOutputStream(baos);
        writer.setOutput(ios);
        writer.write(null, new javax.imageio.IIOImage(scaledImage, null, null), param);
        writer.dispose();
        ios.close();
        return baos.toByteArray();
    }
    
    private void showPDFInPanel(String pdfFilePath) throws Exception {
        File pdfFile = new File(pdfFilePath);
        PDDocument doc = PDDocument.load(pdfFile);
        PDFRenderer pdfRenderer = new PDFRenderer(doc);
        
        int panelWidth = pdfPreviewPanel.getWidth();
        float renderScale = Math.max(0.8f, Math.min(1.5f, panelWidth / 600.0f));
        
        BufferedImage pdfImage = pdfRenderer.renderImage(0, renderScale);
        ImageIcon pdfIcon = new ImageIcon(pdfImage);
        JLabel pdfLabel = new JLabel(pdfIcon);
        pdfLabel.setBackground(COLOR_WHITE);
        
        JScrollPane newScrollPane = new JScrollPane(pdfLabel);
        newScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        newScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        newScrollPane.setBorder(null);
        
        pdfPreviewPanel.removeAll();
        pdfPreviewPanel.setLayout(new BorderLayout());
        pdfPreviewPanel.add(newScrollPane, BorderLayout.CENTER);
        pdfPreviewPanel.revalidate();
        pdfPreviewPanel.repaint();
        doc.close();
    }
    
    // ==================== IMAGE METHODS ====================
    
    private void uploadImage() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Beneficiary Picture");
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png", "gif", "bmp");
        fileChooser.setFileFilter(filter);
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                File selectedFile = fileChooser.getSelectedFile();
                BufferedImage originalImage = ImageIO.read(selectedFile);
                int targetWidth, targetHeight;
                int maxWidth = 400, maxHeight = 400;
                if (originalImage.getWidth() <= maxWidth && originalImage.getHeight() <= maxHeight) {
                    targetWidth = originalImage.getWidth();
                    targetHeight = originalImage.getHeight();
                } else {
                    double scale = Math.min((double) maxWidth / originalImage.getWidth(), (double) maxHeight / originalImage.getHeight());
                    targetWidth = (int) (originalImage.getWidth() * scale);
                    targetHeight = (int) (originalImage.getHeight() * scale);
                }
                BufferedImage resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
                Graphics2D g2d = resizedImage.createGraphics();
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2d.drawImage(originalImage, 0, 0, targetWidth, targetHeight, null);
                g2d.dispose();
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(resizedImage, "jpg", baos);
                currentPicture = compressImageToHD(baos.toByteArray(), 400, 0.95f);
                ImageIcon previewIcon = new ImageIcon(resizedImage.getScaledInstance(100, 100, Image.SCALE_SMOOTH));
                lblImagePreview.setIcon(previewIcon);
                lblImagePreview.setText("");
                JOptionPane.showMessageDialog(this, "Image uploaded successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error uploading image: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void loadDefaultPicture() {
        try {
            InputStream is = getClass().getResourceAsStream("/resources/paste.png");
            if (is != null) {
                defaultPicture = is.readAllBytes();
                currentPicture = defaultPicture;
                is.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    // ==================== CAMERA METHODS ====================
    
    private void openCamera() {
        if (!openCVAvailable) {
            JOptionPane.showMessageDialog(this, 
                "Camera functionality is not available.\n\nPlease install OpenCV to use camera capture.",
                "OpenCV Not Found", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        cameraDialog = new JDialog();
        cameraDialog.setTitle("Camera Capture");
        cameraDialog.setSize(800, 650);
        cameraDialog.setModal(true);
        cameraDialog.setLocationRelativeTo(this);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(COLOR_WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        cameraPreviewLabel = new JLabel();
        cameraPreviewLabel.setPreferredSize(new Dimension(640, 480));
        cameraPreviewLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        cameraPreviewLabel.setHorizontalAlignment(SwingConstants.CENTER);
        cameraPreviewLabel.setText("Initializing camera...");
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton btnCapture = new JButton("📸 Capture Photo");
        btnCapture.setFont(new Font("Dialog", Font.BOLD, 14));
        btnCapture.setBackground(COLOR_SUCCESS);
        btnCapture.setForeground(Color.WHITE);
        btnCapture.setFocusPainted(false);
        
        JButton btnClose = new JButton("❌ Close");
        btnClose.setFont(new Font("Dialog", Font.BOLD, 14));
        btnClose.setBackground(COLOR_WARNING);
        btnClose.setForeground(Color.WHITE);
        btnClose.setFocusPainted(false);
        
        buttonPanel.add(btnCapture);
        buttonPanel.add(btnClose);
        
        mainPanel.add(cameraPreviewLabel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        cameraDialog.add(mainPanel);
        
        startCamera();
        
        btnCapture.addActionListener(e -> capturePhoto());
        btnClose.addActionListener(e -> {
            stopCamera();
            cameraDialog.dispose();
        });
        
        cameraDialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                stopCamera();
            }
        });
        
        cameraDialog.setVisible(true);
    }
    
    private void startCamera() {
        try {
            camera = new VideoCapture(0);
            if (!camera.isOpened()) {
                cameraPreviewLabel.setText("Cannot open camera!");
                return;
            }
            cameraRunning = true;
            cameraThread = new Thread(() -> {
                Mat frame = new Mat();
                while (cameraRunning && camera.isOpened()) {
                    if (camera.read(frame)) {
                        BufferedImage image = matToBufferedImage(frame);
                        if (image != null) {
                            Image scaledImage = image.getScaledInstance(640, 480, Image.SCALE_FAST);
                            ImageIcon icon = new ImageIcon(scaledImage);
                            SwingUtilities.invokeLater(() -> cameraPreviewLabel.setIcon(icon));
                        }
                    }
                    try { Thread.sleep(33); } catch (InterruptedException e) { break; }
                }
            });
            cameraThread.start();
        } catch (Exception e) {
            cameraPreviewLabel.setText("Error starting camera: " + e.getMessage());
        }
    }
    
    private void stopCamera() {
        cameraRunning = false;
        if (cameraThread != null) cameraThread.interrupt();
        if (camera != null && camera.isOpened()) camera.release();
    }
    
    private void capturePhoto() {
        if (camera != null && camera.isOpened()) {
            Mat frame = new Mat();
            if (camera.read(frame)) {
                Mat resizedMat = new Mat();
                Size size = new Size(120, 120);
                Imgproc.resize(frame, resizedMat, size);
                MatOfByte mob = new MatOfByte();
                Imgcodecs.imencode(".jpg", resizedMat, mob);
                currentPicture = mob.toArray();
                BufferedImage previewImage = matToBufferedImage(frame);
                if (previewImage != null) {
                    ImageIcon previewIcon = new ImageIcon(previewImage.getScaledInstance(100, 100, Image.SCALE_SMOOTH));
                    lblImagePreview.setIcon(previewIcon);
                    lblImagePreview.setText("");
                }
                JOptionPane.showMessageDialog(cameraDialog, "Photo captured successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                stopCamera();
                cameraDialog.dispose();
            }
        }
    }
    
    private BufferedImage matToBufferedImage(Mat mat) {
        if (mat == null || mat.empty()) return null;
        MatOfByte mob = new MatOfByte();
        Imgcodecs.imencode(".jpg", mat, mob);
        try {
            return ImageIO.read(new java.io.ByteArrayInputStream(mob.toArray()));
        } catch (Exception e) {
            return null;
        }
    }
    
    // ==================== PRINT AND SAVE ====================
    
    private void saveAsPDF() {
        if (generatedPDF == null || !generatedPDF.exists()) {
            JOptionPane.showMessageDialog(this, 
                "No certificate generated to save.\nPlease generate a certificate first.",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String fileNamePrefix = "";
        switch (currentCertificateType) {
            case BARANGAY_CLEARANCE:
                fileNamePrefix = "Barangay_Clearance_";
                break;
            case INDIGENCY:
                fileNamePrefix = "Barangay_Indigency_";
                break;
            case RESIDENCY:
                fileNamePrefix = "Barangay_Residency_";
                break;
            case BUSINESS_PERMIT:
                fileNamePrefix = "Barangay_Business_Permit_";
                break;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Certificate as PDF");
        fileChooser.setSelectedFile(new File(fileNamePrefix + getFullName().replace(" ", "_") + ".pdf"));
        FileNameExtensionFilter filter = new FileNameExtensionFilter("PDF Files", "pdf");
        fileChooser.setFileFilter(filter);
        
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                File saveFile = fileChooser.getSelectedFile();
                if (!saveFile.getName().toLowerCase().endsWith(".pdf")) {
                    saveFile = new File(saveFile.getAbsolutePath() + ".pdf");
                }
                java.nio.file.Files.copy(generatedPDF.toPath(), saveFile.toPath(), 
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                JOptionPane.showMessageDialog(this, 
                    "Certificate saved successfully!\n\nFile: " + saveFile.getName(),
                    "Save Successful", JOptionPane.INFORMATION_MESSAGE);
                Desktop.getDesktop().open(saveFile);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error saving PDF: " + e.getMessage(), "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void printCertificate() {
        if (generatedPDF == null || !generatedPDF.exists()) {
            JOptionPane.showMessageDialog(this, "No certificate generated to print.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            PDDocument printDoc = PDDocument.load(generatedPDF);
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setPageable(new PDFPageable(printDoc));
            if (job.printDialog()) {
                job.print();
                JOptionPane.showMessageDialog(this, "Certificate sent to printer successfully!", "Print Success", JOptionPane.INFORMATION_MESSAGE);
            }
            printDoc.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error printing certificate: " + e.getMessage(), "Print Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}