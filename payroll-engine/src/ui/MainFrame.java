package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import model.Employee;
import model.Manager;
import model.Payslip;
import service.PayrollService;
import service.TaxCalculator;

/**
 * Swing desktop window for managing staff records, previewing illustrative tax brackets,
 * and running payroll.
 */
public class MainFrame extends JFrame {
    private static final String CURRENCY = "NGN";
    private static final String ROLE_EMPLOYEE = "Employee";
    private static final String ROLE_MANAGER = "Manager";

    private static final int MIN_WIDTH = 900;
    private static final int MIN_HEIGHT = 560;
    private static final int INITIAL_WIDTH = 1120;
    private static final int INITIAL_HEIGHT = 680;

    private static final int FIELD_COLUMNS = 15;
    private static final int FILTER_COLUMNS = 16;
    private static final int PAYSLIP_ROWS = 9;
    private static final int PAYSLIP_COLUMNS = 38;
    private static final int TABLE_ROW_HEIGHT = 27;

    private static final int COL_ID = 0;
    private static final int COL_NAME = 1;
    private static final int COL_ROLE = 2;
    private static final int COL_DEPARTMENT = 3;
    private static final int COL_SALARY = 4;
    private static final int COL_BONUS = 5;

    private static final double QUICK_RAISE_SMALL = 0.10;
    private static final int STATUS_FLASH_MS = 1100;

    // UI colors
    private static final Color CANVAS_BG = new Color(242, 245, 248);
    private static final Color SURFACE_WHITE = Color.WHITE;
    private static final Color INK_NAVY = new Color(24, 34, 53);
    private static final Color TEXT_MUTED = new Color(75, 88, 108);
    private static final Color STROKE_SUBTLE = new Color(209, 217, 226);
    private static final Color STROKE_GRID = new Color(229, 234, 240);

    private static final Color ACCENT_COBALT = new Color(37, 99, 235);
    private static final Color ACCENT_COBALT_SOFT = new Color(239, 246, 255);
    private static final Color PRIMARY_HOVER = new Color(39, 54, 82);
    private static final Color SECONDARY_HOVER = new Color(241, 245, 249);

    private static final Color NET_TEAL = new Color(15, 118, 110);
    private static final Color TAX_AMBER = new Color(180, 83, 9);

    private static final Color STATUS_NEUTRAL_BG = new Color(235, 240, 246);
    private static final Color STATUS_ERROR_BG = new Color(254, 242, 242);
    private static final Color STATUS_ERROR_FG = new Color(185, 28, 28);
    private static final Color STATUS_SUCCESS_BG = new Color(240, 253, 250);
    private static final Color STATUS_SUCCESS_FG = new Color(15, 118, 110);

    private static final String[][] SAMPLE_PRESETS = {
        { "EMP-003", "Zainab Musa", "Product Designer", "Product", ROLE_EMPLOYEE, "95000.00", "10000.00" },
        { "MGR-002", "Tunde Adeyemi", "Finance Lead", "Finance", ROLE_MANAGER, "160000.00", "25000.00" },
        { "EMP-004", "Kemi Balogun", "Senior Engineer", "Engineering", ROLE_EMPLOYEE, "280000.00", "40000.00" }
    };

    private final List<Employee> staff = new ArrayList<>();
    private final List<Integer> visibleIndices = new ArrayList<>();
    private final PayrollService payrollService = new PayrollService();

    private int presetCursor = 0;

    private final JTextField idField = new JTextField(FIELD_COLUMNS);
    private final JTextField nameField = new JTextField(FIELD_COLUMNS);
    private final JTextField jobTitleField = new JTextField(FIELD_COLUMNS);
    private final JTextField departmentField = new JTextField(FIELD_COLUMNS);
    private final JComboBox<String> roleCombo = new JComboBox<>(new String[] { ROLE_EMPLOYEE, ROLE_MANAGER });
    private final JTextField salaryField = new JTextField(FIELD_COLUMNS);
    private final JTextField bonusField = new JTextField(FIELD_COLUMNS);

    private final JTextField filterField = new JTextField(FILTER_COLUMNS);
    private final DefaultTableModel tableModel;
    private final JTable staffTable;

