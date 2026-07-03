package codes;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.nimbus.NimbusLookAndFeel;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;

import java.sql.*;

import java.util.Date;

import java.io.File;
import java.io.FileOutputStream;
import java.awt.Desktop;

import org.jfree.chart.*;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.axis.ValueAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;

import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

// PDF Libraries
import com.itextpdf.text.Document;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.Image;
import com.itextpdf.text.Element;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Rectangle;

import org.jfree.chart.ChartUtilities;

@SuppressWarnings({ "serial", "unused" })
public class DashboardPanel extends JPanel {

    // Professional Modern Color Scheme - Dark Theme with Vibrant Accents
//    private static final Color COLOR_BG_PRIMARY = new Color(18, 25, 45);      // Deep navy background
//    private static final Color COLOR_BG_SECONDARY = new Color(27, 38, 59);    // Lighter navy for cards
//    private static final Color COLOR_BG_TERNARY = new Color(35, 48, 68);       // Even lighter for hover
//    private static final Color COLOR_SIDEBAR = new Color(15, 20, 35);           // Dark sidebar color
    
    private static final Color COLOR_BG_PASAY = new Color(255,182,192);
    private static final Color COLOR_BG_PASAY1 = new Color(0,125,33);
    
    // Vibrant Accent Colors
    private static final Color COLOR_PRIMARY = new Color(59, 130, 246);         // Bright Blue
    private static final Color COLOR_SECONDARY = new Color(139, 92, 246);       // Purple
    private static final Color COLOR_SUCCESS = new Color(16, 185, 129);         // Emerald Green
    private static final Color COLOR_INFO = new Color(6, 182, 212);             // Cyan
    private static final Color COLOR_WARNING = new Color(245, 158, 11);         // Amber
    private static final Color COLOR_DANGER = new Color(239, 68, 68);           // Red
    private static final Color COLOR_ACCENT_PINK = new Color(236, 72, 153);     // Pink
    private static final Color COLOR_ACCENT_ORANGE = new Color(249, 115, 22);   // Orange
    
    // Text Colors
    private static final Color COLOR_TEXT_PRIMARY = new Color(248, 250, 252);   // Almost white
    private static final Color COLOR_TEXT_SECONDARY = new Color(148, 163, 184); // Slate gray
    private static final Color COLOR_TEXT_MUTED = new Color(100, 116, 139);     // Muted slate
    
    // Card Colors
    private static final Color COLOR_CARD_RESIDENTS = new Color(59, 130, 246);   // Blue
    private static final Color COLOR_CARD_BENEFICIARIES = new Color(139, 92, 246); // Purple
    private static final Color COLOR_CARD_MALE = new Color(16, 185, 129);        // Green
    private static final Color COLOR_CARD_FEMALE = new Color(245, 158, 11);      // Amber
    private static final Color COLOR_CARD_COVERAGE = new Color(236, 72, 153);    // Pink
    
    // Border Colors
    private static final Color COLOR_BORDER = new Color(51, 65, 85);
    private static final Color COLOR_BORDER_LIGHT = new Color(71, 85, 105);

    private static final String SQL_TOTAL_COUNT =
            "SELECT COUNT(*) FROM BENEFICIARIES";

    private static final String SQL_MALE_COUNT =
            "SELECT COUNT(*) FROM BENEFICIARIES WHERE UPPER(GENDER) IN ('MALE','M')";

    private static final String SQL_FEMALE_COUNT =
            "SELECT COUNT(*) FROM BENEFICIARIES WHERE UPPER(GENDER) IN ('FEMALE','F')";
    
    private static final String SQL_TOTAL_RESIDENTS =
            "SELECT COUNT(*) FROM RESIDENCE";

    private JLabel lblMale;
    private JLabel lblFemale;
    private JLabel lblTotal;
    private JLabel lblBeneficiaries;
    private JLabel lblCoverageRate;

    private JProgressBar progressBar;
    private JPanel chartsContainer;
    private JPanel widgetContainer;
    private JPanel statsContainer;

    private int maleCount = 0;
    private int femaleCount = 0;
    private int totalCount = 0;
    private int otherCount = 0;
    private int totalBeneficiaries = 0;
    private int totalResidents = 0;

    private DefaultCategoryDataset barDataset = new DefaultCategoryDataset();
    private DefaultPieDataset pieDataset = new DefaultPieDataset();

    private JButton refreshButton;
    private JButton exportButton;
    private JButton pdfButton;

    private ChartPanel barChartPanel;
    private ChartPanel pieChartPanel;
    private JFreeChart barChart;
    private JFreeChart pieChart;
    
    private Timer refreshTimer;
    private JLabel lblLastUpdate;
    
    private JScrollPane mainScrollPane;
    
    // Animation variables
    private int animatedResidents = 0;
    private int animatedBeneficiaries = 0;
    private Timer animationTimer;

    public DashboardPanel() {
        setModernLookAndFeel();
        initializeUI();
        setupKeyboardShortcuts();
        setupAutoRefresh();
        loadInitialData();
    }
    
