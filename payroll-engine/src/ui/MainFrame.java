package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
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
 * Main window: staff form, roster table, tax preview and payslip output.
 * Holds no payroll rules; it calls the model setters and the services.
 */
public class MainFrame extends JFrame {
    private static final String CURRENCY = "NGN";
    private static final String ROLE_EMPLOYEE = "Employee";
    private static final String ROLE_MANAGER = "Manager";

    private static final int MIN_WIDTH = 900;
    private static final int MIN_HEIGHT = 560;
    private static final int INITIAL_WIDTH = 1100;
    private static final int INITIAL_HEIGHT = 660;

    private static final int FIELD_COLUMNS = 15;
    private static final int FILTER_COLUMNS = 14;
    private static final int PAYSLIP_ROWS = 9;
    private static final int PAYSLIP_COLUMNS = 38;
    private static final int TABLE_ROW_HEIGHT = 24;

    private static final int COL_ID = 0;
    private static final int COL_NAME = 1;
    private static final int COL_ROLE = 2;
    private static final int COL_DEPARTMENT = 3;
    private static final int COL_SALARY = 4;
    private static final int COL_BONUS = 5;

    private static final double QUICK_RAISE_SMALL = 0.10;

    private static final Color BACKGROUND = new Color(240, 242, 245);
    private static final Color PANEL = Color.WHITE;
    private static final Color BORDER = new Color(205, 210, 218);
    private static final Color GRID_LINE = new Color(228, 231, 236);
    private static final Color TEXT = new Color(30, 34, 40);
    private static final Color TEXT_MUTED = new Color(90, 97, 108);
    private static final Color ERROR_TEXT = new Color(176, 32, 32);
    private static final Color SUCCESS_TEXT = new Color(20, 110, 60);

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

    private final JLabel rosterCountLabel = new JLabel();
    private final JLabel previewRateLabel = new JLabel();
    private final JLabel previewAmountsLabel = new JLabel();
    private final JLabel previewCapLabel = new JLabel();

    private final JLabel totalsLabel = new JLabel("Totals appear after you run payroll.");
    private final JButton copyPayslipsButton = new JButton("Copy Payslips");
    private final JTextArea payslipArea = new JTextArea(PAYSLIP_ROWS, PAYSLIP_COLUMNS);

    private final JLabel statusLabel = new JLabel(" ");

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

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(root);