    private final JLabel headerStatsLabel = new JLabel();
    private final JLabel previewRateLabel = new JLabel("Enter salary and bonus to preview bracket");
    private final JLabel previewAmountsLabel = new JLabel("Tax and net estimate appear here as you type");
    private final JLabel previewHintLabel = new JLabel("Select a table row to inspect its 25% raise ceiling");

    private final JLabel summaryTotalsLabel = new JLabel("No payroll run yet");
    private final SplitRatioBar splitRatioBar = new SplitRatioBar();
    private final JButton copyPayslipsButton = createUtilityButton("Copy Payslips");
    private final JTextArea payslipArea = new JTextArea(PAYSLIP_ROWS, PAYSLIP_COLUMNS);

    private final JLabel statusLabel = new JLabel("Ready.");
    private final JPanel statusBanner = new JPanel(new BorderLayout(8, 0));
    private final Timer statusFlashTimer;

    public MainFrame() {
        super("Payroll & Tax Engine");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
        setSize(INITIAL_WIDTH, INITIAL_HEIGHT);
        setLocationRelativeTo(null);

        String[] columns = { "ID", "Name", "Role", "Department", "Salary (" + CURRENCY + ")", "Bonus (" + CURRENCY + ")" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        staffTable = new JTable(tableModel);
        configureTable();

        statusFlashTimer = new Timer(STATUS_FLASH_MS, e -> statusBanner.setBorder(createStatusBorder(STROKE_SUBTLE)));
        statusFlashTimer.setRepeats(false);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(CANVAS_BG);
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        setContentPane(root);

        root.add(buildHeaderPanel(), BorderLayout.NORTH);
        root.add(buildLeftPanel(), BorderLayout.WEST);

        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildRosterPanel(), buildPayslipPanel());
        centerSplit.setResizeWeight(0.50);
        centerSplit.setDividerSize(8);
        centerSplit.setBorder(null);
        centerSplit.setOpaque(false);

        root.add(centerSplit, BorderLayout.CENTER);
        root.add(buildBottomPanel(), BorderLayout.SOUTH);

        wireLiveListeners();
        seedInitialStaff();
        refreshTable();
        updateHeaderStats();
        showEmptyPayslipPrompt();
        updateLivePreview();
        setNeutralStatus("Ready. Add staff, select a row to update salary, or run payroll.");
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 2));
        header.setOpaque(false);

        JPanel titleStack = new JPanel(new BorderLayout(0, 2));
        titleStack.setOpaque(false);

        JLabel title = new JLabel("Payroll & Tax Engine");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 19f));
        title.setForeground(INK_NAVY);

        JLabel subtitle = new JLabel("COS 301 payroll demo. Tax rates are illustrative (" + CURRENCY + ").");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 12f));
        subtitle.setForeground(TEXT_MUTED);

        titleStack.add(title, BorderLayout.NORTH);
        titleStack.add(subtitle, BorderLayout.SOUTH);

        headerStatsLabel.setFont(headerStatsLabel.getFont().deriveFont(Font.BOLD, 12f));
        headerStatsLabel.setForeground(INK_NAVY);
        headerStatsLabel.setBackground(SURFACE_WHITE);
        headerStatsLabel.setOpaque(true);
        headerStatsLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(STROKE_SUBTLE),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));

        header.add(titleStack, BorderLayout.WEST);
        header.add(headerStatsLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel buildLeftPanel() {
        JPanel container = new JPanel(new BorderLayout(0, 10));
        container.setOpaque(false);

        JPanel formCard = new JPanel(new BorderLayout(0, 8));
        formCard.setBackground(SURFACE_WHITE);
        formCard.setBorder(createSurfaceBorder());

        JPanel cardTop = new JPanel(new BorderLayout(8, 0));
        cardTop.setOpaque(false);
        JLabel sectionTitle = new JLabel("Staff Details");
        sectionTitle.setFont(sectionTitle.getFont().deriveFont(Font.BOLD, 13f));
        sectionTitle.setForeground(INK_NAVY);

        JButton sampleButton = createUtilityButton("Fill Sample");
        sampleButton.setToolTipText("Fill the form with a realistic sample staff record for quick testing");
        sampleButton.addActionListener(e -> handleFillSample());

        cardTop.add(sectionTitle, BorderLayout.WEST);
        cardTop.add(sampleButton, BorderLayout.EAST);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);

        styleField(idField, "Staff ID", "Example: EMP-004\u2026");
        styleField(nameField, "Full Name", "Example: Tunde Adeyemi\u2026");
        styleField(jobTitleField, "Job Title", "Example: Product Analyst\u2026");
        styleField(departmentField, "Department", "Example: Finance\u2026");
        styleField(salaryField, "Base Salary in " + CURRENCY, "Positive amount, e.g. 85000.00\u2026");
        styleField(bonusField, "Bonus in " + CURRENCY, "0 or greater, e.g. 15000.00\u2026");

        roleCombo.setBackground(SURFACE_WHITE);
        roleCombo.setForeground(INK_NAVY);
        roleCombo.getAccessibleContext().setAccessibleName("Role");
        roleCombo.setToolTipText("Select Employee or Manager (+5% illustrative surcharge)");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 4, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addFormRow(formGrid, gbc, row++, "ID:", idField);
        addFormRow(formGrid, gbc, row++, "Name:", nameField);
        addFormRow(formGrid, gbc, row++, "Job Title:", jobTitleField);
        addFormRow(formGrid, gbc, row++, "Department:", departmentField);
        addFormRow(formGrid, gbc, row++, "Role:", roleCombo);
        addFormRow(formGrid, gbc, row++, "Base Salary (" + CURRENCY + "):", salaryField);
        addFormRow(formGrid, gbc, row++, "Bonus (" + CURRENCY + "):", bonusField);

        formCard.add(cardTop, BorderLayout.NORTH);
        formCard.add(formGrid, BorderLayout.CENTER);

        // Live Tax & Raise Preview strip
        JPanel previewCard = new JPanel(new GridBagLayout());
        previewCard.setBackground(ACCENT_COBALT_SOFT);
        previewCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(191, 219, 254)),
            BorderFactory.createEmptyBorder(9, 11, 9, 11)
        ));

        GridBagConstraints pGbc = new GridBagConstraints();
        pGbc.gridx = 0;
        pGbc.weightx = 1.0;
        pGbc.fill = GridBagConstraints.HORIZONTAL;
        pGbc.anchor = GridBagConstraints.WEST;

        JLabel previewHeading = new JLabel("Live Tax Preview");
        previewHeading.setFont(previewHeading.getFont().deriveFont(Font.BOLD, 12f));
        previewHeading.setForeground(ACCENT_COBALT);

        previewRateLabel.setFont(previewRateLabel.getFont().deriveFont(Font.BOLD, 12f));
        previewRateLabel.setForeground(INK_NAVY);

        previewAmountsLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        previewAmountsLabel.setForeground(INK_NAVY);

        previewHintLabel.setFont(previewHintLabel.getFont().deriveFont(Font.PLAIN, 11f));
        previewHintLabel.setForeground(TEXT_MUTED);

        pGbc.gridy = 0;
        pGbc.insets = new Insets(0, 0, 4, 0);
        previewCard.add(previewHeading, pGbc);

        pGbc.gridy = 1;
        pGbc.insets = new Insets(0, 0, 2, 0);
        previewCard.add(previewRateLabel, pGbc);

        pGbc.gridy = 2;
        pGbc.insets = new Insets(0, 0, 4, 0);
        previewCard.add(previewAmountsLabel, pGbc);

        pGbc.gridy = 3;
        pGbc.insets = new Insets(0, 0, 0, 0);
        previewCard.add(previewHintLabel, pGbc);

        container.add(formCard, BorderLayout.CENTER);
        container.add(previewCard, BorderLayout.SOUTH);
        return container;
    }

    private JPanel buildRosterPanel() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(SURFACE_WHITE);
        card.setBorder(createSurfaceBorder());

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftTools.setOpaque(false);

        JLabel title = new JLabel("Staff Roster");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
        title.setForeground(INK_NAVY);

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setForeground(TEXT_MUTED);
        filterLabel.setLabelFor(filterField);
        styleField(filterField, "Filter staff roster", "Search by ID, name, role, or department\u2026");

        leftTools.add(title);
        leftTools.add(filterLabel);
        leftTools.add(filterField);

        JPanel quickRaiseTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        quickRaiseTools.setOpaque(false);

        JButton raise10Button = createUtilityButton("+10% Raise");
        raise10Button.setToolTipText("Fill Base Salary with a 10% raise for the selected staff row");
        raise10Button.addActionListener(e -> handleQuickRaise(QUICK_RAISE_SMALL));

        JButton raiseMaxButton = createUtilityButton("+25% Max");
        raiseMaxButton.setToolTipText("Fill Base Salary with the maximum 25% raise for the selected staff row");
        raiseMaxButton.addActionListener(e -> handleQuickRaise(Employee.MAX_RAISE_RATE));

        quickRaiseTools.add(raise10Button);
        quickRaiseTools.add(raiseMaxButton);

        toolbar.add(leftTools, BorderLayout.WEST);
        toolbar.add(quickRaiseTools, BorderLayout.EAST);

        JScrollPane tableScroll = new JScrollPane(staffTable);
        tableScroll.getViewport().setBackground(SURFACE_WHITE);
        tableScroll.setBorder(BorderFactory.createLineBorder(STROKE_GRID));

        card.add(toolbar, BorderLayout.NORTH);
        card.add(tableScroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildPayslipPanel() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(SURFACE_WHITE);
        card.setBorder(createSurfaceBorder());

        JPanel headerRow = new JPanel(new BorderLayout(8, 0));
        headerRow.setOpaque(false);

        JLabel title = new JLabel("Payroll Payslips (" + CURRENCY + ")");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
        title.setForeground(INK_NAVY);

        copyPayslipsButton.setEnabled(false);
        copyPayslipsButton.setToolTipText("Copy generated payslips to the system clipboard");
        copyPayslipsButton.addActionListener(e -> handleCopyPayslips());

        headerRow.add(title, BorderLayout.WEST);
        headerRow.add(copyPayslipsButton, BorderLayout.EAST);

        JPanel summaryStrip = new JPanel(new BorderLayout(10, 4));
        summaryStrip.setBackground(CANVAS_BG);
        summaryStrip.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(STROKE_GRID),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        summaryTotalsLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        summaryTotalsLabel.setForeground(INK_NAVY);
        summaryStrip.add(summaryTotalsLabel, BorderLayout.NORTH);
        summaryStrip.add(splitRatioBar, BorderLayout.SOUTH);

        payslipArea.setEditable(false);
        payslipArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        payslipArea.setForeground(INK_NAVY);
        payslipArea.setBackground(SURFACE_WHITE);
        payslipArea.setMargin(new Insets(8, 10, 8, 10));
        payslipArea.getAccessibleContext().setAccessibleName("Generated Payslips");

        JScrollPane scroll = new JScrollPane(payslipArea);
        scroll.setBorder(BorderFactory.createLineBorder(STROKE_GRID));

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);
        body.add(summaryStrip, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);

        card.add(headerRow, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildBottomPanel() {
        JPanel bottomPanel = new JPanel(new BorderLayout(8, 8));
        bottomPanel.setOpaque(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonPanel.setOpaque(false);

        JButton addButton = createActionButton("Add Staff", KeyEvent.VK_A, false);
        addButton.setToolTipText("Validate form fields and add a staff member (Alt+A)");
        addButton.addActionListener(e -> handleAddStaff());

        JButton updateSalaryButton = createActionButton("Update Salary", KeyEvent.VK_U, false);
        updateSalaryButton.setToolTipText("Apply Base Salary to the selected staff row (Alt+U)");
        updateSalaryButton.addActionListener(e -> handleUpdateSalary());

        JButton runPayrollButton = createActionButton("Run Payroll", KeyEvent.VK_R, true);
        runPayrollButton.setToolTipText("Run payroll across all staff and generate payslips (Alt+R)");
        runPayrollButton.addActionListener(e -> handleRunPayroll());

        buttonPanel.add(addButton);
        buttonPanel.add(updateSalaryButton);
        buttonPanel.add(runPayrollButton);

        statusBanner.setBackground(STATUS_NEUTRAL_BG);
        statusBanner.setBorder(createStatusBorder(STROKE_SUBTLE));
        statusLabel.setForeground(INK_NAVY);
        statusBanner.add(statusLabel, BorderLayout.CENTER);

        bottomPanel.add(buttonPanel, BorderLayout.NORTH);
        bottomPanel.add(statusBanner, BorderLayout.SOUTH);
        return bottomPanel;
    }

    private void configureTable() {
        staffTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        staffTable.setFillsViewportHeight(true);
        staffTable.setRowHeight(TABLE_ROW_HEIGHT);
        staffTable.setGridColor(STROKE_GRID);
        staffTable.setShowHorizontalLines(true);
        staffTable.setShowVerticalLines(false);
        staffTable.getTableHeader().setReorderingAllowed(false);
        staffTable.getTableHeader().setFont(staffTable.getTableHeader().getFont().deriveFont(Font.BOLD));
        staffTable.getAccessibleContext().setAccessibleName("Staff Roster Table");
        staffTable.getAccessibleContext().setAccessibleDescription(
            "Lists staff ID, name, role, department, salary, and bonus in " + CURRENCY
        );

        DefaultTableCellRenderer numericRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 10));
                return this;
            }
        };

        TableColumnModel columnModel = staffTable.getColumnModel();
        columnModel.getColumn(COL_ID).setPreferredWidth(76);
        columnModel.getColumn(COL_NAME).setPreferredWidth(135);
        columnModel.getColumn(COL_ROLE).setPreferredWidth(85);
        columnModel.getColumn(COL_DEPARTMENT).setPreferredWidth(105);
        columnModel.getColumn(COL_SALARY).setPreferredWidth(115);
        columnModel.getColumn(COL_BONUS).setPreferredWidth(105);
        columnModel.getColumn(COL_SALARY).setCellRenderer(numericRenderer);
        columnModel.getColumn(COL_BONUS).setCellRenderer(numericRenderer);
    }

    private void wireLiveListeners() {
        DocumentListener previewListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateLivePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateLivePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateLivePreview();
            }
        };

        salaryField.getDocument().addDocumentListener(previewListener);
        bonusField.getDocument().addDocumentListener(previewListener);
        roleCombo.addActionListener(e -> updateLivePreview());
        staffTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateLivePreview();
            }
        });

        filterField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshTable();
            }
        });
    }

    private void styleField(JTextField field, String accessibleName, String tooltip) {
        field.getAccessibleContext().setAccessibleName(accessibleName);
        field.setToolTipText(tooltip);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(STROKE_SUBTLE),
            BorderFactory.createEmptyBorder(5, 7, 5, 7)
        ));
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent input) {
        JLabel label = new JLabel(labelText);
        label.setForeground(INK_NAVY);
        label.setLabelFor(input);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0.0;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(input, gbc);
    }

    private JButton createActionButton(String text, int mnemonic, boolean primary) {
        JButton button = new JButton(text);
        button.setMnemonic(mnemonic);
        button.setFocusPainted(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFont(button.getFont().deriveFont(Font.BOLD));

        Color restBg = primary ? INK_NAVY : SURFACE_WHITE;
        Color hoverBg = primary ? PRIMARY_HOVER : SECONDARY_HOVER;
        Color fg = primary ? Color.WHITE : INK_NAVY;

        button.setBackground(restBg);
        button.setForeground(fg);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(primary ? INK_NAVY : STROKE_SUBTLE),
            BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));

        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(hoverBg);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(restBg);
            }
        });
        return button;
    }

    private JButton createUtilityButton(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFont(button.getFont().deriveFont(Font.PLAIN, 11.5f));
        button.setBackground(CANVAS_BG);
        button.setForeground(INK_NAVY);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(STROKE_SUBTLE),
            BorderFactory.createEmptyBorder(4, 9, 4, 9)
        ));

        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (button.isEnabled()) {
                    button.setBackground(SECONDARY_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(CANVAS_BG);
            }
        });
        return button;
    }

    private Border createSurfaceBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(STROKE_SUBTLE),
            BorderFactory.createEmptyBorder(11, 12, 11, 12)
        );
    }

    private Border createStatusBorder(Color lineColor) {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(lineColor),
            BorderFactory.createEmptyBorder(7, 10, 7, 10)
        );
    }

    private void seedInitialStaff() {
        staff.add(new Employee("EMP-001", "Amina Bello", "Accountant", "Finance", 40000.00, 0.00));
        staff.add(new Employee("EMP-002", "Chidi Okafor", "Software Engineer", "Engineering", 80000.00, 20000.00));
        staff.add(new Manager("MGR-001", "Ngozi Eze", "Engineering Manager", "Engineering", 100000.00, 0.00));
    }

    private void refreshTable() {
        String query = filterField.getText().trim().toLowerCase(Locale.US);
        int selectedModelIndex = getSelectedStaffIndex();

        visibleIndices.clear();
        tableModel.setRowCount(0);

        int restoredVisibleRow = -1;
        for (int i = 0; i < staff.size(); i++) {
            Employee member = staff.get(i);
            if (!matchesFilter(member, query)) {
                continue;
            }
            if (i == selectedModelIndex) {
                restoredVisibleRow = visibleIndices.size();
            }
            visibleIndices.add(i);
            tableModel.addRow(new Object[] {
                member.getId(),
                member.getName(),
                member.getStatus(),
                member.getDepartment(),
                formatMoney(member.getSalary()),
                formatMoney(member.getBonus())
            });
        }

        if (restoredVisibleRow >= 0) {
            staffTable.setRowSelectionInterval(restoredVisibleRow, restoredVisibleRow);
        }
    }

    private boolean matchesFilter(Employee member, String query) {
        if (query.isEmpty()) {
            return true;
        }
        return member.getId().toLowerCase(Locale.US).contains(query)
            || member.getName().toLowerCase(Locale.US).contains(query)
            || member.getStatus().toLowerCase(Locale.US).contains(query)
            || member.getDepartment().toLowerCase(Locale.US).contains(query);
    }

    private int getSelectedStaffIndex() {
        int viewRow = staffTable.getSelectedRow();
        if (viewRow < 0 || viewRow >= visibleIndices.size()) {
            return -1;
        }
        return visibleIndices.get(viewRow);
    }

    private void updateHeaderStats() {
        double totalBasePlusBonus = 0.0;
        for (Employee member : staff) {
            totalBasePlusBonus += member.getSalary();
            totalBasePlusBonus += member.getBonus();
        }
        String unit = staff.size() == 1 ? "staff member" : "staff members";
        headerStatsLabel.setText(staff.size() + " " + unit + "  |  Roster Gross: " + CURRENCY + " " + formatMoney(totalBasePlusBonus));
    }

    private void showEmptyPayslipPrompt() {
        payslipArea.setText(
            "No payslips generated yet." + System.lineSeparator()
                + "Select Run Payroll to generate payslips for " + staff.size() + " staff members."
        );
        payslipArea.setCaretPosition(0);
    }

    private void updateLivePreview() {
        int selectedIndex = getSelectedStaffIndex();
        if (selectedIndex >= 0) {
            Employee selected = staff.get(selectedIndex);
            double maxAllowed = selected.getSalary() * (1.0 + Employee.MAX_RAISE_RATE);
            previewHintLabel.setText(
                selected.getName() + " max +25% salary: " + CURRENCY + " " + formatMoney(maxAllowed)
            );
        } else {
            previewHintLabel.setText("Select a table row to inspect its 25% raise ceiling");
        }

        String salaryText = salaryField.getText().trim();
        String bonusText = bonusField.getText().trim();
        if (salaryText.isEmpty()) {
            previewRateLabel.setText("Enter Base Salary and Bonus to preview tax");
            previewAmountsLabel.setText("Bracket tier and net estimate update live");
            return;
        }

        try {
            double salary = Double.parseDouble(salaryText);
            double bonus = bonusText.isEmpty() ? 0.0 : Double.parseDouble(bonusText);
            Object selectedRole = roleCombo.getSelectedItem();
            String status = selectedRole == null ? ROLE_EMPLOYEE : selectedRole.toString();

            double gross = salary + bonus;
            double rate = TaxCalculator.rateFor(gross, status);
            double tax = gross * rate;
            double net = gross - tax;

            int pct = (int) Math.round(rate * 100.0);
            String tierNote = status.equals(ROLE_MANAGER) ? "includes +5% Manager surcharge" : "standard bracket";
            previewRateLabel.setText(pct + "% illustrative rate (" + tierNote + ")");
            previewAmountsLabel.setText(
                "Gross " + formatMoney(gross) + " | Tax " + formatMoney(tax) + " | Net " + formatMoney(net)
            );
        } catch (IllegalArgumentException ex) {
            // Covers both NumberFormatException during typing and negative/non-finite TaxCalculator inputs.
            previewRateLabel.setText("Waiting for valid non-negative numbers");
            previewAmountsLabel.setText("Tax and net estimate appear once amounts are valid");
        }
    }

    private void handleFillSample() {
        String[] sample = SAMPLE_PRESETS[presetCursor % SAMPLE_PRESETS.length];
        presetCursor++;

        idField.setText(sample[0]);
        nameField.setText(sample[1]);
        jobTitleField.setText(sample[2]);
        departmentField.setText(sample[3]);
        roleCombo.setSelectedItem(sample[4]);
        salaryField.setText(sample[5]);
        bonusField.setText(sample[6]);
        setNeutralStatus("Loaded sample preset for " + sample[1] + ". Edit any field or click Add Staff.");
    }

    private void handleQuickRaise(double raiseRate) {
        int selectedIndex = getSelectedStaffIndex();
        if (selectedIndex < 0) {
            setErrorStatus("Select a staff row in the Staff Roster table first, then choose a quick raise.");
            staffTable.requestFocusInWindow();
            return;
        }
        Employee selected = staff.get(selectedIndex);
        double suggested = selected.getSalary() * (1.0 + raiseRate);
        salaryField.setText(formatMoney(suggested));
        salaryField.requestFocusInWindow();
        int pct = (int) Math.round(raiseRate * 100.0);
        setNeutralStatus(
            "Filled Base Salary with +" + pct + "% for " + selected.getName()
                + " (" + CURRENCY + " " + formatMoney(suggested) + "). Click Update Salary to apply."
        );
    }

    private void handleAddStaff() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String jobTitle = jobTitleField.getText().trim();
        String department = departmentField.getText().trim();
        Object selectedRole = roleCombo.getSelectedItem();
        String role = selectedRole == null ? ROLE_EMPLOYEE : selectedRole.toString();

        double salary;
        try {
            salary = Double.parseDouble(salaryField.getText().trim());
        } catch (NumberFormatException ex) {
            setErrorStatus("Enter a valid number for Base Salary (such as 85000).");
            salaryField.requestFocusInWindow();
            return;
        }

        double bonus;
        try {
            bonus = Double.parseDouble(bonusField.getText().trim());
        } catch (NumberFormatException ex) {
            setErrorStatus("Enter a valid number of 0 or higher for Bonus.");
            bonusField.requestFocusInWindow();
            return;
        }

        try {
            Employee member = role.equals(ROLE_MANAGER)
                ? new Manager(id, name, jobTitle, department, salary, bonus)
                : new Employee(id, name, jobTitle, department, salary, bonus);

            staff.add(member);
            refreshTable();
            updateHeaderStats();
            clearForm();
            setSuccessStatus("Added " + member.getStatus() + " " + member.getName() + ".");
        } catch (IllegalArgumentException ex) {
            setErrorStatus(ex.getMessage());
        }
    }

    private void handleUpdateSalary() {
        int selectedIndex = getSelectedStaffIndex();
        if (selectedIndex < 0) {
            setErrorStatus("Select a staff row in the Staff Roster table first, then click Update Salary.");
            staffTable.requestFocusInWindow();
            return;
        }

        double newSalary;
        try {
            newSalary = Double.parseDouble(salaryField.getText().trim());
        } catch (NumberFormatException ex) {
            setErrorStatus("Enter a valid number for Base Salary (such as 120000).");
            salaryField.requestFocusInWindow();
            return;
        }

        Employee selected = staff.get(selectedIndex);
        try {
            selected.setSalary(newSalary);
            refreshTable();
            updateHeaderStats();
            updateLivePreview();
            setSuccessStatus(
                "Updated salary for " + selected.getName() + " to " + CURRENCY + " " + formatMoney(selected.getSalary()) + "."
            );
        } catch (IllegalArgumentException ex) {
            setErrorStatus(ex.getMessage());
            salaryField.requestFocusInWindow();
        }
    }

    private void handleRunPayroll() {
        try {
            List<Payslip> payslips = payrollService.run(staff);
            StringBuilder sb = new StringBuilder();
            double totalGross = 0.0;
            double totalTax = 0.0;
            double totalNet = 0.0;

            for (int i = 0; i < payslips.size(); i++) {
                Payslip slip = payslips.get(i);
                totalGross += slip.gross();
                totalTax += slip.tax();
                totalNet += slip.net();

                if (i > 0) {
                    sb.append(System.lineSeparator()).append("--------------------------------").append(System.lineSeparator());
                }
                sb.append(slip.format());
            }

            payslipArea.setText(sb.toString());
            payslipArea.setCaretPosition(0);
            copyPayslipsButton.setEnabled(true);

            summaryTotalsLabel.setText(
                "Gross " + formatMoney(totalGross)
                    + "  |  Tax " + formatMoney(totalTax)
                    + "  |  Net " + formatMoney(totalNet)
            );
            splitRatioBar.setValues(totalNet, totalTax);

            String unit = payslips.size() == 1 ? "staff member" : "staff members";
            setSuccessStatus("Payroll completed for " + payslips.size() + " " + unit + ".");
        } catch (IllegalArgumentException ex) {
            setErrorStatus(ex.getMessage());
        }
    }

    private void handleCopyPayslips() {
        String text = payslipArea.getText();
        if (text == null || text.isBlank()) {
            setErrorStatus("Run Payroll first before copying payslips.");
            return;
        }
        StringSelection selection = new StringSelection(text);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
        setSuccessStatus("Copied payslips to clipboard.");
    }

    private void clearForm() {
        idField.setText("");
        nameField.setText("");
        jobTitleField.setText("");
        departmentField.setText("");
        salaryField.setText("");
        bonusField.setText("");
        roleCombo.setSelectedItem(ROLE_EMPLOYEE);
        updateLivePreview();
    }

    private void setNeutralStatus(String message) {
        statusBanner.setBackground(STATUS_NEUTRAL_BG);
        statusBanner.setBorder(createStatusBorder(STROKE_SUBTLE));
        statusLabel.setForeground(INK_NAVY);
        statusLabel.setText(message);
    }

    private void setErrorStatus(String message) {
        statusBanner.setBackground(STATUS_ERROR_BG);
        statusBanner.setBorder(createStatusBorder(STATUS_ERROR_FG));
        statusLabel.setForeground(STATUS_ERROR_FG);
        statusLabel.setText("Error: " + message);
        statusFlashTimer.restart();
    }

    private void setSuccessStatus(String message) {
        statusBanner.setBackground(STATUS_SUCCESS_BG);
        statusBanner.setBorder(createStatusBorder(STATUS_SUCCESS_FG));
        statusLabel.setForeground(STATUS_SUCCESS_FG);
        statusLabel.setText("Done: " + message);
        statusFlashTimer.restart();
    }

    private static String formatMoney(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    /**
     * Compact proportional bar displaying Net Pay vs. Illustrative Tax share.
     */
    private static final class SplitRatioBar extends JPanel {
        private double netAmount;
        private double taxAmount;

        private SplitRatioBar() {
            setPreferredSize(new Dimension(120, 8));
            setOpaque(false);
        }

        private void setValues(double netAmount, double taxAmount) {
            this.netAmount = netAmount;
            this.taxAmount = taxAmount;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth();
                int height = getHeight();
                double total = netAmount + taxAmount;

                g2.setColor(STROKE_GRID);
                g2.fillRect(0, 0, width, height);

                if (total > 0.0 && width > 0) {
                    int netWidth = (int) Math.round((netAmount / total) * width);
                    g2.setColor(NET_TEAL);
                    g2.fillRect(0, 0, netWidth, height);

                    g2.setColor(TAX_AMBER);
                    g2.fillRect(netWidth, 0, Math.max(0, width - netWidth), height);
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