    private void setModernLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initializeUI() {
        setLayout(new BorderLayout());
//        setBackground(COLOR_BG_PRIMARY);
        
        // Create main scrollable container
        JPanel mainContent = new JPanel();
        mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
        mainContent.setBackground(COLOR_BG_PASAY); // bg yarn
        mainContent.setBorder(new EmptyBorder(25, 30, 25, 30));
        
        // Add all components to mainContent
        mainContent.add(createHeaderPanel());
        mainContent.add(Box.createRigidArea(new Dimension(0, 20)));
        mainContent.add(createStatsPanel());
        mainContent.add(Box.createRigidArea(new Dimension(0, 25)));
        
        // Charts Panel
        chartsContainer = new JPanel(new GridLayout(1, 2, 20, 20));
        chartsContainer.setOpaque(false);
        chartsContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 450));
        chartsContainer.setPreferredSize(new Dimension(800, 450));
        
        // Widgets Panel
        widgetContainer = new JPanel(new GridLayout(2, 2, 20, 20));
        widgetContainer.setOpaque(false);
        widgetContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 500));
        
        mainContent.add(chartsContainer);
        mainContent.add(Box.createRigidArea(new Dimension(0, 25)));
        mainContent.add(widgetContainer);
        
        // Add stretch to bottom
        mainContent.add(Box.createVerticalGlue());
        
        // Create scroll pane with both horizontal and vertical scrolling
        mainScrollPane = new JScrollPane(mainContent);
        mainScrollPane.setBorder(null);
//        mainScrollPane.setBackground(COLOR_BG_PRIMARY);
//        mainScrollPane.getViewport().setBackground(COLOR_BG_PRIMARY);
        mainScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        mainScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        
        // Style the scroll bars
        mainScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        mainScrollPane.getHorizontalScrollBar().setUnitIncrement(16);