        root.add(buildLeftColumn(), BorderLayout.WEST);

        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildRosterPanel(), buildPayslipPanel());
        centerSplit.setResizeWeight(0.5);
        centerSplit.setBorder(null);
        centerSplit.setOpaque(false);
        root.add(centerSplit, BorderLayout.CENTER);

        root.add(buildBottomBar(), BorderLayout.SOUTH);

        wireListeners();
        seedInitialStaff();
        refreshTable();
        updateRosterCount();
        payslipArea.setText("No payslips yet. Click Run Payroll to make one for each person in the roster.");
        updatePreview();
        setNeutralStatus("Tax rates in this app are illustrative and do not follow any real tax law.");
    }

    private JPanel buildLeftColumn() {
        JPanel column = new JPanel(new BorderLayout(0, 10));
        column.setOpaque(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(PANEL);
        form.setBorder(panelBorder());

        roleCombo.getAccessibleContext().setAccessibleName("Role");
        roleCombo.setToolTipText("Managers pay an extra 5% on top of their bracket");
        setHelp(idField, "Staff ID", "For example, EMP-004");
        setHelp(nameField, "Name", "Full name");
        setHelp(jobTitleField, "Job title", "For example, Product Analyst");
        setHelp(departmentField, "Department", "For example, Finance");
        setHelp(salaryField, "Base salary in " + CURRENCY, "Must be more than 0");
        setHelp(bonusField, "Bonus in " + CURRENCY, "0 or more");

        JButton sampleButton = new JButton("Fill Sample");
        sampleButton.setMnemonic(KeyEvent.VK_F);
        sampleButton.setToolTipText("Put one of three example records in the form");
        sampleButton.addActionListener(e -> handleFillSample());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 0, 4, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(sectionTitle("Staff details"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        form.add(sampleButton, gbc);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 1;
        addFormRow(form, gbc, row++, "ID:", idField);
        addFormRow(form, gbc, row++, "Name:", nameField);
        addFormRow(form, gbc, row++, "Job title:", jobTitleField);
        addFormRow(form, gbc, row++, "Department:", departmentField);
        addFormRow(form, gbc, row++, "Role:", roleCombo);
        addFormRow(form, gbc, row++, "Base salary (" + CURRENCY + "):", salaryField);
        addFormRow(form, gbc, row++, "Bonus (" + CURRENCY + "):", bonusField);

        JPanel preview = new JPanel(new GridLayout(0, 1, 0, 3));
        preview.setBackground(PANEL);
        preview.setBorder(panelBorder());
        previewAmountsLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        previewCapLabel.setForeground(TEXT_MUTED);
        preview.add(sectionTitle("Tax preview"));
        preview.add(previewRateLabel);
        preview.add(previewAmountsLabel);
        preview.add(previewCapLabel);

        column.add(form, BorderLayout.CENTER);
        column.add(preview, BorderLayout.SOUTH);
        return column;
    }

    private JPanel buildRosterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(PANEL);
        panel.setBorder(panelBorder());

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setDisplayedMnemonic(KeyEvent.VK_I);
        filterLabel.setLabelFor(filterField);
        setHelp(filterField, "Filter roster", "Matches ID, name, role or department");

        rosterCountLabel.setForeground(TEXT_MUTED);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(sectionTitle("Staff roster"));
        left.add(filterLabel);
        left.add(filterField);
        left.add(rosterCountLabel);

        JButton raise10Button = new JButton("+10% Raise");
        raise10Button.setToolTipText("Put the selected person's salary plus 10% into Base salary");
        raise10Button.addActionListener(e -> handleQuickRaise(QUICK_RAISE_SMALL));

        JButton raiseMaxButton = new JButton("+25% Max");
        raiseMaxButton.setToolTipText("Put the selected person's salary plus 25% (the cap) into Base salary");
        raiseMaxButton.addActionListener(e -> handleQuickRaise(Employee.MAX_RAISE_RATE));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        right.add(raise10Button);
        right.add(raiseMaxButton);

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        JScrollPane tableScroll = new JScrollPane(staffTable);
        tableScroll.getViewport().setBackground(PANEL);
        tableScroll.setBorder(BorderFactory.createLineBorder(GRID_LINE));

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(tableScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildPayslipPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(PANEL);
        panel.setBorder(panelBorder());

        copyPayslipsButton.setMnemonic(KeyEvent.VK_C);
        copyPayslipsButton.setEnabled(false);
        copyPayslipsButton.setToolTipText("Copy the payslip text to the clipboard");
        copyPayslipsButton.addActionListener(e -> handleCopyPayslips());

        totalsLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        totalsLabel.setForeground(TEXT_MUTED);

        JPanel header = new JPanel(new BorderLayout(8, 4));
        header.setOpaque(false);
        header.add(sectionTitle("Payslips (" + CURRENCY + ")"), BorderLayout.WEST);
        header.add(copyPayslipsButton, BorderLayout.EAST);
        header.add(totalsLabel, BorderLayout.SOUTH);

        payslipArea.setEditable(false);
        payslipArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        payslipArea.setMargin(new Insets(8, 10, 8, 10));
        payslipArea.getAccessibleContext().setAccessibleName("Payslips");

        JScrollPane scroll = new JScrollPane(payslipArea);
        scroll.setBorder(BorderFactory.createLineBorder(GRID_LINE));

        panel.add(header, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildBottomBar() {
        JButton addButton = new JButton("Add Staff");
        addButton.setMnemonic(KeyEvent.VK_A);
        addButton.setToolTipText("Add the person in the form to the roster (Alt+A)");
        addButton.addActionListener(e -> handleAddStaff());

        JButton updateSalaryButton = new JButton("Update Salary");
        updateSalaryButton.setMnemonic(KeyEvent.VK_U);
        updateSalaryButton.setToolTipText("Set the selected person's salary to Base salary (Alt+U)");
        updateSalaryButton.addActionListener(e -> handleUpdateSalary());

        JButton runPayrollButton = new JButton("Run Payroll");
        runPayrollButton.setMnemonic(KeyEvent.VK_R);
        runPayrollButton.setFont(runPayrollButton.getFont().deriveFont(Font.BOLD));
        runPayrollButton.setToolTipText("Work out gross, tax and net pay for everyone (Alt+R)");
        runPayrollButton.addActionListener(e -> handleRunPayroll());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(addButton);
        buttons.add(updateSalaryButton);
        buttons.add(runPayrollButton);

        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(PANEL);
        statusPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        statusPanel.add(statusLabel, BorderLayout.CENTER);

        JPanel bar = new JPanel(new BorderLayout(0, 8));
        bar.setOpaque(false);
        bar.add(buttons, BorderLayout.NORTH);
        bar.add(statusPanel, BorderLayout.SOUTH);
        return bar;
    }

    private void configureTable() {
        staffTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        staffTable.setFillsViewportHeight(true);
        staffTable.setRowHeight(TABLE_ROW_HEIGHT);
        staffTable.setGridColor(GRID_LINE);
        staffTable.setShowVerticalLines(false);
        staffTable.getTableHeader().setReorderingAllowed(false);
        staffTable.getAccessibleContext().setAccessibleName("Staff roster");

        DefaultTableCellRenderer moneyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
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
        columnModel.getColumn(COL_SALARY).setCellRenderer(moneyRenderer);
        columnModel.getColumn(COL_BONUS).setCellRenderer(moneyRenderer);
    }

    private void wireListeners() {
        salaryField.getDocument().addDocumentListener(onChange(this::updatePreview));
        bonusField.getDocument().addDocumentListener(onChange(this::updatePreview));
        roleCombo.addActionListener(e -> updatePreview());
        staffTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updatePreview();
            }
        });
        filterField.getDocument().addDocumentListener(onChange(this::refreshTable));
    }

    private static DocumentListener onChange(Runnable action) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        };
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setForeground(TEXT);
        return label;
    }

    private void setHelp(JTextField field, String accessibleName, String tooltip) {
        field.getAccessibleContext().setAccessibleName(accessibleName);
        field.setToolTipText(tooltip);
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent input) {
        JLabel label = new JLabel(labelText);
        label.setLabelFor(input);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(input, gbc);
    }

    private Border panelBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)
        );
    }

    private void seedInitialStaff() {
        staff.add(new Employee("EMP-001", "Amina Bello", "Accountant", "Finance", 40000.00, 0.00));
        staff.add(new Employee("EMP-002", "Chidi Okafor", "Software Engineer", "Engineering", 80000.00, 20000.00));
        staff.add(new Manager("MGR-001", "Ngozi Eze", "Engineering Manager", "Engineering", 100000.00, 0.00));
    }

    private void refreshTable() {
        String query = filterField.getText().trim().toLowerCase(Locale.US);
        int selectedIndex = getSelectedStaffIndex();

        visibleIndices.clear();
        tableModel.setRowCount(0);

        int rowToReselect = -1;
        for (int i = 0; i < staff.size(); i++) {
            Employee member = staff.get(i);
            if (!matchesFilter(member, query)) {
                continue;
            }
            if (i == selectedIndex) {
                rowToReselect = visibleIndices.size();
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

        if (rowToReselect >= 0) {
            staffTable.setRowSelectionInterval(rowToReselect, rowToReselect);
        }
        updateRosterCount();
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

    private void updateRosterCount() {
        if (visibleIndices.size() == staff.size()) {
            rosterCountLabel.setText(peopleCount(staff.size()));
        } else {
            rosterCountLabel.setText(visibleIndices.size() + " of " + staff.size() + " shown");
        }
    }

    private void updatePreview() {
        int selectedIndex = getSelectedStaffIndex();
        if (selectedIndex >= 0) {
            Employee selected = staff.get(selectedIndex);
            double cap = selected.getSalary() * (1.0 + Employee.MAX_RAISE_RATE);
            previewCapLabel.setText(selected.getName() + " can go up to " + formatMoney(cap) + " (25% cap)");
        } else {
            previewCapLabel.setText("Select a row to see its 25% raise cap");
        }

        String salaryText = salaryField.getText().trim();
        String bonusText = bonusField.getText().trim();
        if (salaryText.isEmpty()) {
            previewRateLabel.setText("Type a base salary to see the rate");
            previewAmountsLabel.setText(" ");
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

            String rateText = "Tax rate: " + Math.round(rate * 100.0) + "%";
            if (status.equals(ROLE_MANAGER)) {
                rateText += " (includes 5% manager surcharge)";
            }
            previewRateLabel.setText(rateText);
            previewAmountsLabel.setText(
                "Gross " + formatMoney(gross) + "  Tax " + formatMoney(tax) + "  Net " + formatMoney(net)
            );
        } catch (IllegalArgumentException ex) {
            // Catches NumberFormatException while typing and negative amounts rejected by TaxCalculator.
            previewRateLabel.setText("Salary and bonus need to be numbers of 0 or more");
            previewAmountsLabel.setText(" ");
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
        setNeutralStatus("Filled the form with " + sample[1] + ". Edit it or click Add Staff.");
    }

    private void handleQuickRaise(double raiseRate) {
        int selectedIndex = getSelectedStaffIndex();
        if (selectedIndex < 0) {
            setErrorStatus("Select someone in the roster first.");
            staffTable.requestFocusInWindow();
            return;
        }
        Employee selected = staff.get(selectedIndex);
        double suggested = selected.getSalary() * (1.0 + raiseRate);
        salaryField.setText(formatMoney(suggested));
        salaryField.requestFocusInWindow();
        setNeutralStatus(
            "Base salary set to " + formatMoney(suggested) + " for " + selected.getName()
                + ". Click Update Salary to save it."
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
            setErrorStatus("Base salary has to be a number, like 85000.");
            salaryField.requestFocusInWindow();
            return;
        }

        double bonus;
        try {
            bonus = Double.parseDouble(bonusField.getText().trim());
        } catch (NumberFormatException ex) {
            setErrorStatus("Bonus has to be a number. Use 0 for no bonus.");
            bonusField.requestFocusInWindow();
            return;
        }

        try {
            Employee member = role.equals(ROLE_MANAGER)
                ? new Manager(id, name, jobTitle, department, salary, bonus)
                : new Employee(id, name, jobTitle, department, salary, bonus);

            staff.add(member);
            refreshTable();
            clearForm();
            setSuccessStatus("Added " + member.getName() + " as " + member.getStatus() + ".");
        } catch (IllegalArgumentException ex) {
            setErrorStatus(ex.getMessage());
        }
    }

    private void handleUpdateSalary() {
        int selectedIndex = getSelectedStaffIndex();
        if (selectedIndex < 0) {
            setErrorStatus("Select someone in the roster, then click Update Salary.");
            staffTable.requestFocusInWindow();
            return;
        }

        double newSalary;
        try {
            newSalary = Double.parseDouble(salaryField.getText().trim());
        } catch (NumberFormatException ex) {
            setErrorStatus("Base salary has to be a number, like 120000.");
            salaryField.requestFocusInWindow();
            return;
        }

        Employee selected = staff.get(selectedIndex);
        try {
            selected.setSalary(newSalary);
            refreshTable();
            updatePreview();
            setSuccessStatus(selected.getName() + "'s salary is now " + formatMoney(selected.getSalary()) + ".");
        } catch (IllegalArgumentException ex) {
            setErrorStatus(ex.getMessage());
            salaryField.requestFocusInWindow();
        }
    }

    private void handleRunPayroll() {
        try {
            List<Payslip> payslips = payrollService.run(staff);
            StringBuilder text = new StringBuilder();
            double totalGross = 0.0;
            double totalTax = 0.0;
            double totalNet = 0.0;

            for (int i = 0; i < payslips.size(); i++) {
                Payslip slip = payslips.get(i);
                totalGross += slip.gross();
                totalTax += slip.tax();
                totalNet += slip.net();

                if (i > 0) {
                    text.append(System.lineSeparator()).append(System.lineSeparator());
                }
                text.append(slip.format());
            }

            payslipArea.setText(text.toString());
            payslipArea.setCaretPosition(0);
            copyPayslipsButton.setEnabled(true);
            totalsLabel.setText(
                "Total gross " + formatMoney(totalGross)
                    + ", tax " + formatMoney(totalTax)
                    + ", net " + formatMoney(totalNet)
            );
            setSuccessStatus("Ran payroll for " + peopleCount(payslips.size()) + ".");
        } catch (IllegalArgumentException ex) {
            setErrorStatus(ex.getMessage());
        }
    }

    private void handleCopyPayslips() {
        StringSelection selection = new StringSelection(payslipArea.getText());
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
        setSuccessStatus("Copied the payslips to the clipboard.");
    }

    private void clearForm() {
        idField.setText("");
        nameField.setText("");
        jobTitleField.setText("");
        departmentField.setText("");
        salaryField.setText("");
        bonusField.setText("");
        roleCombo.setSelectedItem(ROLE_EMPLOYEE);
    }

    private void setNeutralStatus(String message) {
        statusLabel.setForeground(TEXT);
        statusLabel.setText(message);
    }

    private void setErrorStatus(String message) {
        statusLabel.setForeground(ERROR_TEXT);
        statusLabel.setText("Error: " + message);
    }

    private void setSuccessStatus(String message) {
        statusLabel.setForeground(SUCCESS_TEXT);
        statusLabel.setText(message);
    }

    private static String peopleCount(int count) {
        return count == 1 ? "1 person" : count + " people";
    }

    private static String formatMoney(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }
}
