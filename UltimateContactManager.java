import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

class Contact implements Serializable {
    private static final long serialVersionUID = 1L;

    String name;
    String phone;
    String email;
    String company;
    String dob;
    String relation;
    boolean favorite;

    Contact(String name, String phone, String email, String company, String dob, String relation, boolean favorite) {
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.company = company;
        this.dob = dob;
        this.relation = relation;
        this.favorite = favorite;
    }
}

@SuppressWarnings({"serial", "this-escape"})
public class UltimateContactManager extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String DATA_FILE = "contacts.dat";
    private static final String CSV_FILE = "contacts.csv";
    private static final String BACKUP_FILE = "contacts_backup.dat";
    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    private static final Color APP_BACKGROUND = new Color(238, 242, 247);
    private static final Color PANEL_BACKGROUND = Color.WHITE;
    private static final Color PRIMARY = new Color(25, 118, 210);
    private static final Color PRIMARY_DARK = new Color(18, 67, 112);
    private static final Color SUCCESS = new Color(30, 132, 73);
    private static final Color DANGER = new Color(196, 57, 57);
    private static final Color ACCENT = new Color(204, 110, 38);
    private static final Color MUTED = new Color(92, 104, 118);
    private static final Color TEXT = new Color(33, 43, 54);
    private static final Color BORDER = new Color(207, 216, 226);
    private static final Color TABLE_HEADER = new Color(221, 232, 244);

    private List<Contact> contacts = new ArrayList<>();
    private List<Contact> displayedContacts = new ArrayList<>();
    private final Object dataLock = new Object();
    private AutoSaveThread autoSaveThread;

    private JTextField nameField, phoneField, emailField, companyField, searchField;
    private JComboBox<String> relationBox, monthBox;
    private JCheckBox favoriteBox;
    private JTable contactTable;
    private DefaultTableModel tableModel;
    private JSpinner daySpinner, yearSpinner;
    private JLabel totalLabel, visibleLabel;

    public UltimateContactManager() {
        applyLookAndFeel();
        setTitle("Contact Manager");
        setSize(1280, 760);
        setMinimumSize(new Dimension(1120, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBackground(APP_BACKGROUND);
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        setContentPane(root);

        root.add(createHeaderPanel(), BorderLayout.NORTH);
        root.add(createFormPanel(), BorderLayout.WEST);
        root.add(createDirectoryPanel(), BorderLayout.CENTER);
        root.add(createActionPanel(), BorderLayout.EAST);
        root.add(createStatusPanel(), BorderLayout.SOUTH);

        loadContacts();
        refreshTable(contacts);
        startAutoSaveThread();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                stopAutoSaveThread();
                saveContacts();
            }
        });
    }

    private void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
    }

    private JPanel createHeaderPanel() {
        GradientPanel header = new GradientPanel(PRIMARY_DARK, new Color(38, 139, 154));
        header.setLayout(new BorderLayout(18, 8));
        header.setBorder(new EmptyBorder(22, 26, 22, 26));

        JPanel textPanel = transparentPanel(new GridLayout(3, 1, 0, 3));
        addAll(textPanel,
                createLabel("JAVA PROJECT", Font.BOLD, 12, new Color(230, 245, 250)),
                createLabel("Contact Manager", Font.BOLD, 30, Color.WHITE),
                createLabel("Add, update, search, save, and export contact details.", Font.PLAIN, 14, new Color(225, 239, 246)));

        totalLabel = new JLabel("Total: 0", SwingConstants.CENTER);
        totalLabel.setOpaque(true);
        totalLabel.setBackground(new Color(255, 255, 255, 42));
        totalLabel.setForeground(Color.WHITE);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        totalLabel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(255, 255, 255, 90), 1, true),
                new EmptyBorder(12, 22, 12, 22)
        ));
        totalLabel.setPreferredSize(new Dimension(150, 52));

        header.add(textPanel, BorderLayout.CENTER);
        header.add(totalLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel createFormPanel() {
        JPanel formPanel = createCardPanel("Contact Form");
        formPanel.setPreferredSize(new Dimension(350, 0));
        formPanel.setLayout(new GridBagLayout());

        nameField = createTextField();
        phoneField = createTextField();
        emailField = createTextField();
        companyField = createTextField();
        relationBox = createComboBox(new String[]{"Family", "Friend", "Work", "Business", "Other"});
        favoriteBox = new JCheckBox("Mark as favorite");
        favoriteBox.setOpaque(false);
        favoriteBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        daySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 31, 1));
        monthBox = createComboBox(MONTHS);
        yearSpinner = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 1900, 2100, 1));

        JPanel dobPanel = transparentPanel(new GridLayout(1, 3, 6, 0));
        addAll(dobPanel, daySpinner, monthBox, yearSpinner);

        addFormRow(formPanel, 0, "Name *", nameField);
        addFormRow(formPanel, 1, "Phone *", phoneField);
        addFormRow(formPanel, 2, "Email", emailField);
        addFormRow(formPanel, 3, "Company", companyField);
        addFormRow(formPanel, 4, "Date of Birth", dobPanel);
        addFormRow(formPanel, 5, "Relation", relationBox);
        addFormRow(formPanel, 6, "", favoriteBox);

        JPanel buttonPanel = transparentPanel(new GridLayout(4, 1, 0, 10));
        addAll(buttonPanel,
                createButton("Add Contact", SUCCESS, e -> addContact()),
                createButton("Update Contact", PRIMARY, e -> updateContact()),
                createButton("Delete Contact", DANGER, e -> deleteContact()),
                createButton("Clear Form", MUTED, e -> clearForm()));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 7;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(14, 0, 0, 0);
        formPanel.add(buttonPanel, gbc);

        gbc.gridy = 8;
        gbc.weighty = 1;
        formPanel.add(new JLabel(), gbc);

        return formPanel;
    }

    private JPanel createDirectoryPanel() {
        JPanel panel = createCardPanel("Saved Contacts");
        panel.setLayout(new BorderLayout(0, 12));
        panel.add(createLabel("Select a contact from the table to update or delete it.", Font.PLAIN, 13, MUTED), BorderLayout.NORTH);
        panel.add(createTablePanel(), BorderLayout.CENTER);
        return panel;
    }

    private JScrollPane createTablePanel() {
        tableModel = new DefaultTableModel(
                new String[]{"Name", "Phone", "Email", "Company", "DOB", "Relation", "Favorite"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        contactTable = new JTable(tableModel);
        contactTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        contactTable.setRowHeight(34);
        contactTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        contactTable.setShowGrid(false);
        contactTable.setIntercellSpacing(new Dimension(0, 0));
        contactTable.setSelectionBackground(new Color(206, 225, 245));
        contactTable.setSelectionForeground(new Color(25, 38, 52));
        contactTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedContact();
            }
        });

        JTableHeader header = contactTable.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(TABLE_HEADER);
        header.setForeground(new Color(35, 45, 58));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));

        JScrollPane scrollPane = new JScrollPane(contactTable);
        scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(0, 0, 0, 0)
        ));
        scrollPane.getViewport().setBackground(PANEL_BACKGROUND);
        return scrollPane;
    }

    private JPanel createActionPanel() {
        JPanel actionPanel = createCardPanel("Options");
        actionPanel.setPreferredSize(new Dimension(260, 0));
        actionPanel.setLayout(new GridBagLayout());

        searchField = createTextField();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        JLabel searchLabel = createFieldLabel("Search contacts");
        actionPanel.add(searchLabel, gbc);
        gbc.gridy = 1;
        actionPanel.add(searchField, gbc);
        addActionButton(actionPanel, gbc, 2, "Search", PRIMARY, e -> searchContacts());
        addActionButton(actionPanel, gbc, 3, "Show All", MUTED, e -> refreshTable(contacts));
        gbc.gridy = 4;
        gbc.insets = new Insets(14, 0, 8, 0);
        actionPanel.add(createSectionLabel("File"), gbc);
        gbc.insets = new Insets(0, 0, 8, 0);
        addActionButton(actionPanel, gbc, 5, "Export CSV", PRIMARY, e -> exportCSV());
        addActionButton(actionPanel, gbc, 6, "Import CSV", PRIMARY, e -> importCSV());
        addActionButton(actionPanel, gbc, 7, "Backup", SUCCESS, e -> backupContacts());
        gbc.gridy = 8;
        gbc.insets = new Insets(14, 0, 8, 0);
        actionPanel.add(createSectionLabel("Extra"), gbc);
        gbc.insets = new Insets(0, 0, 8, 0);
        addActionButton(actionPanel, gbc, 9, "Count Contacts", ACCENT, e -> showStats());
        addActionButton(actionPanel, gbc, 10, "Birthdays", DANGER, e -> showBirthdays());
        gbc.gridy = 11;
        gbc.weighty = 1;
        actionPanel.add(new JLabel(), gbc);

        return actionPanel;
    }

    private JPanel createStatusPanel() {
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        statusPanel.setOpaque(false);
        statusPanel.setBorder(new EmptyBorder(2, 4, 0, 4));

        visibleLabel = createLabel("Showing 0 contacts", Font.BOLD, 13, MUTED);

        addAll(statusPanel, visibleLabel, createLabel("Select a row before using update or delete.", Font.PLAIN, 13, MUTED));
        return statusPanel;
    }

    private JPanel createCardPanel(String title) {
        JPanel panel = new JPanel();
        panel.setBackground(PANEL_BACKGROUND);
        panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createTitledBorder(
                                new LineBorder(PANEL_BACKGROUND),
                                title,
                                0,
                                0,
                                new Font("Segoe UI", Font.BOLD, 16),
                                new Color(35, 45, 58)
                        ),
                        new EmptyBorder(8, 14, 14, 14)
                )
        ));
        return panel;
    }

    private void addFormRow(JPanel panel, int row, String labelText, java.awt.Component field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(4, 0, 4, 8);
        labelConstraints.weightx = 0;
        panel.add(createFieldLabel(labelText), labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(4, 0, 4, 0);
        fieldConstraints.weightx = 1;
        panel.add(field, fieldConstraints);
    }

    private JLabel createFieldLabel(String text) {
        return createLabel(text, Font.PLAIN, 13, TEXT);
    }

    private JLabel createSectionLabel(String text) {
        return createLabel(text.toUpperCase(Locale.ROOT), Font.BOLD, 12, MUTED);
    }

    private JLabel createLabel(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", style, size));
        label.setForeground(color);
        return label;
    }

    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(9, 10, 9, 10)
        ));
        return field;
    }

    private JComboBox<String> createComboBox(String[] items) {
        JComboBox<String> comboBox = new JComboBox<>(items);
        styleComboBox(comboBox);
        return comboBox;
    }

    private void styleComboBox(JComboBox<String> comboBox) {
        comboBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        comboBox.setBackground(Color.WHITE);
    }

    private JPanel transparentPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private void addAll(Container container, java.awt.Component... components) {
        for (java.awt.Component component : components) {
            container.add(component);
        }
    }

    private void addActionButton(JPanel panel, GridBagConstraints gbc, int row, String text, Color color, ActionListener action) {
        gbc.gridy = row;
        panel.add(createButton(text, color, action), gbc);
    }

    private JButton createButton(String text, Color background) {
        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setBackground(background);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setVerticalAlignment(SwingConstants.CENTER);
        button.setPreferredSize(new Dimension(190, 44));
        button.setMinimumSize(new Dimension(170, 44));
        button.setMargin(new Insets(8, 14, 8, 14));
        button.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(background.darker(), 1, true),
                new EmptyBorder(9, 14, 9, 14)
        ));
        button.setFocusPainted(false);
        button.setBorderPainted(true);
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                button.setBackground(background.darker());
                button.setForeground(Color.WHITE);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                button.setBackground(background);
                button.setForeground(Color.WHITE);
            }
        });
        return button;
    }

    private JButton createButton(String text, Color background, ActionListener action) {
        JButton button = createButton(text, background);
        button.addActionListener(action);
        return button;
    }

    private static class GradientPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Color start;
        private final Color end;

        GradientPanel(Color start, Color end) {
            this.start = start;
            this.end = end;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, start, getWidth(), getHeight(), end));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private void addContact() {
        if (!validateContactForm(-1)) {
            return;
        }

        synchronized (dataLock) {
            contacts.add(readContactFromForm());
        }
        saveContacts();
        refreshTable(contacts);
        clearForm();
        showInfo("Contact added successfully.");
    }

    private void updateContact() {
        int selectedIndex = getSelectedContactIndex();
        if (selectedIndex < 0) {
            showError("Please select a contact to update.");
            return;
        }
        if (!validateContactForm(selectedIndex)) {
            return;
        }

        synchronized (dataLock) {
            contacts.set(selectedIndex, readContactFromForm());
        }
        saveContacts();
        refreshTable(contacts);
        clearForm();
        showInfo("Contact updated successfully.");
    }

    private void deleteContact() {
        int selectedIndex = getSelectedContactIndex();
        if (selectedIndex < 0) {
            showError("Please select a contact to delete.");
            return;
        }

        if (JOptionPane.showConfirmDialog(this, "Delete selected contact?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            synchronized (dataLock) {
                contacts.remove(selectedIndex);
            }
            saveContacts();
            refreshTable(contacts);
            clearForm();
            showInfo("Contact deleted successfully.");
        }
    }

    private Contact readContactFromForm() {
        return new Contact(
                nameField.getText().trim(),
                phoneField.getText().trim(),
                emailField.getText().trim(),
                companyField.getText().trim(),
                getDOB(),
                (String) relationBox.getSelectedItem(),
                favoriteBox.isSelected()
        );
    }

    private boolean validateContactForm(int selectedIndex) {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        return !invalid(name.isEmpty(), "Name is required.")
                && !invalid(isDuplicateName(name, selectedIndex), "This name already exists.")
                && !invalid(phone.isEmpty(), "Phone is required.")
                && !invalid(!phone.matches("\\d{10}"), "Phone number must contain exactly 10 digits.")
                && !invalid(!isValidDOB(), "Please enter a valid date of birth.")
                && !invalid(!email.isEmpty() && !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"),
                "Please enter a valid email address.");
    }

    private boolean invalid(boolean condition, String message) {
        if (condition) {
            showError(message);
        }
        return condition;
    }

    private boolean isDuplicateName(String name, int selectedIndex) {
        for (int i = 0; i < contacts.size(); i++) {
            String existingName = contacts.get(i).name;
            if (i != selectedIndex && existingName != null && existingName.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private String getDOB() {
        return daySpinner.getValue() + "-" + monthBox.getSelectedItem() + "-" + yearSpinner.getValue();
    }

    private boolean isValidDOB() {
        try {
            LocalDate.of((Integer) yearSpinner.getValue(), monthBox.getSelectedIndex() + 1, (Integer) daySpinner.getValue());
            return true;
        } catch (DateTimeException ex) {
            return false;
        }
    }

    private void refreshTable(List<Contact> source) {
        displayedContacts = new ArrayList<>(source);
        tableModel.setRowCount(0);
        for (Contact contact : displayedContacts) {
            tableModel.addRow(new Object[]{
                    contact.name,
                    contact.phone,
                    contact.email,
                    contact.company,
                    contact.dob,
                    contact.relation,
                    contact.favorite ? "Yes" : "No"
            });
        }
        updateStatusLabels();
    }

    private void updateStatusLabels() {
        if (totalLabel != null) totalLabel.setText("Total: " + contacts.size());
        if (visibleLabel != null) visibleLabel.setText("Showing " + displayedContacts.size() + " of " + contacts.size() + " contacts");
    }

    private void loadSelectedContact() {
        int selectedRow = contactTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= displayedContacts.size()) {
            return;
        }

        Contact contact = displayedContacts.get(selectedRow);
        nameField.setText(contact.name);
        phoneField.setText(contact.phone);
        emailField.setText(contact.email);
        companyField.setText(contact.company);
        relationBox.setSelectedItem(contact.relation);
        favoriteBox.setSelected(contact.favorite);
        setDOB(contact.dob);
    }

    private int getSelectedContactIndex() {
        int selectedRow = contactTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= displayedContacts.size()) {
            return -1;
        }
        return contacts.indexOf(displayedContacts.get(selectedRow));
    }

    private void setDOB(String dob) {
        if (dob == null || dob.trim().isEmpty()) {
            return;
        }

        String[] parts = dob.split("-");
        if (parts.length != 3) {
            return;
        }

        try {
            daySpinner.setValue(Integer.parseInt(parts[0]));
            monthBox.setSelectedItem(parts[1]);
            yearSpinner.setValue(Integer.parseInt(parts[2]));
        } catch (NumberFormatException ignored) {
        }
    }

    private void clearForm() {
        for (JTextField field : new JTextField[]{nameField, phoneField, emailField, companyField}) field.setText("");
        relationBox.setSelectedIndex(0);
        favoriteBox.setSelected(false);
        daySpinner.setValue(1);
        monthBox.setSelectedIndex(0);
        yearSpinner.setValue(LocalDate.now().getYear());
        contactTable.clearSelection();
    }

    private void searchContacts() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            refreshTable(contacts);
            return;
        }

        List<Contact> results = new ArrayList<>();
        for (Contact contact : contacts) {
            if (containsIgnoreCase(contact.name, query)
                    || containsIgnoreCase(contact.phone, query)
                    || containsIgnoreCase(contact.email, query)
                    || containsIgnoreCase(contact.company, query)
                    || containsIgnoreCase(contact.relation, query)) {
                results.add(contact);
            }
        }
        refreshTable(results);
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void exportCSV() {
        try (PrintWriter writer = new PrintWriter(new BufferedWriter(new FileWriter(CSV_FILE)))) {
            writer.println("Name,Phone,Email,Company,DOB,Relation,Favorite");
            for (Contact contact : contacts) {
                writer.println(String.join(",", toCSV(contact.name), toCSV(contact.phone), toCSV(contact.email),
                        toCSV(contact.company), toCSV(contact.dob), toCSV(contact.relation), String.valueOf(contact.favorite)));
            }
            showInfo("Contacts exported to " + CSV_FILE);
        } catch (IOException ex) {
            showError("Export failed: " + ex.getMessage());
        }
    }

    private void importCSV() {
        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(CSV_FILE))) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine && line.toLowerCase(Locale.ROOT).startsWith("name,")) {
                    firstLine = false;
                    continue;
                }
                firstLine = false;

                List<String> values = parseCSVLine(line);
                if (values.size() >= 7) {
                    synchronized (dataLock) {
                        contacts.add(new Contact(values.get(0), values.get(1), values.get(2), values.get(3),
                                values.get(4), values.get(5), Boolean.parseBoolean(values.get(6))));
                    }
                    imported++;
                }
            }
            saveContacts();
            refreshTable(contacts);
            showInfo(imported + " contact(s) imported from " + CSV_FILE);
        } catch (IOException ex) {
            showError("Import failed. Make sure " + CSV_FILE + " exists. " + ex.getMessage());
        }
    }

    private String toCSV(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    private List<String> parseCSVLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (insideQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    insideQuotes = !insideQuotes;
                }
            } else if (ch == ',' && !insideQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        result.add(current.toString());
        return result;
    }

    private void backupContacts() {
        try (ObjectOutputStream output = new ObjectOutputStream(new FileOutputStream(BACKUP_FILE))) {
            output.writeObject(contacts);
            showInfo("Backup saved to " + BACKUP_FILE);
        } catch (IOException ex) {
            showError("Backup failed: " + ex.getMessage());
        }
    }

    private void showStats() {
        long favoriteCount = contacts.stream().filter(contact -> contact.favorite).count();
        long familyCount = contacts.stream().filter(contact -> "Family".equals(contact.relation)).count();
        long workCount = contacts.stream().filter(contact -> "Work".equals(contact.relation)).count();

        JOptionPane.showMessageDialog(this, "Total contacts: " + contacts.size()
                + "\nFavorites: " + favoriteCount
                + "\nFamily: " + familyCount
                + "\nWork: " + workCount, "Contact Count", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showBirthdays() {
        if (contacts.isEmpty()) {
            showInfo("No contacts saved yet.");
            return;
        }

        List<Contact> sorted = new ArrayList<>(contacts);
        sorted.sort(Comparator.comparingInt(contact -> daysUntilBirthday(contact.dob)));

        StringBuilder birthdays = new StringBuilder();
        for (Contact contact : sorted) {
            int days = daysUntilBirthday(contact.dob);
            birthdays.append(contact.name).append(" - ").append(contact.dob).append(" - ").append(birthdayText(days)).append("\n");
        }

        JOptionPane.showMessageDialog(this, birthdays.toString(), "Birthdays", JOptionPane.INFORMATION_MESSAGE);
    }

    private String birthdayText(int days) {
        return days == 0 ? "Today" : days == 1 ? "Tomorrow" : days + " days left";
    }

    private int daysUntilBirthday(String dob) {
        try {
            String[] parts = dob.split("-");
            int day = Integer.parseInt(parts[0]);
            int month = monthNumber(parts[1]);
            LocalDate today = LocalDate.now();
            LocalDate nextBirthday = birthdayDate(today.getYear(), month, day);

            if (nextBirthday.isBefore(today)) {
                nextBirthday = birthdayDate(today.getYear() + 1, month, day);
            }
            return (int) ChronoUnit.DAYS.between(today, nextBirthday);
        } catch (Exception ex) {
            return 366;
        }
    }

    private LocalDate birthdayDate(int year, int month, int day) {
        try {
            return LocalDate.of(year, month, day);
        } catch (DateTimeException ex) {
            return LocalDate.of(year, 2, 28);
        }
    }

    private int monthNumber(String shortMonth) {
        for (int i = 0; i < MONTHS.length; i++) {
            if (MONTHS[i].equalsIgnoreCase(shortMonth)) {
                return i + 1;
            }
        }

        for (int month = 1; month <= 12; month++) {
            String name = java.time.Month.of(month).getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            if (name.equalsIgnoreCase(shortMonth)) {
                return month;
            }
        }
        return 1;
    }

    @SuppressWarnings("unchecked")
    private void loadContacts() {
        try (ObjectInputStream input = new ObjectInputStream(new FileInputStream(DATA_FILE))) {
            Object data = input.readObject();
            if (data instanceof List<?>) {
                synchronized (dataLock) {
                    contacts = (List<Contact>) data;
                }
            }
        } catch (IOException | ClassNotFoundException ex) {
            synchronized (dataLock) {
                contacts = new ArrayList<>();
            }
        }
    }

    private void saveContacts() {
        List<Contact> contactsToSave;
        synchronized (dataLock) {
            contactsToSave = new ArrayList<>(contacts);
        }

        try (ObjectOutputStream output = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            output.writeObject(contactsToSave);
        } catch (IOException ex) {
            showError("Save failed: " + ex.getMessage());
        }
    }

    private void startAutoSaveThread() {
        autoSaveThread = new AutoSaveThread();
        autoSaveThread.start();
    }

    private void stopAutoSaveThread() {
        if (autoSaveThread != null) {
            autoSaveThread.shutdown();
        }
    }

    private class AutoSaveThread extends Thread {
        private boolean running = true;

        AutoSaveThread() {
            setName("Contact-Auto-Save-Thread");
            setDaemon(true);
        }

        @Override
        public void run() {
            while (running) {
                try {
                    Thread.sleep(30000);
                    saveContacts();
                } catch (InterruptedException ex) {
                    running = false;
                    Thread.currentThread().interrupt();
                }
            }
        }

        void shutdown() {
            running = false;
            interrupt();
        }
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Contact Manager", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new UltimateContactManager().setVisible(true));
    }
}