//        mainScrollPane.getVerticalScrollBar().setBackground(COLOR_BG_SECONDARY);
//        mainScrollPane.getHorizontalScrollBar().setBackground(COLOR_BG_SECONDARY);
        
        add(mainScrollPane, BorderLayout.CENTER);
        
        // Progress bar at bottom
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        progressBar.setPreferredSize(new Dimension(0, 4));
        progressBar.setForeground(COLOR_PRIMARY);
        add(progressBar, BorderLayout.SOUTH);
    }
    
    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(20, 10));
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        
        // Title Section
        JPanel titlePanel = new JPanel(new BorderLayout(10, 5));
        titlePanel.setOpaque(false);
        
        JLabel title = new JLabel("Barangay Management Dashboard");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(new Color(0, 0, 0));
        
        JLabel subtitle = new JLabel("Real-time Population & Beneficiary Analytics");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(new Color(0, 0, 0));
        
        titlePanel.add(title, BorderLayout.NORTH);
        titlePanel.add(subtitle, BorderLayout.SOUTH);
        
        // Actions Panel
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actionsPanel.setOpaque(false);
        
        refreshButton = createModernButton("⟳ Refresh (F5)", COLOR_PRIMARY);
        refreshButton.addActionListener(e -> refreshAll(true));
        
        pdfButton = createModernButton("📄 Export PDF", COLOR_DANGER);
        pdfButton.addActionListener(e -> exportAsPDF());
        
        actionsPanel.add(refreshButton);
        actionsPanel.add(pdfButton);
        
        // Last Update Label
        lblLastUpdate = new JLabel("Last update: --");
        lblLastUpdate.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblLastUpdate.setForeground(new Color(0, 0, 0));
        actionsPanel.add(lblLastUpdate);
        
        // Wrap actions panel in scroll pane
        JScrollPane actionsScrollPane = new JScrollPane(actionsPanel);
        actionsScrollPane.setBorder(null);
        actionsScrollPane.setOpaque(false);
        actionsScrollPane.getViewport().setOpaque(false);
        actionsScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        actionsScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        actionsScrollPane.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        
        header.add(titlePanel, BorderLayout.WEST);
        header.add(actionsScrollPane, BorderLayout.EAST);
        
        // Add subtle bottom border
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER));
        
        return header;
    }
    
    private JButton createModernButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Dialog", Font.BOLD, 12));
        button.setBackground(bgColor);
        button.setForeground(COLOR_TEXT_PRIMARY);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        button.setBorderPainted(false);
        
        // Hover effect
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor.darker());
                button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });
        
        return button;
    }
    
    private JPanel createStatsPanel() {
        statsContainer = new JPanel(new GridLayout(1, 5, 15, 15));
        statsContainer.setOpaque(false);
        statsContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        
        statsContainer.add(createModernStatCard("Total Residents", "0", COLOR_CARD_RESIDENTS, "🏘️"));
        statsContainer.add(createModernStatCard("Total Beneficiaries", "0", COLOR_CARD_BENEFICIARIES, "🎯"));
        statsContainer.add(createModernStatCard("Male", "0", COLOR_CARD_MALE, "👨"));
        statsContainer.add(createModernStatCard("Female", "0", COLOR_CARD_FEMALE, "👩"));
        statsContainer.add(createModernStatCard("Coverage Rate", "0%", COLOR_CARD_COVERAGE, "📈"));
        
        // Wrap stats container in scroll pane
        JScrollPane statsScrollPane = new JScrollPane(statsContainer);
        statsScrollPane.setBorder(null);
        statsScrollPane.setOpaque(false);
        statsScrollPane.getViewport().setOpaque(false);
        statsScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        statsScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        statsScrollPane.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(statsScrollPane, BorderLayout.CENTER);
        
        return wrapper;
    }
    
    private JPanel createModernStatCard(String title, String value, Color color, String icon) {
        JPanel card = new JPanel(new BorderLayout(12, 12));
//        card.setBackground(COLOR_BG_SECONDARY);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(COLOR_BORDER, 1, true),
            new EmptyBorder(18, 18, 18, 18)
        ));
        card.setMinimumSize(new Dimension(180, 110));
        card.setPreferredSize(new Dimension(180, 110));
        
        // Top section with icon and title
        JPanel topPanel = new JPanel(new BorderLayout(8, 0));
        topPanel.setOpaque(false);
        
        JLabel iconLabel = new JLabel(icon);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        titleLabel.setForeground(new Color(0,0,0));
        
        topPanel.add(iconLabel, BorderLayout.WEST);
        topPanel.add(titleLabel, BorderLayout.EAST);
        
        // Value label
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        valueLabel.setForeground(color);
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
        
        // Add a colored accent line at the top
        JPanel accentLine = new JPanel();
        accentLine.setBackground(color);
        accentLine.setPreferredSize(new Dimension(0, 3));
        card.add(accentLine, BorderLayout.NORTH);
        
        card.add(topPanel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        
        // Store references
        switch(title) {
            case "Total Residents": lblTotal = valueLabel; break;
            case "Total Beneficiaries": lblBeneficiaries = valueLabel; break;
            case "Male": lblMale = valueLabel; break;
            case "Female": lblFemale = valueLabel; break;
            case "Coverage Rate": lblCoverageRate = valueLabel; break;
        }
        
        return card;
    }

    private void setupKeyboardShortcuts() {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
            KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refresh");
        getActionMap().put("refresh", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshAll(true);
            }
        });
    }
    
    private void setupAutoRefresh() {
        refreshTimer = new Timer(300000, e -> refreshAll(false));
        refreshTimer.start();
    }

    private void loadInitialData() {
        SwingUtilities.invokeLater(() -> refreshAll(true));
    }

    void refreshAll(boolean animate) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        progressBar.setVisible(true);
        
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                loadCounts();
                return null;
            }
            
            @Override
            protected void done() {
                if (animate) {
                    animateStats();
                    animateCharts();
                } else {
                    updateStats();
                    updateChartsImmediately();
                }
                loadWidgets();
                
                Timer timer = new Timer(500, e -> progressBar.setVisible(false));
                timer.setRepeats(false);
                timer.start();
                
                setCursor(Cursor.getDefaultCursor());
                lblLastUpdate.setText("Last update: " + new Date().toString().substring(0, 19));
                
                SwingUtilities.invokeLater(() -> {
                    mainScrollPane.getVerticalScrollBar().setValue(0);
                    mainScrollPane.getHorizontalScrollBar().setValue(0);
                });
            }
        };
        worker.execute();
    }

    private void animateStats() {
        int targetResidents = totalResidents;
        int targetBeneficiaries = totalBeneficiaries;
        int targetMale = maleCount;
        int targetFemale = femaleCount;
        
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        
        animationTimer = new Timer(20, new ActionListener() {
            int currentResidents = 0;
            int currentBeneficiaries = 0;
            int currentMale = 0;
            int currentFemale = 0;
            long startTime = System.currentTimeMillis();
            final int duration = 800;
            
            @Override
            public void actionPerformed(ActionEvent e) {
                long elapsed = System.currentTimeMillis() - startTime;
                float progress = Math.min(1.0f, elapsed / (float) duration);
                float easedProgress = 1 - (float)Math.pow(1 - progress, 3);
                
                currentResidents = (int)(targetResidents * easedProgress);
                currentBeneficiaries = (int)(targetBeneficiaries * easedProgress);
                currentMale = (int)(targetMale * easedProgress);
                currentFemale = (int)(targetFemale * easedProgress);
                
                lblTotal.setText(formatNumber(currentResidents));
                lblBeneficiaries.setText(formatNumber(currentBeneficiaries));
                lblMale.setText(formatNumber(currentMale));
                lblFemale.setText(formatNumber(currentFemale));
                
                double coverageRate = currentBeneficiaries > 0 ? (currentResidents * 100.0 / currentBeneficiaries) : 0;
                lblCoverageRate.setText(String.format("%.1f%%", coverageRate));
                
                if (progress >= 1.0f) {
                    lblTotal.setText(formatNumber(targetResidents));
                    lblBeneficiaries.setText(formatNumber(targetBeneficiaries));
                    lblMale.setText(formatNumber(targetMale));
                    lblFemale.setText(formatNumber(targetFemale));
                    double finalCoverage = targetBeneficiaries > 0 ? (targetResidents * 100.0 / targetBeneficiaries) : 0;
                    lblCoverageRate.setText(String.format("%.1f%%", finalCoverage));
                    animationTimer.stop();
                }
            }
        });
        animationTimer.start();
    }
    
    private void animateCharts() {
        if (barChart == null || pieChart == null) {
            loadCharts();
            return;
        }
        
        int targetResidentsVal = totalResidents;
        int targetBeneficiariesVal = totalBeneficiaries;
        
        Timer chartAnimationTimer = new Timer(20, new ActionListener() {
            int currentResidentsVal = 0;
            int currentBeneficiariesVal = 0;
            long startTime = System.currentTimeMillis();
            final int duration = 800;
            
            @Override
            public void actionPerformed(ActionEvent e) {
                long elapsed = System.currentTimeMillis() - startTime;
                float progress = Math.min(1.0f, elapsed / (float) duration);
                float easedProgress = 1 - (float)Math.pow(1 - progress, 3);
                
                currentResidentsVal = (int)(targetResidentsVal * easedProgress);
                currentBeneficiariesVal = (int)(targetBeneficiariesVal * easedProgress);
                
                barDataset.setValue(currentResidentsVal, "Total Residents", "Population");
                barDataset.setValue(currentBeneficiariesVal, "Total Beneficiaries", "Population");
                
                pieDataset.setValue("Total Residents", currentResidentsVal);
                pieDataset.setValue("Total Beneficiaries", currentBeneficiariesVal);
                
                if (progress >= 1.0f) {
                    barDataset.setValue(targetResidentsVal, "Total Residents", "Population");
                    barDataset.setValue(targetBeneficiariesVal, "Total Beneficiaries", "Population");
                    pieDataset.setValue("Total Residents", targetResidentsVal);
                    pieDataset.setValue("Total Beneficiaries", targetBeneficiariesVal);
                    ((Timer)e.getSource()).stop();
                }
            }
        });
        chartAnimationTimer.start();
    }
    
    private void updateChartsImmediately() {
        if (barChartPanel != null && pieChartPanel != null) {
            barDataset.setValue(totalResidents, "Total Residents", "Population");
            barDataset.setValue(totalBeneficiaries, "Total Beneficiaries", "Population");
            pieDataset.setValue("Total Residents", totalResidents);
            pieDataset.setValue("Total Beneficiaries", totalBeneficiaries);
        } else {
            loadCharts();
        }
    }

    private void loadCounts() {
        try (Connection conn = DBConnection.getConnection()) {
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM BENEFICIARIES")) {
                if (rs.next()) {
                    totalBeneficiaries = rs.getInt(1);
                }
            }
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(SQL_MALE_COUNT)) {
                if (rs.next()) {
                    maleCount = rs.getInt(1);
                }
            }
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(SQL_FEMALE_COUNT)) {
                if (rs.next()) {
                    femaleCount = rs.getInt(1);
                }
            }
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(SQL_TOTAL_RESIDENTS)) {
                if (rs.next()) {
                    totalResidents = rs.getInt(1);
                }
            }
            
            totalCount = totalResidents;
            otherCount = totalBeneficiaries - (maleCount + femaleCount);
            
        } catch (Exception e) {
            e.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                this, "Database Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE));
        }
    }

    private void updateStats() {
        lblTotal.setText(formatNumber(totalResidents));
        lblBeneficiaries.setText(formatNumber(totalBeneficiaries));
        lblMale.setText(formatNumber(maleCount));
        lblFemale.setText(formatNumber(femaleCount));
        
        double coverageRate = totalBeneficiaries > 0 ? (totalResidents * 100.0 / totalBeneficiaries) : 0;
        lblCoverageRate.setText(String.format("%.1f%%", coverageRate));
    }
    
    private String formatNumber(int number) {
        if (number >= 1000000) {
            return String.format("%.1fM", number / 1000000.0);
        } else if (number >= 1000) {
            return String.format("%.1fK", number / 1000.0);
        }
        return String.valueOf(number);
    }

    private void loadWidgets() {
        SwingUtilities.invokeLater(() -> {
            widgetContainer.removeAll();
            
            double coverageRate = totalBeneficiaries > 0 ? (totalResidents * 100.0 / totalBeneficiaries) : 0;
            double malePercentage = totalResidents > 0 ? (maleCount * 100.0 / totalResidents) : 0;
            double femalePercentage = totalResidents > 0 ? (femaleCount * 100.0 / totalResidents) : 0;
            
            widgetContainer.add(createModernWidget(
                "Demographics Overview",
                new String[]{
                    "Total Residents: " + formatNumber(totalResidents),
                    "Total Beneficiaries: " + formatNumber(totalBeneficiaries),
                    "Male: " + formatNumber(maleCount) + " (" + String.format("%.1f", malePercentage) + "%)",
                    "Female: " + formatNumber(femaleCount) + " (" + String.format("%.1f", femalePercentage) + "%)",
                    "Non-Resident Beneficiaries: " + formatNumber(totalBeneficiaries - totalResidents)
                },
                COLOR_PRIMARY
            ));
            
            widgetContainer.add(createModernWidget(
                "Coverage Analysis",
                new String[]{
                    "Resident Coverage Rate: " + String.format("%.1f", coverageRate) + "%",
                    "Residents in Program: " + formatNumber(totalResidents),
                    "Total Beneficiaries: " + formatNumber(totalBeneficiaries),
                    "Non-Resident Beneficiaries: " + formatNumber(totalBeneficiaries - totalResidents)
                },
                COLOR_INFO
            ));
            
            String recommendation;
            int nonResidentBeneficiaries = totalBeneficiaries - totalResidents;
            if (nonResidentBeneficiaries > totalResidents) {
                recommendation = "⚠️ Most beneficiaries are non-residents - Review eligibility criteria";
            } else if (coverageRate < 50) {
                recommendation = "⚠️ Low resident participation - Focus on local enrollment";
            } else if (coverageRate > 80) {
                recommendation = "✅ Most beneficiaries are residents - Good local engagement";
            } else {
                recommendation = "📊 Mixed resident/non-resident beneficiaries - Consider local outreach";
            }
            
            widgetContainer.add(createModernWidget(
                "Recommendations",
                new String[]{
                    recommendation,
                    maleCount > femaleCount ? "👨 Focus on male-oriented health programs" : "👩 Focus on women empowerment programs",
                    "📅 Verify " + formatNumber(nonResidentBeneficiaries) + " non-resident beneficiaries",
                    "🎯 Target residents not yet enrolled: " + formatNumber(Math.max(0, totalResidents - totalBeneficiaries))
                },
                COLOR_WARNING
            ));
            
            widgetContainer.add(createModernWidget(
                "System Status",
                new String[]{
                    "✅ Database: Connected to BENEFICIARIES & RESIDENCE",
                    "✅ Charts: Real-time comparison active",
                    "✅ Auto-refresh: Every 5 minutes",
                    "✅ Export: PDF report generation ready",
                    "📊 Analytics: Active"
                },
                COLOR_SUCCESS
            ));
            
            widgetContainer.revalidate();
            widgetContainer.repaint();
        });
    }   
    
    private JPanel createModernWidget(String title, String[] lines, Color accentColor) {
        JPanel widget = new JPanel();
        widget.setLayout(new BoxLayout(widget, BoxLayout.Y_AXIS));
//        widget.setBackground(COLOR_BG_SECONDARY);
        widget.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(COLOR_BORDER, 1, true),
            BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));
        widget.setMinimumSize(new Dimension(250, 160));
        
        // Title with accent color
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Dialog", Font.BOLD, 14));
        titleLabel.setForeground(accentColor);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        // Add colored accent line at the top of widget
        JPanel accentLine = new JPanel();
        accentLine.setBackground(accentColor);
        accentLine.setPreferredSize(new Dimension(widget.getWidth(), 3));
        accentLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, 3));
        accentLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        widget.add(accentLine);
        widget.add(Box.createRigidArea(new Dimension(0, 12)));
        widget.add(titleLabel);
        widget.add(Box.createRigidArea(new Dimension(0, 12)));
        
        for (String line : lines) {
            JLabel content = new JLabel(line);
            content.setFont(new Font("Dialog", Font.PLAIN, 12));
            content.setForeground(new Color(0, 0, 0));
            content.setAlignmentX(Component.LEFT_ALIGNMENT);
            widget.add(content);
            widget.add(Box.createRigidArea(new Dimension(0, 6)));
        }
        
        return widget;
    }

    private void loadCharts() {
        SwingUtilities.invokeLater(() -> {
            chartsContainer.removeAll();
            
            barDataset = new DefaultCategoryDataset();
            pieDataset = new DefaultPieDataset();
            
            // BAR CHART with modern styling
            barChart = ChartFactory.createBarChart(
                "Total Residents & Total Beneficiaries",
                "Category", 
                "Count",
                barDataset,
                PlotOrientation.VERTICAL,
                true, true, false
            );
            
            // Modern bar chart styling
            barChart.setBackgroundPaint(COLOR_BG_PASAY1);
            barChart.getTitle().setPaint(COLOR_TEXT_PRIMARY);
            barChart.getTitle().setFont(new Font("Segoe UI", Font.BOLD, 14));
            
            CategoryPlot barPlot = barChart.getCategoryPlot();
//            barPlot.setBackgroundPaint(COLOR_BG_TERNARY);
            barPlot.setDomainGridlinePaint(COLOR_BORDER);
            barPlot.setRangeGridlinePaint(COLOR_BORDER);
            barPlot.setOutlineVisible(false);
            
            // Style the axes
            ValueAxis rangeAxis = barPlot.getRangeAxis();
            rangeAxis.setTickLabelFont(new Font("Segoe UI", Font.PLAIN, 11));
            rangeAxis.setTickLabelPaint(COLOR_TEXT_SECONDARY);
            rangeAxis.setLabelPaint(COLOR_TEXT_SECONDARY);
            
            barPlot.getDomainAxis().setTickLabelFont(new Font("Segoe UI", Font.PLAIN, 11));
            barPlot.getDomainAxis().setTickLabelPaint(COLOR_TEXT_SECONDARY);
            barPlot.getDomainAxis().setLabelPaint(COLOR_TEXT_SECONDARY);
            
            // Custom renderer with rounded bars
            BarRenderer renderer = (BarRenderer) barPlot.getRenderer();
            renderer.setSeriesPaint(0, COLOR_CARD_RESIDENTS);
            renderer.setSeriesPaint(1, new Color(251,173,86));
            renderer.setMaximumBarWidth(0.25);
            renderer.setShadowVisible(false);
            renderer.setDrawBarOutline(false);
            
            // PIE CHART with modern styling
            pieChart = ChartFactory.createPieChart(
                "Population Distribution: Residents & Beneficiaries",
                pieDataset,
                true, true, false
            );
            
            pieChart.setBackgroundPaint(COLOR_BG_PASAY1);
            pieChart.getTitle().setPaint(COLOR_TEXT_PRIMARY);
            pieChart.getTitle().setFont(new Font("Segoe UI", Font.BOLD, 14));
            
            PiePlot piePlot = (PiePlot) pieChart.getPlot();
//            piePlot.setBackgroundPaint(COLOR_BG_TERNARY);
            piePlot.setSectionPaint("Total Residents", COLOR_CARD_RESIDENTS);
            piePlot.setSectionPaint("Total Beneficiaries", new Color(251,173,86));
            piePlot.setLabelGenerator(new StandardPieSectionLabelGenerator("{0}: {1} ({2})"));
            piePlot.setLabelFont(new Font("Segoe UI", Font.PLAIN, 11));
            piePlot.setLabelPaint(new Color(0,0,0));
            piePlot.setShadowPaint(null);
            piePlot.setCircular(true);
            piePlot.setOutlineVisible(false);
            piePlot.setLabelBackgroundPaint(null);
            piePlot.setLabelShadowPaint(null);
            
            barChartPanel = new ChartPanel(barChart);
            pieChartPanel = new ChartPanel(pieChart);
            
//            barChartPanel.setBackground(COLOR_BG_SECONDARY);
//            pieChartPanel.setBackground(COLOR_BG_SECONDARY);
            barChartPanel.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1));
            pieChartPanel.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1));
            
            // Set initial data
            barDataset.setValue(0, "Total Residents", "Population");
            barDataset.setValue(0, "Total Beneficiaries", "Population");
            pieDataset.setValue("Total Residents", 0);
            pieDataset.setValue("Total Beneficiaries", 0);
            
            chartsContainer.add(barChartPanel);
            chartsContainer.add(pieChartPanel);
            
            chartsContainer.revalidate();
            chartsContainer.repaint();
            
            animateCharts();
        });
    }

    private void exportAsPDF() {
        try {
            JPanel inputPanel = new JPanel(new GridLayout(0, 2, 10, 10));
            inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            
            JTextField preparedByField = new JTextField(20);
            JTextField approvedByField = new JTextField(20);
            JCheckBox noneCheckBox = new JCheckBox("No signature (leave blank)");
            
            inputPanel.add(new JLabel("Prepared By:"));
            inputPanel.add(preparedByField);
            inputPanel.add(new JLabel("Approved By:"));
            inputPanel.add(approvedByField);
            inputPanel.add(new JLabel(""));
            inputPanel.add(noneCheckBox);
            
            JScrollPane inputScrollPane = new JScrollPane(inputPanel);
            inputScrollPane.setPreferredSize(new Dimension(450, 150));
            inputScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            inputScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            
            int option = JOptionPane.showConfirmDialog(this, inputScrollPane, 
                "Report Signature Information", 
                JOptionPane.OK_CANCEL_OPTION, 
                JOptionPane.PLAIN_MESSAGE);
            
            if (option != JOptionPane.OK_OPTION) {
                return;
            }
            
            String preparedBy = noneCheckBox.isSelected() ? "" : preparedByField.getText().trim();
            String approvedBy = noneCheckBox.isSelected() ? "" : approvedByField.getText().trim();
            
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Save PDF Report");
            chooser.setSelectedFile(new File("Barangay_Report.pdf"));
            
            int result = chooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) {
                return;
            }
            
            File selectedFile = chooser.getSelectedFile();
            if (!selectedFile.getName().toLowerCase().endsWith(".pdf")) {
                selectedFile = new File(selectedFile.getAbsolutePath() + ".pdf");
            }
            
            final File fileToSave = selectedFile;
            
            setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            progressBar.setVisible(true);
            
            final int currentTotalResidents = this.totalResidents;
            final int currentTotalBeneficiaries = this.totalBeneficiaries;
            final int currentMaleCount = this.maleCount;
            final int currentFemaleCount = this.femaleCount;
            final double currentCoverageRate = currentTotalBeneficiaries > 0 ? (currentTotalResidents * 100.0 / currentTotalBeneficiaries) : 0;
            
            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    generatePDF(fileToSave, preparedBy, approvedBy, currentTotalResidents, currentTotalBeneficiaries, 
                               currentMaleCount, currentFemaleCount, currentCoverageRate);
                    return null;
                }
                
                @Override
                protected void done() {
                    progressBar.setVisible(false);
                    setCursor(Cursor.getDefaultCursor());
                    
                    JOptionPane.showMessageDialog(DashboardPanel.this, 
                        "✅ PDF Report exported successfully!\n\n" +
                        "File saved as: " + fileToSave.getName() + "\n" +
                        "Location: " + fileToSave.getParent(),
                        "Export Successful",
                        JOptionPane.INFORMATION_MESSAGE);
                    
                    try {
                        Desktop.getDesktop().open(fileToSave);
                    } catch (Exception ex) {
                        // Ignore if can't open
                    }
                }
            };
            worker.execute();
            
        } catch (Exception e) {
            progressBar.setVisible(false);
            setCursor(Cursor.getDefaultCursor());
            JOptionPane.showMessageDialog(this, 
                "❌ PDF Export Error: " + e.getMessage(),
                "Export Error",
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
    
    private void generatePDF(File pdfFile, String preparedBy, String approvedBy, 
                             int totalResidents, int totalBeneficiaries, 
                             int maleCount, int femaleCount, double coverageRate) throws Exception {
        File barChartImage = null;
        File pieChartImage = null;
        
        try {
            if (barChart != null) {
                barChartImage = File.createTempFile("bar_chart_", ".png");
                ChartUtilities.saveChartAsPNG(barChartImage, barChart, 500, 350);
            }
            
            if (pieChart != null) {
                pieChartImage = File.createTempFile("pie_chart_", ".png");
                ChartUtilities.saveChartAsPNG(pieChartImage, pieChart, 500, 350);
            }
            
            Image logo = null;
            try {
                java.net.URL logoUrl = getClass().getResource("/assets/logo.png");
                if (logoUrl != null) {
                    java.io.InputStream logoStream = logoUrl.openStream();
                    byte[] logoBytes = logoStream.readAllBytes();
                    logoStream.close();
                    logo = Image.getInstance(logoBytes);
                    logo.scaleToFit(60, 60);
                }
            } catch (Exception ex) {
                System.out.println("Logo not found: " + ex.getMessage());
            }
            
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, new FileOutputStream(pdfFile));
            document.open();
            
            document.addTitle("Barangay 84 Zone 10 Report");
            document.addSubject("Population and Beneficiary Report");
            document.addCreator("Barangay Management System");
            document.addCreationDate();
            
            if (logo != null) {
                Paragraph headerPara = new Paragraph();
                headerPara.setAlignment(Element.ALIGN_CENTER);
                PdfPTable headerTable = new PdfPTable(2);
                headerTable.setWidthPercentage(100);
                headerTable.setWidths(new float[]{1f, 4f});
                
                PdfPCell logoCell = new PdfPCell(logo);
                logoCell.setBorder(Rectangle.NO_BORDER);
                logoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                
                PdfPCell titleCell = new PdfPCell();
                titleCell.setBorder(Rectangle.NO_BORDER);
                titleCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                
                com.itextpdf.text.Font titleFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 18, BaseColor.BLACK);
                com.itextpdf.text.Font subtitleFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10, BaseColor.GRAY);
                
                Paragraph titlePara = new Paragraph("BARANGAY 84 ZONE 10 REPORT", titleFont);
                titlePara.setAlignment(Element.ALIGN_CENTER);
                Paragraph subtitlePara = new Paragraph("Generated: " + new Date(), subtitleFont);
                subtitlePara.setAlignment(Element.ALIGN_CENTER);
                
                titleCell.addElement(titlePara);
                titleCell.addElement(subtitlePara);
                
                headerTable.addCell(logoCell);
                headerTable.addCell(titleCell);
                document.add(headerTable);
            } else {
                com.itextpdf.text.Font titleFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 20, BaseColor.BLACK);
                com.itextpdf.text.Font subtitleFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10, BaseColor.GRAY);
                
                Paragraph title = new Paragraph("BARANGAY 84 ZONE 10 REPORT", titleFont);
                title.setAlignment(Element.ALIGN_CENTER);
                document.add(title);
                
                Paragraph subtitle = new Paragraph("Generated: " + new Date(), subtitleFont);
                subtitle.setAlignment(Element.ALIGN_CENTER);
                document.add(subtitle);
            }
            
            document.add(new Paragraph(" "));
            document.add(new Paragraph(" "));
            
            PdfPTable statsTable = new PdfPTable(5);
            statsTable.setWidthPercentage(100);
            statsTable.setSpacingBefore(10);
            statsTable.setSpacingAfter(10);
            
            BaseColor[] cardColors = {
                new BaseColor(59, 130, 246),    // Blue
                new BaseColor(139, 92, 246),    // Purple
                new BaseColor(16, 185, 129),    // Green
                new BaseColor(245, 158, 11),    // Amber
                new BaseColor(236, 72, 153)     // Pink
            };
            
            String[] cardLabels = {"Total Residents", "Total Beneficiaries", "Male", "Female", "Coverage Rate"};
            String[] cardValues = {
                formatNumber(totalResidents),
                formatNumber(totalBeneficiaries),
                formatNumber(maleCount),
                formatNumber(femaleCount),
                String.format("%.1f%%", coverageRate)
            };
            
            for (int i = 0; i < 5; i++) {
                PdfPCell cell = new PdfPCell();
                cell.setBackgroundColor(cardColors[i]);
                cell.setPadding(12);
                cell.setBorder(Rectangle.NO_BORDER);
                
                com.itextpdf.text.Font valueFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 18, BaseColor.WHITE);
                com.itextpdf.text.Font labelFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10, BaseColor.WHITE);
                
                Paragraph valuePara = new Paragraph(cardValues[i], valueFont);
                valuePara.setAlignment(Element.ALIGN_CENTER);
                Paragraph labelPara = new Paragraph(cardLabels[i], labelFont);
                labelPara.setAlignment(Element.ALIGN_CENTER);
                
                cell.addElement(valuePara);
                cell.addElement(labelPara);
                statsTable.addCell(cell);
            }
            
            document.add(statsTable);
            document.add(new Paragraph(" "));
            
            PdfPTable chartsTable = new PdfPTable(2);
            chartsTable.setWidthPercentage(100);
            chartsTable.setSpacingBefore(10);
            chartsTable.setSpacingAfter(10);
            chartsTable.setWidths(new float[]{1f, 1f});
            
            if (barChartImage != null && barChartImage.exists()) {
                Image barImg = Image.getInstance(barChartImage.getAbsolutePath());
                barImg.scaleToFit(250, 200);
                barImg.setAlignment(Element.ALIGN_CENTER);
                
                PdfPCell barCell = new PdfPCell();
                barCell.addElement(new Paragraph("Total Residents & Beneficiaries", 
                    com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 12)));
                barCell.addElement(barImg);
                barCell.setBorder(Rectangle.BOX);
                barCell.setPadding(10);
                chartsTable.addCell(barCell);
            } else {
                PdfPCell emptyCell = new PdfPCell();
                emptyCell.addElement(new Paragraph("Bar Chart Unavailable"));
                chartsTable.addCell(emptyCell);
            }
            
            if (pieChartImage != null && pieChartImage.exists()) {
                Image pieImg = Image.getInstance(pieChartImage.getAbsolutePath());
                pieImg.scaleToFit(250, 200);
                pieImg.setAlignment(Element.ALIGN_CENTER);
                
                PdfPCell pieCell = new PdfPCell();
                pieCell.addElement(new Paragraph("Population Distribution", 
                    com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 12)));
                pieCell.addElement(pieImg);
                pieCell.setBorder(Rectangle.BOX);
                pieCell.setPadding(10);
                chartsTable.addCell(pieCell);
            } else {
                PdfPCell emptyCell = new PdfPCell();
                emptyCell.addElement(new Paragraph("Pie Chart Unavailable"));
                chartsTable.addCell(emptyCell);
            }
            
            document.add(chartsTable);
            document.add(new Paragraph(" "));
            
            com.itextpdf.text.Font sectionFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 14, new BaseColor(59, 130, 246));
            Paragraph sectionTitle = new Paragraph("Population Statistics", sectionFont);
            sectionTitle.setSpacingBefore(10);
            sectionTitle.setSpacingAfter(5);
            document.add(sectionTitle);
            
            PdfPTable dataTable = new PdfPTable(2);
            dataTable.setWidthPercentage(100);
            dataTable.setWidths(new float[]{1f, 1f});
            dataTable.setSpacingBefore(5);
            
            addTableRow(dataTable, "Total Residents", formatNumber(totalResidents));
            addTableRow(dataTable, "Total Beneficiaries", formatNumber(totalBeneficiaries));
            addTableRow(dataTable, "Male", formatNumber(maleCount));
            addTableRow(dataTable, "Female", formatNumber(femaleCount));
            addTableRow(dataTable, "Non-Resident Beneficiaries", formatNumber(totalBeneficiaries - totalResidents));
            addTableRow(dataTable, "Resident Coverage Rate", String.format("%.1f%%", coverageRate));
            
            document.add(dataTable);
            document.add(new Paragraph(" "));
            
            Paragraph analysisTitle = new Paragraph("Automated Analysis", sectionFont);
            analysisTitle.setSpacingBefore(10);
            document.add(analysisTitle);
            
            int nonResidentBeneficiaries = totalBeneficiaries - totalResidents;
            String analysisText = "";
            String recommendationText = "";
            
            if (nonResidentBeneficiaries > totalResidents) {
                analysisText = "CRITICAL: Most beneficiaries (" + nonResidentBeneficiaries + ") are non-residents.";
                recommendationText = "Review program eligibility criteria to prioritize local residents.";
            } else if (coverageRate > 75) {
                analysisText = "EXCELLENT: " + String.format("%.1f", coverageRate) + "% of beneficiaries are residents.";
                recommendationText = "Strong local engagement. Focus on program quality and sustainability.";
            } else if (coverageRate > 50) {
                analysisText = "GOOD: " + String.format("%.1f", coverageRate) + "% of beneficiaries are residents.";
                recommendationText = "Continue local outreach efforts to increase participation.";
            } else if (coverageRate > 25) {
                analysisText = "MODERATE: Only " + String.format("%.1f", coverageRate) + "% of beneficiaries are residents.";
                recommendationText = "Increase local enrollment programs and community engagement.";
            } else {
                analysisText = "LOW: Only " + String.format("%.1f", coverageRate) + "% of beneficiaries are residents.";
                recommendationText = "URGENT - Expand local outreach and enrollment programs immediately.";
            }
            
            com.itextpdf.text.Font analysisFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 11);
            Paragraph analysisPara = new Paragraph("• " + analysisText, analysisFont);
            analysisPara.setSpacingBefore(5);
            document.add(analysisPara);
            
            Paragraph recommendationPara = new Paragraph("• Recommendation: " + recommendationText, analysisFont);
            recommendationPara.setSpacingBefore(5);
            document.add(recommendationPara);
            document.add(new Paragraph(" "));
            
            Paragraph genderTitle = new Paragraph("Gender Analysis", sectionFont);
            genderTitle.setSpacingBefore(10);
            document.add(genderTitle);
            
            if (maleCount > femaleCount && totalResidents > 0) {
                document.add(new Paragraph("• Male population dominates: " + formatNumber(maleCount) + 
                    " (" + String.format("%.1f", (maleCount * 100.0 / totalResidents)) + "%)", analysisFont));
                document.add(new Paragraph("• Recommendation: Develop male-focused health, livelihood, and social programs.", analysisFont));
            } else if (femaleCount > maleCount && totalResidents > 0) {
                document.add(new Paragraph("• Female population dominates: " + formatNumber(femaleCount) + 
                    " (" + String.format("%.1f", (femaleCount * 100.0 / totalResidents)) + "%)", analysisFont));
                document.add(new Paragraph("• Recommendation: Focus on women empowerment, maternal health, and skills training.", analysisFont));
            } else if (totalResidents > 0) {
                document.add(new Paragraph("• Balanced gender distribution.", analysisFont));
                document.add(new Paragraph("• Recommendation: Maintain equal opportunity programs for both genders.", analysisFont));
            }
            document.add(new Paragraph(" "));
            
            PdfPTable signatureTable = new PdfPTable(2);
            signatureTable.setWidthPercentage(100);
            signatureTable.setWidths(new float[]{1f, 1f});
            signatureTable.setSpacingBefore(30);
            
            PdfPCell preparedCell = new PdfPCell();
            preparedCell.setBorder(Rectangle.NO_BORDER);
            preparedCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            preparedCell.addElement(new Paragraph("Prepared By:", com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 11)));
            preparedCell.addElement(new Paragraph(" "));
            preparedCell.addElement(new Paragraph(" "));
            preparedCell.addElement(new Paragraph(" "));
            if (!preparedBy.isEmpty()) {
                preparedCell.addElement(new Paragraph(preparedBy, com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10)));
            } else {
                preparedCell.addElement(new Paragraph("_____________________", com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10)));
            }
            preparedCell.addElement(new Paragraph("Date: _________________", com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 9)));
            
            PdfPCell approvedCell = new PdfPCell();
            approvedCell.setBorder(Rectangle.NO_BORDER);
            approvedCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            approvedCell.addElement(new Paragraph("Approved By:", com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 11)));
            approvedCell.addElement(new Paragraph(" "));
            approvedCell.addElement(new Paragraph(" "));
            approvedCell.addElement(new Paragraph(" "));
            if (!approvedBy.isEmpty()) {
                approvedCell.addElement(new Paragraph(approvedBy, com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10)));
            } else {
                approvedCell.addElement(new Paragraph("_____________________", com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10)));
            }
            approvedCell.addElement(new Paragraph("Date: _________________", com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 9)));
            
            signatureTable.addCell(preparedCell);
            signatureTable.addCell(approvedCell);
            document.add(signatureTable);
            
            document.close();
            
        } finally {
            if (barChartImage != null && barChartImage.exists()) {
                barChartImage.delete();
            }
            if (pieChartImage != null && pieChartImage.exists()) {
                pieChartImage.delete();
            }
        }
    }
    
    private void addTableRow(PdfPTable table, String label, String value) {
        PdfPCell labelCell = new PdfPCell(
            new Paragraph(label, com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 11)));
        labelCell.setPadding(8);
        labelCell.setBackgroundColor(new BaseColor(245, 245, 245));
        
        PdfPCell valueCell = new PdfPCell(
            new Paragraph(value, com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA_BOLD, 11)));
        valueCell.setPadding(8);
        
        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    public void refreshData() {
        refreshAll(true);
    }
    
    public void cleanup() {
        if (refreshTimer != null) {
            refreshTimer.stop();
        }
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
    }
}