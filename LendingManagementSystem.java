import javax.swing.*;
// ... (rest of your existing imports)
import java.sql.Connection; // NEW
import java.sql.DriverManager; // NEW
import java.sql.PreparedStatement; // NEW
import java.sql.ResultSet; // NEW
import java.sql.SQLException; // NEW
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.io.*;
import java.text.SimpleDateFormat;

public class LendingManagementSystem {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppState state = new AppState();
            new LoginFrame(state);
        });
    }
}

class DatabaseManager {
    // Database credentials for MariaDB (XAMPP default for MariaDB/MySQL)
    private static final String URL = "jdbc:mysql://localhost:3306/lending_db";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // Default password for root in XAMPP is usually empty

    /**
     * Establishes a connection to the MariaDB database.
     * 
     * @return Connection object, or null if connection fails.
     */
    public static Connection getConnection() {
        Connection conn = null;
        try {
            // Load the MySQL/MariaDB JDBC driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            // Establish the connection
            conn = DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (ClassNotFoundException e) {
            System.err.println(
                    "MariaDB JDBC Driver not found. Check if mysql-connector-j-9.5.0.jar is correctly included.");
            e.printStackTrace();
        } catch (SQLException e) {
            System.err.println("Connection Failed! Check XAMPP MariaDB server status and database details.");
            e.printStackTrace();
        }
        return conn;
    }

    // --- Example CRUD methods will be added here ---

    /**
     * Saves a new Borrower record to the MariaDB database.
     * 
     * @param b The Borrower object to save.
     * @return true if the save was successful, false otherwise.
     */
    public static boolean saveBorrower(Borrower b) {
        String sql = "INSERT INTO borrowers (borrower_id, name, contact, address, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, b.id);
            pstmt.setString(2, b.name);
            pstmt.setString(3, b.contact);
            pstmt.setString(4, b.address);
            pstmt.setString(5, b.status);

            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;

        } catch (SQLException e) {
            System.err.println("Error saving borrower: " + e.getMessage());
            return false;
        }
    }

    /**
     * Loads all Borrowers from the MariaDB database.
     * 
     * @return A List of Borrower objects.
     */
    public static java.util.List<Borrower> loadAllBorrowers() {
        java.util.List<Borrower> borrowers = new ArrayList<>();
        String sql = "SELECT borrower_id, name, contact, address, status FROM borrowers";

        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql);
                ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                Borrower b = new Borrower(
                        rs.getString("borrower_id"),
                        rs.getString("name"),
                        rs.getString("contact"),
                        rs.getString("address"),
                        rs.getString("status"));
                borrowers.add(b);
            }

        } catch (SQLException e) {
            System.err.println("Error loading borrowers: " + e.getMessage());
        }
        return borrowers;
    }

    /**
     * Saves a new User record (for registration) to the MariaDB database.
     */
    public static boolean saveUser(User u) {
        String sql = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, u.username);
            pstmt.setString(2, u.password); // Again, should be hashed
            pstmt.setString(3, u.role);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) { // 1062 is duplicate entry for primary key (username)
                JOptionPane.showMessageDialog(null, "Username already exists.", "Registration Error",
                        JOptionPane.ERROR_MESSAGE);
            } else {
                System.err.println("Error saving user: " + e.getMessage());
            }
            return false;
        }
    }

    /**
     * Retrieves a User from the database based on username and password for login.
     * 
     * @param username The username.
     * @param password The password (plain text, should be hashed for real app).
     * @return The User object if found, otherwise null.
     */
    public static User findUser(String username, String password) {
        String sql = "SELECT username, password, role FROM users WHERE username = ? AND password = ?";
        User user = null;
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    user = new User(
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("role"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error finding user: " + e.getMessage());
        }
        return user;
    }
}

class AppState {
    java.util.List<User> users = new ArrayList<>();
    java.util.List<Borrower> borrowers = new ArrayList<>();
    java.util.List<Loan> loans = new ArrayList<>();

    User currentUser = null;

    public AppState() { // Constructor to replace old seedSampleData
        loadInitialData();
    }

    void loadInitialData() {
        // Load data from MariaDB
        // NOTE: For simplicity, the old 'users' list will only hold the currently
        // logged-in user.
        // The actual user list is checked against the database in LoginFrame.doLogin()

        borrowers = DatabaseManager.loadAllBorrowers();
        // For a full app, you would load loans and payments here as well.

        // For initial setup, we insert the default admin if the users table is empty
        // This is a simple fix for the original code's hardcoded admin.
        // In a real app, you would pre-populate the DB.
        User defaultAdmin = new User("admin", "admin123", "Administrator");
        if (DatabaseManager.findUser(defaultAdmin.username, defaultAdmin.password) == null) {
            DatabaseManager.saveUser(defaultAdmin);
        }
    }

    Borrower findBorrowerById(String id) {
        for (Borrower b : borrowers)
            if (b.id.equals(id))
                return b;
        return null;
    }

    java.util.List<Loan> loansForBorrower(String borrowerId) {
        java.util.List<Loan> out = new ArrayList<>();
        for (Loan l : loans)
            if (l.borrowerId.equals(borrowerId))
                out.add(l);
        return out;
    }
}

class User {
    String username;
    String password;
    String role;

    User(String u, String p, String r) {
        username = u;
        password = p;
        role = r;
    }
}

class Borrower {
    String id;
    String name;
    String contact;
    String address;
    String status;

    Borrower(String id, String name, String contact, String address, String status) {
        this.id = id;
        this.name = name;
        this.contact = contact;
        this.address = address;
        this.status = status;
    }
}

class Payment {
    String date;
    double amount;
    String note;

    Payment(String date, double amount, String note) {
        this.date = date;
        this.amount = amount;
        this.note = note;
    }
}

class Term {
    int index;
    String dueDate;
    double amount;
    boolean paid;
    String paidDate;
    double paidAmount;

    Term(int idx, String dueDate, double amount) {
        this.index = idx;
        this.dueDate = dueDate;
        this.amount = amount;
        this.paid = false;
        this.paidAmount = 0.0;
        this.paidDate = null;
    }
}

class Loan {
    String id;
    String borrowerId;
    String borrowerName;
    double amount;
    double interestPercent;
    String status;
    String dueDate;
    java.util.List<Payment> payments = new ArrayList<>();
    java.util.List<Term> terms = new ArrayList<>();
    int termCount = 1;
    String termFrequency = "Monthly";
    String startDate = null;

    Loan(String id, String borrowerId, String borrowerName, double amount, double interestPercent, String status,
            String dueDate) {
        this.id = id;
        this.borrowerId = borrowerId;
        this.borrowerName = borrowerName;
        this.amount = amount;
        this.interestPercent = interestPercent;
        this.status = status;
        this.dueDate = dueDate;
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        this.startDate = df.format(new Date());
        recalcTerms();
    }

    double getTotalInterestAmount() {
        return amount * (interestPercent / 100.0);
    }

    double getTotalWithInterest() {
        return amount + getTotalInterestAmount();
    }

    double getPaidAmount() {
        double s = 0.0;
        for (Payment p : payments)
            s += p.amount;
        return s;
    }

    double getBalance() {
        double bal = getTotalWithInterest() - getPaidAmount();
        return Math.max(0.0, bal);
    }

    void addPayment(Payment p) {
        payments.add(p);
        applyPaymentToTerms(p);
        if (getBalance() <= 0.0001)
            this.status = "Paid";
        else if (!this.status.equalsIgnoreCase("Active"))
            this.status = "Active";
    }

    void recalcTerms() {
        terms.clear();
        double total = getTotalWithInterest();
        if (termCount <= 0)
            termCount = 1;
        double perTerm = Math.round((total / termCount) * 100.0) / 100.0;
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        Calendar cal = Calendar.getInstance();
        try {
            if (startDate != null) {
                Date sd = df.parse(startDate);
                cal.setTime(sd);
            }
        } catch (Exception ex) {
        }
        for (int i = 1; i <= termCount; i++) {
            if (i > 1) {
                switch (termFrequency) {
                    case "Daily":
                        cal.add(Calendar.DATE, 1);
                        break;
                    case "Weekly":
                        cal.add(Calendar.DATE, 7);
                        break;
                    case "Yearly":
                        cal.add(Calendar.YEAR, 1);
                        break;
                    default:
                        cal.add(Calendar.MONTH, 1);
                        break;
                }
            }
            String due = df.format(cal.getTime());
            double amt = perTerm;
            if (i == termCount) {
                double sumPrev = perTerm * (termCount - 1);
                amt = Math.round((total - sumPrev) * 100.0) / 100.0;
            }
            Term t = new Term(i, due, amt);
            terms.add(t);
        }
        for (Payment p : payments)
            applyPaymentToTerms(p);
    }

    void applyPaymentToTerms(Payment newP) {
        double remaining = newP.amount;
        for (Term t : terms) {
            if (remaining <= 0)
                break;
            double need = t.amount - t.paidAmount;
            if (need <= 0.00001)
                continue;
            double applied = Math.min(need, remaining);
            t.paidAmount += applied;
            if (t.paidAmount >= t.amount - 0.0001) {
                t.paid = true;
                t.paidDate = newP.date;
            }
            remaining -= applied;
        }
    }

    Term nextUnpaidTerm() {
        for (Term t : terms) {
            if (!t.paid)
                return t;
        }
        return null;
    }

    String scheduleSummary() {
        StringBuilder sb = new StringBuilder();
        for (Term t : terms) {
            sb.append(String.format("Term %d | Due: %s | Amt: ₱%,.2f | Paid: ₱%,.2f | %s%n",
                    t.index, t.dueDate, t.amount, t.paidAmount, t.paid ? "PAID" : "PENDING"));
        }
        return sb.toString();
    }
}

class LoginFrame extends JFrame {
    AppState state;
    JTextField txtUser;
    JPasswordField txtPass;

    LoginFrame(AppState s) {
        state = s;
        setTitle("Lending Management System - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 320);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("LENDING MANAGEMENT SYSTEM", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        root.add(title, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(new EmptyBorder(18, 40, 18, 40));

        JPanel usernamePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel usernameLabel = new JLabel("Username:");
        usernamePanel.add(usernameLabel);
        txtUser = new JTextField(20);
        usernamePanel.add(txtUser);

        center.add(Box.createVerticalStrut(6));
        center.add(usernamePanel);

        JPanel passwordPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel passwordLabel = new JLabel("Password:");
        passwordPanel.add(passwordLabel);
        txtPass = new JPasswordField(20);
        passwordPanel.add(txtPass);

        center.add(Box.createVerticalStrut(8));
        center.add(passwordPanel);
        center.add(Box.createVerticalStrut(12));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        JButton btnLogin = new JButton("Login");
        JButton btnClear = new JButton("Clear");
        JButton btnRegister = new JButton("Admin Register");

        btns.add(btnLogin);
        btns.add(btnClear);
        btns.add(btnRegister);

        center.add(btns);

        JLabel help = new JLabel("Default: admin / admin123", SwingConstants.CENTER);
        help.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        center.add(Box.createVerticalStrut(6));
        center.add(help);

        root.add(center, BorderLayout.CENTER);

        add(root);

        btnLogin.addActionListener(e -> doLogin());
        btnClear.addActionListener(e -> {
            txtUser.setText("");
            txtPass.setText("");
        });
        btnRegister.addActionListener(e -> {
            AdminRegisterDialog dlg = new AdminRegisterDialog(this, state);
            dlg.setVisible(true);
        });

        setVisible(true);
    }

    // Inside LoginFrame class

    void doLogin() {
        String u = txtUser.getText().trim();
        String p = new String(txtPass.getPassword());
        if (u.isEmpty() || p.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter username and password.", "Login",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // **DATABASE LOGIN CHECK**
        User authenticatedUser = DatabaseManager.findUser(u, p);

        if (authenticatedUser != null) {
            state.currentUser = authenticatedUser;
            new MainFrame(state);
            dispose();
            return;
        }
        // **END DATABASE LOGIN CHECK**

        /*
         * Original loop removed:
         * for (User user : state.users) {
         * if (user.username.equals(u) && user.password.equals(p)) {
         * state.currentUser = user;
         * new MainFrame(state);
         * dispose();
         * return;
         * }
         * }
         */
        JOptionPane.showMessageDialog(this, "Invalid credentials.", "Login Failed", JOptionPane.ERROR_MESSAGE);
    }
}

class MainFrame extends JFrame {
    AppState state;
    CardLayout cardLayout = new CardLayout();
    JPanel mainCards = new JPanel(cardLayout);

    DashboardPanel dashboardPanel;
    BorrowersPanel borrowersPanel;
    LoansPanel loansPanel;
    ReportsPanel reportsPanel;
    SettingsPanel settingsPanel;
    MenuPanel menuPanel;
    PaymentsPanel paymentsPanel;

    MainFrame(AppState s) {
        state = s;
        setTitle("Lending Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JLabel title = new JLabel("Lending Management System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        topHeader.add(title, BorderLayout.WEST);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnSettingsHeader = new JButton("⚙️ Settings");
        JButton btnLogoutHeader = new JButton("🔒 Logout");
        headerRight.add(new JLabel(state.currentUser != null ? "User: " + state.currentUser.username : "User: -"));
        headerRight.add(btnSettingsHeader);
        headerRight.add(btnLogoutHeader);
        topHeader.add(headerRight, BorderLayout.EAST);

        root.add(topHeader, BorderLayout.NORTH);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(new Color(60, 63, 65));
        sidebar.setPreferredSize(new Dimension(200, 0));
        sidebar.setBorder(new EmptyBorder(12, 8, 12, 8));

        String[] nav = { "Dashboard", "Borrowers", "Loans", "Reports", "Payments", "Settings", "About Us", "Logout" };
        for (String name : nav) {
            JButton btn = new JButton(name);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.setForeground(Color.WHITE);
            btn.setBackground(new Color(80, 83, 85));
            btn.setFocusPainted(false);
            btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            sidebar.add(btn);
            sidebar.add(Box.createVerticalStrut(6));

            btn.addActionListener(e -> {
                switch (name) {
                    case "Dashboard":
                        showCard("dashboard");
                        break;
                    case "Borrowers":
                        showCard("borrowers");
                        break;
                    case "Loans":
                        showCard("loans");
                        break;
                    case "Reports":
                        showCard("reports");
                        break;
                    case "Payments":
                        showCard("payments");
                        break;
                    case "Settings":
                        showCard("settings");
                        break;
                    case "About Us":
                        JOptionPane.showMessageDialog(this,
                                "Lending Management System\nDeveloped by: Team Trailblazers: \nDaisy Mae Bacle \nGracevil Jade Capricho \nAjie Taruc \nMarvin Malolot",
                                "About", JOptionPane.INFORMATION_MESSAGE);
                        break;
                    case "Logout":
                        doLogout();
                        break;
                    default:
                        showCard("dashboard");
                        break;
                }
            });
        }

        root.add(sidebar, BorderLayout.WEST);

        dashboardPanel = new DashboardPanel(state);
        borrowersPanel = new BorrowersPanel(state);
        loansPanel = new LoansPanel(state);
        reportsPanel = new ReportsPanel(state);
        settingsPanel = new SettingsPanel(state);
        menuPanel = new MenuPanel(state);
        paymentsPanel = new PaymentsPanel(state);

        mainCards.add(dashboardPanel, "dashboard");
        mainCards.add(borrowersPanel, "borrowers");
        mainCards.add(loansPanel, "loans");
        mainCards.add(reportsPanel, "reports");
        mainCards.add(settingsPanel, "settings");
        mainCards.add(menuPanel, "menu");
        mainCards.add(paymentsPanel, "payments");

        root.add(mainCards, BorderLayout.CENTER);

        btnSettingsHeader.addActionListener(e -> showCard("settings"));
        btnLogoutHeader.addActionListener(e -> doLogout());

        add(root);
        showCard("dashboard");
        setVisible(true);
    }

    void showCard(String name) {
        if (name.equals("borrowers"))
            borrowersPanel.refreshTable();
        if (name.equals("loans"))
            loansPanel.refreshTable();
        if (name.equals("dashboard"))
            dashboardPanel.refreshSummary();
        if (name.equals("reports"))
            reportsPanel.refreshTable();
        if (name.equals("payments"))
            paymentsPanel.refreshTable();
        cardLayout.show(mainCards, name);
    }

    void doLogout() {
        int c = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Logout",
                JOptionPane.YES_NO_OPTION);
        if (c == JOptionPane.YES_OPTION) {
            dispose();
            state.currentUser = null;
            new LoginFrame(state);
        }
    }
}

class DashboardPanel extends JPanel {
    AppState state;
    JLabel lblTotalBorrowers, lblActiveLoans, lblPaymentsToday, lblOverdue;
    DefaultTableModel recentModel;
    JTable recentTable;

    DashboardPanel(AppState s) {
        state = s;
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel pageTitle = new JLabel("DASHBOARD");
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        add(pageTitle, BorderLayout.NORTH);

        JPanel top = new JPanel(new BorderLayout());
        JPanel cards = new JPanel(new GridLayout(1, 4, 8, 8));
        lblTotalBorrowers = cardLabel("TOTAL BORROWERS", "0");
        lblActiveLoans = cardLabel("ACTIVE LOANS", "0");
        lblPaymentsToday = cardLabel("PAYMENTS TODAY", "₱0.00");
        lblOverdue = cardLabel("OVERDUE", "0");
        cards.add(lblTotalBorrowers);
        cards.add(lblActiveLoans);
        cards.add(lblPaymentsToday);
        cards.add(lblOverdue);
        top.add(cards, BorderLayout.CENTER);

        JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton btnAddBorrower = new JButton("+ Add Borrower");
        JButton btnAddLoan = new JButton("+ Add Loan");
        JButton btnGenerateReport = new JButton("Generate Report");
        quick.add(btnAddBorrower);
        quick.add(btnAddLoan);
        quick.add(btnGenerateReport);
        top.add(quick, BorderLayout.SOUTH);

        add(top, BorderLayout.CENTER);

        recentModel = new DefaultTableModel(new String[] { "Date", "Borrower", "Loan ID", "Type", "Amount" }, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        recentTable = new JTable(recentModel);
        JScrollPane sp = new JScrollPane(recentTable);
        sp.setBorder(BorderFactory.createTitledBorder("Recent Transactions"));
        add(sp, BorderLayout.SOUTH);

        btnAddBorrower.addActionListener(e -> {
            BorrowersPanel bp = new BorrowersPanel(state);
            bp.showAddDialog();
            refreshSummary();
        });
        btnAddLoan.addActionListener(e -> {
            LoansPanel lp = new LoansPanel(state);
            lp.showAddDialog();
            refreshSummary();
        });

        refreshSummary();
    }

    private JLabel cardLabel(String title, String value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                new EmptyBorder(8, 8, 8, 8)));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, 18));
        p.add(t, BorderLayout.NORTH);
        p.add(v, BorderLayout.CENTER);
        return v;
    }

    void refreshSummary() {
        lblTotalBorrowers.setText(String.valueOf(state.borrowers.size()));
        long activeLoans = state.loans.stream().filter(l -> l.status.equalsIgnoreCase("Active")).count();
        lblActiveLoans.setText(String.valueOf(activeLoans));
        String today = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        double paymentsToday = 0.0;
        int overdueCount = 0;
        recentModel.setRowCount(0);
        for (Loan L : state.loans) {
            for (Payment p : L.payments) {
                if (p.date.equals(today))
                    paymentsToday += p.amount;
                recentModel.addRow(
                        new Object[] { p.date, L.borrowerName, L.id, "Payment", String.format("₱%,.2f", p.amount) });
            }
            Term next = L.nextUnpaidTerm();
            if (next != null) {
                try {
                    SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
                    Date due = df.parse(next.dueDate);
                    if (due.before(new Date()))
                        overdueCount++;
                } catch (Exception ex) {
                }
            }
        }
        lblPaymentsToday.setText(String.format("₱%,.2f", paymentsToday));
        lblOverdue.setText(String.valueOf(overdueCount));
    }
}

class BorrowersPanel extends JPanel {
    AppState state;
    DefaultTableModel model;
    JTable table;

    BorrowersPanel(AppState s) {
        state = s;
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel("BORROWERS");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JTextField txtSearch = new JTextField(30);
        JButton btnSearch = new JButton("🔍 Search");
        JButton btnAdd = new JButton("+ Add New Borrower");
        top.add(txtSearch);
        top.add(btnSearch);
        top.add(btnAdd);
        add(top, BorderLayout.PAGE_START);

        model = new DefaultTableModel(new String[] { "Borrower ID", "Name", "Contact No.", "Address", "Status" }, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        add(sp, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton btnViewLoans = new JButton("View Loans");
        JButton btnEdit = new JButton("Edit");
        JButton btnDelete = new JButton("Delete");
        bottom.add(btnViewLoans);
        bottom.add(btnEdit);
        bottom.add(btnDelete);
        add(bottom, BorderLayout.SOUTH);

        refreshTable();

        btnAdd.addActionListener(e -> showAddDialog());
        btnEdit.addActionListener(e -> showEditDialog());
        btnDelete.addActionListener(e -> doDelete());
        btnSearch.addActionListener(e -> {
            String q = txtSearch.getText().trim().toLowerCase();
            if (q.isEmpty())
                refreshTable();
            else {
                model.setRowCount(0);
                for (Borrower b : state.borrowers) {
                    if (b.name.toLowerCase().contains(q) || b.id.toLowerCase().contains(q) || b.contact.contains(q)) {
                        model.addRow(new Object[] { b.id, b.name, b.contact, b.address, b.status });
                    }
                }
            }
        });
        btnViewLoans.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) {
                JOptionPane.showMessageDialog(this, "Select a borrower first.");
                return;
            }
            String bid = (String) model.getValueAt(r, 0);
            java.util.List<Loan> list = state.loansForBorrower(bid);
            StringBuilder sb = new StringBuilder();
            if (list.isEmpty())
                sb.append("No loans for selected borrower.");
            else {
                for (Loan L : list) {
                    sb.append(String.format("%s - %s - ₱%,.2f - %s - Balance: ₱%,.2f%n", L.id, L.borrowerName, L.amount,
                            L.status, L.getBalance()));
                }
            }
            JOptionPane.showMessageDialog(this, sb.toString(), "Borrower Loans", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    void refreshTable() {
        model.setRowCount(0);
        for (Borrower b : state.borrowers) {
            model.addRow(new Object[] { b.id, b.name, b.contact, b.address, b.status });
        }
    }

    // Inside BorrowersPanel class

    void showAddDialog() {
        JTextField txtId = new JTextField(generateBorrowerId());
        txtId.setEditable(false);
        JTextField txtName = new JTextField();
        JTextField txtContact = new JTextField();
        JTextField txtAddress = new JTextField();
        String[] statuses = { "Active", "Inactive" };
        JComboBox<String> cbStatus = new JComboBox<>(statuses);

        Object[] form = {
                "Borrower ID:", txtId,
                "Name:", txtName,
                "Contact No.:", txtContact,
                "Address:", txtAddress,
                "Status:", cbStatus
        };
        int res = JOptionPane.showConfirmDialog(this, form, "Add Borrower", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            Borrower b = new Borrower(txtId.getText().trim(), txtName.getText().trim(), txtContact.getText().trim(),
                    txtAddress.getText().trim(), (String) cbStatus.getSelectedItem());

            // **DATABASE SAVE INTEGRATION**
            if (DatabaseManager.saveBorrower(b)) {
                state.borrowers.add(b);
                refreshTable();
                JOptionPane.showMessageDialog(this, "Borrower added and saved to database.");
            } else {
                JOptionPane.showMessageDialog(this, "Failed to save borrower to database. Check connection/logs.",
                        "DB Error", JOptionPane.ERROR_MESSAGE);
            }
            // **END DATABASE SAVE INTEGRATION**
        }
    }

    void showEditDialog() {
        int r = table.getSelectedRow();
        if (r == -1) {
            JOptionPane.showMessageDialog(this, "Select borrower to edit.");
            return;
        }
        String id = (String) model.getValueAt(r, 0);
        Borrower b = state.findBorrowerById(id);
        if (b == null)
            return;
        JTextField txtName = new JTextField(b.name);
        JTextField txtContact = new JTextField(b.contact);
        JTextField txtAddress = new JTextField(b.address);
        String[] statuses = { "Active", "Inactive" };
        JComboBox<String> cbStatus = new JComboBox<>(statuses);
        cbStatus.setSelectedItem(b.status);

        Object[] form = {
                "Name:", txtName,
                "Contact No.:", txtContact,
                "Address:", txtAddress,
                "Status:", cbStatus
        };
        int res = JOptionPane.showConfirmDialog(this, form, "Edit Borrower - " + b.id, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            b.name = txtName.getText().trim();
            b.contact = txtContact.getText().trim();
            b.address = txtAddress.getText().trim();
            b.status = (String) cbStatus.getSelectedItem();
            refreshTable();
            JOptionPane.showMessageDialog(this, "Borrower updated.");
        }
    }

    void doDelete() {
        int r = table.getSelectedRow();
        if (r == -1) {
            JOptionPane.showMessageDialog(this, "Select borrower to delete.");
            return;
        }
        String id = (String) model.getValueAt(r, 0);
        int c = JOptionPane.showConfirmDialog(this, "Delete borrower " + id + " ?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (c == JOptionPane.YES_OPTION) {
            state.borrowers.removeIf(b -> b.id.equals(id));
            state.loans.removeIf(l -> l.borrowerId.equals(id));
            refreshTable();
            JOptionPane.showMessageDialog(this, "Borrower and related loans deleted.");
        }
    }

    String generateBorrowerId() {
        int n = state.borrowers.size() + 1;
        return String.format("BR-%03d", n);
    }
}

class LoansPanel extends JPanel {
    AppState state;
    DefaultTableModel model;
    JTable table;

    LoansPanel(AppState s) {
        state = s;
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel("LOANS");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JTextField txtSearch = new JTextField(30);
        JButton btnSearch = new JButton("🔍 Search");
        JButton btnAdd = new JButton("+ Add New Loan");
        top.add(txtSearch);
        top.add(btnSearch);
        top.add(btnAdd);
        add(top, BorderLayout.PAGE_START);

        model = new DefaultTableModel(
                new String[] { "Loan ID", "Borrower Name", "Principal", "Interest %", "Status", "Due Date", "Balance" },
                0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        add(sp, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JButton btnView = new JButton("View Details");
        JButton btnEdit = new JButton("Edit");
        JButton btnDelete = new JButton("Delete");
        bottom.add(btnView);
        bottom.add(btnEdit);
        bottom.add(btnDelete);
        add(bottom, BorderLayout.SOUTH);

        refreshTable();

        btnAdd.addActionListener(e -> showAddDialog());
        btnEdit.addActionListener(e -> showEditDialog());
        btnDelete.addActionListener(e -> doDelete());
        btnSearch.addActionListener(e -> {
            String q = txtSearch.getText().trim().toLowerCase();
            if (q.isEmpty())
                refreshTable();
            else {
                model.setRowCount(0);
                for (Loan l : state.loans) {
                    if (l.borrowerName.toLowerCase().contains(q) || l.id.toLowerCase().contains(q)) {
                        model.addRow(new Object[] { l.id, l.borrowerName, String.format("₱%,.2f", l.amount),
                                l.interestPercent, l.status, l.dueDate, String.format("₱%,.2f", l.getBalance()) });
                    }
                }
            }
        });
        btnView.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) {
                JOptionPane.showMessageDialog(this, "Select a loan first.");
                return;
            }
            String lid = (String) model.getValueAt(r, 0);
            Loan L = state.loans.stream().filter(x -> x.id.equals(lid)).findFirst().orElse(null);
            if (L == null)
                return;
            showLoanDetailDialog(L);
        });
    }

    void refreshTable() {
        model.setRowCount(0);
        for (Loan l : state.loans) {
            model.addRow(new Object[] { l.id, l.borrowerName, String.format("₱%,.2f", l.amount), l.interestPercent,
                    l.status, l.dueDate, String.format("₱%,.2f", l.getBalance()) });
        }
    }

    void showAddDialog() {
        if (state.borrowers.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No borrowers available. Add borrowers first.", "Add Loan",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String loanId = generateLoanId();
        JComboBox<String> cbBorrowers = new JComboBox<>();
        for (Borrower b : state.borrowers)
            cbBorrowers.addItem(b.id + " - " + b.name);
        JTextField txtAmount = new JTextField();
        JTextField txtInterest = new JTextField("10");
        JTextField txtDue = new JTextField("2025-12-31");
        JTextField txtStart = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        JTextField txtTerms = new JTextField("3");
        JComboBox<String> cbFreq = new JComboBox<>(new String[] { "Yearly", "Monthly", "Weekly", "Daily" });

        Object[] form = {
                "Loan ID:", loanId,
                "Borrower:", cbBorrowers,
                "Principal Amount:", txtAmount,
                "Interest % (simple):", txtInterest,
                "Start Date (yyyy-MM-dd):", txtStart,
                "Term Count:", txtTerms,
                "Term Frequency:", cbFreq,
                "Due Date (yyyy-MM-dd):", txtDue
        };
        int res = JOptionPane.showConfirmDialog(this, form, "Add Loan", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            String sel = (String) cbBorrowers.getSelectedItem();
            String bid = sel.split(" - ")[0];
            Borrower b = state.findBorrowerById(bid);
            double amt = 0;
            double intp = 0;
            int terms = 1;
            String freq = "Monthly";
            try {
                amt = Double.parseDouble(txtAmount.getText().trim());
                intp = Double.parseDouble(txtInterest.getText().trim());
                terms = Integer.parseInt(txtTerms.getText().trim());
                freq = (String) cbFreq.getSelectedItem();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid numeric values.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Loan loan = new Loan(loanId, b.id, b.name, amt, intp, "Active", txtDue.getText().trim());
            loan.termCount = Math.max(1, terms);
            loan.termFrequency = freq;
            loan.startDate = txtStart.getText().trim();
            loan.recalcTerms();
            state.loans.add(loan);
            refreshTable();
            JOptionPane.showMessageDialog(this, "Loan added.");
        }
    }

    void showLoanDetailDialog(Loan L) {
        JTextArea ta = new JTextArea(12, 48);
        ta.setEditable(false);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(
                "Loan ID: %s%nBorrower: %s%nPrincipal: ₱%,.2f%nInterest: %.2f%%%nTotal w/ Interest: ₱%,.2f%nStatus: %s%nStart Date: %s%nDue Date: %s%n%n",
                L.id, L.borrowerName, L.amount, L.interestPercent, L.getTotalWithInterest(), L.status, L.startDate,
                L.dueDate));
        sb.append("=== Schedule (terms) ===\n");
        sb.append(L.scheduleSummary());
        sb.append("\n=== Payments History ===\n");
        if (L.payments.isEmpty())
            sb.append("No payments yet.\n");
        else {
            for (Payment p : L.payments) {
                sb.append(String.format("%s | ₱%,.2f | %s%n", p.date, p.amount, p.note));
            }
        }
        sb.append(String.format("%nPaid: ₱%,.2f | Balance: ₱%,.2f%n", L.getPaidAmount(), L.getBalance()));
        ta.setText(sb.toString());
        JScrollPane sp = new JScrollPane(ta);

        JButton btnPay = new JButton("Record Payment");
        Object[] opts = { sp, btnPay };
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Loan Details - " + L.id, true);
        dlg.setLayout(new BorderLayout());
        dlg.add(sp, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(btnPay);
        JButton btnClose = new JButton("Close");
        bottom.add(btnClose);
        dlg.add(bottom, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setLocationRelativeTo(this);

        btnPay.addActionListener(e -> {
            recordPaymentDialog(L);
            sb.setLength(0);
            sb.append(String.format(
                    "Loan ID: %s%nBorrower: %s%nPrincipal: ₱%,.2f%nInterest: %.2f%%%nTotal w/ Interest: ₱%,.2f%nStatus: %s%nStart Date: %s%nDue Date: %s%n%n",
                    L.id, L.borrowerName, L.amount, L.interestPercent, L.getTotalWithInterest(), L.status, L.startDate,
                    L.dueDate));
            sb.append("=== Schedule (terms) ===\n");
            sb.append(L.scheduleSummary());
            sb.append("\n=== Payments History ===\n");
            if (L.payments.isEmpty())
                sb.append("No payments yet.\n");
            else {
                for (Payment p : L.payments) {
                    sb.append(String.format("%s | ₱%,.2f | %s%n", p.date, p.amount, p.note));
                }
            }
            sb.append(String.format("%nPaid: ₱%,.2f | Balance: ₱%,.2f%n", L.getPaidAmount(), L.getBalance()));
            ta.setText(sb.toString());
            refreshTable();
        });

        btnClose.addActionListener(e -> dlg.dispose());
        dlg.setVisible(true);
    }

    void recordPaymentDialog(Loan L) {
        JTextField txtDate = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        JTextField txtAmount = new JTextField();
        JTextField txtNote = new JTextField("Payment");
        Object[] form = {
                "Payment Date (yyyy-MM-dd):", txtDate,
                "Amount:", txtAmount,
                "Note:", txtNote
        };
        int res = JOptionPane.showConfirmDialog(this, form, "Record Payment - " + L.id, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                String d = txtDate.getText().trim();
                double a = Double.parseDouble(txtAmount.getText().trim());
                String note = txtNote.getText().trim();
                if (a <= 0)
                    throw new Exception("Amount must be > 0");
                Payment p = new Payment(d, a, note);
                L.addPayment(p);
                JOptionPane.showMessageDialog(this,
                        "Payment recorded. New balance: ₱" + String.format("%,.2f", L.getBalance()));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    void showEditDialog() {
        int r = table.getSelectedRow();
        if (r == -1) {
            JOptionPane.showMessageDialog(this, "Select loan to edit.");
            return;
        }
        String id = (String) model.getValueAt(r, 0);
        Loan L = state.loans.stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
        if (L == null)
            return;
        JTextField txtAmount = new JTextField(String.valueOf(L.amount));
        JTextField txtInterest = new JTextField(String.valueOf(L.interestPercent));
        String[] statuses = { "Active", "Paid", "Defaulted", "Closed" };
        JComboBox<String> cbStatus = new JComboBox<>(statuses);
        cbStatus.setSelectedItem(L.status);
        JTextField txtDue = new JTextField(L.dueDate);
        JTextField txtStart = new JTextField(L.startDate);
        JTextField txtTerms = new JTextField(String.valueOf(L.termCount));
        JComboBox<String> cbFreq = new JComboBox<>(new String[] { "Monthly", "Weekly", "Daily" });
        cbFreq.setSelectedItem(L.termFrequency);
        Object[] form = {
                "Principal Amount:", txtAmount,
                "Interest %:", txtInterest,
                "Status:", cbStatus,
                "Start Date (yyyy-MM-dd):", txtStart,
                "Term Count:", txtTerms,
                "Term Frequency:", cbFreq,
                "Due Date (yyyy-MM-dd):", txtDue
        };
        int res = JOptionPane.showConfirmDialog(this, form, "Edit Loan - " + L.id, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                L.amount = Double.parseDouble(txtAmount.getText().trim());
                L.interestPercent = Double.parseDouble(txtInterest.getText().trim());
                L.status = (String) cbStatus.getSelectedItem();
                L.startDate = txtStart.getText().trim();
                L.termCount = Integer.parseInt(txtTerms.getText().trim());
                L.termFrequency = (String) cbFreq.getSelectedItem();
                L.dueDate = txtDue.getText().trim();
                L.recalcTerms();
                refreshTable();
                JOptionPane.showMessageDialog(this, "Loan updated.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid numbers.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    void doDelete() {
        int r = table.getSelectedRow();
        if (r == -1) {
            JOptionPane.showMessageDialog(this, "Select loan to delete.");
            return;
        }
        String id = (String) model.getValueAt(r, 0);
        int c = JOptionPane.showConfirmDialog(this, "Delete loan " + id + " ?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (c == JOptionPane.YES_OPTION) {
            state.loans.removeIf(l -> l.id.equals(id));
            refreshTable();
            JOptionPane.showMessageDialog(this, "Loan deleted.");
        }
    }

    String generateLoanId() {
        int n = state.loans.size() + 1;
        return String.format("LN-%03d", n);
    }
}

class PaymentsPanel extends JPanel {
    AppState state;
    DefaultTableModel model;
    JTable table;

    PaymentsPanel(AppState s) {
        state = s;
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        state = s;
        JLabel title = new JLabel("PAYMENTS");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        JComboBox<String> cbLoans = new JComboBox<>();
        refreshLoanCombo(cbLoans);
        JButton btnRefreshCombo = new JButton("Refresh Loans");
        JButton btnRecord = new JButton("Record Payment");
        JTextField txtFilter = new JTextField(20);
        JButton btnSearch = new JButton("Search");
        top.add(new JLabel("Loan:"));
        top.add(cbLoans);
        top.add(btnRefreshCombo);
        top.add(new JLabel("Filter Borrower/Loan:"));
        top.add(txtFilter);
        top.add(btnSearch);
        top.add(btnRecord);
        add(top, BorderLayout.PAGE_START);

        model = new DefaultTableModel(new String[] { "Date", "Borrower", "Loan ID", "Amount", "Note", "Balance After" },
                0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnViewSchedule = new JButton("View Schedule");
        bottom.add(btnViewSchedule);
        add(bottom, BorderLayout.SOUTH);

        // actions
        btnRefreshCombo.addActionListener(e -> refreshLoanCombo(cbLoans));
        btnRecord.addActionListener(e -> {
            String sel = (String) cbLoans.getSelectedItem();
            if (sel == null) {
                JOptionPane.showMessageDialog(this, "No loans available.");
                return;
            }
            String lid = sel.split(" - ")[0];
            Loan L = state.loans.stream().filter(x -> x.id.equals(lid)).findFirst().orElse(null);
            if (L == null) {
                JOptionPane.showMessageDialog(this, "Selected loan not found.");
                return;
            }
            recordPaymentDialog(L);
            refreshTable();
        });
        btnSearch.addActionListener(e -> {
            String q = txtFilter.getText().trim().toLowerCase();
            refreshTable(q);
        });
        btnViewSchedule.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) {
                JOptionPane.showMessageDialog(this, "Select a payment row (or use loan selector) to view schedule.");
                return;
            }
            String lid = (String) model.getValueAt(r, 2);
            Loan L = state.loans.stream().filter(x -> x.id.equals(lid)).findFirst().orElse(null);
            if (L == null)
                return;
            JOptionPane.showMessageDialog(this, L.scheduleSummary(), "Schedule - " + L.id,
                    JOptionPane.INFORMATION_MESSAGE);
        });

        refreshTable();
    }

    void refreshLoanCombo(JComboBox<String> cb) {
        cb.removeAllItems();
        for (Loan l : state.loans)
            cb.addItem(l.id + " - " + l.borrowerName);
    }

    void refreshTable() {
        refreshTable("");
    }

    void refreshTable(String filter) {
        model.setRowCount(0);
        for (Loan L : state.loans) {
            for (Payment p : L.payments) {
                if (filter == null || filter.isEmpty() || L.borrowerName.toLowerCase().contains(filter)
                        || L.id.toLowerCase().contains(filter)) {
                    double balAfter = computeBalanceAfter(L, p);
                    model.addRow(new Object[] { p.date, L.borrowerName, L.id, String.format("₱%,.2f", p.amount), p.note,
                            String.format("₱%,.2f", balAfter) });
                }
            }
        }
    }

    double computeBalanceAfter(Loan L, Payment uptoPayment) {
        double total = L.getTotalWithInterest();
        double s = 0.0;
        for (Payment p : L.payments) {
            s += p.amount;
            if (p == uptoPayment)
                break;
        }
        return Math.max(0.0, total - s);
    }

    void recordPaymentDialog(Loan L) {
        JTextField txtDate = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        JTextField txtAmount = new JTextField();
        JTextField txtNote = new JTextField("Payment");
        Object[] form = {
                "Payment Date (yyyy-MM-dd):", txtDate,
                "Amount:", txtAmount,
                "Note:", txtNote
        };
        int res = JOptionPane.showConfirmDialog(this, form, "Record Payment - " + L.id, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                String d = txtDate.getText().trim();
                double a = Double.parseDouble(txtAmount.getText().trim());
                String note = txtNote.getText().trim();
                if (a <= 0)
                    throw new Exception("Amount must be > 0");
                Payment p = new Payment(d, a, note);
                L.addPayment(p);
                JOptionPane.showMessageDialog(this,
                        "Payment recorded. New balance: ₱" + String.format("%,.2f", L.getBalance()));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
        refreshTable();
    }
}

class ReportsPanel extends JPanel {
    AppState state;
    DefaultTableModel model;
    JTable table;

    ReportsPanel(AppState s) {
        state = s;
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        state = s;
        JLabel title = new JLabel("REPORTS");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        String[] types = { "Loan Summary", "Borrower List", "Payment Report" };
        JComboBox<String> cbType = new JComboBox<>(types);
        JTextField txtFrom = new JTextField(10);
        txtFrom.setText("2025-01-01");
        JTextField txtTo = new JTextField(10);
        txtTo.setText("2025-12-31");
        JButton btnGen = new JButton("Generate Report");
        JButton btnExport = new JButton("Export CSV");
        top.add(new JLabel("Type:"));
        top.add(cbType);
        top.add(new JLabel("From:"));
        top.add(txtFrom);
        top.add(new JLabel("To:"));
        top.add(txtTo);
        top.add(btnGen);
        top.add(btnExport);
        add(top, BorderLayout.PAGE_START);

        model = new DefaultTableModel(
                new String[] { "Borrower", "Loan ID", "Principal", "Total w/ Interest", "Paid", "Balance", "Due Date" },
                0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        btnGen.addActionListener(e -> refreshTable());
        btnExport.addActionListener(e -> exportCsv());
        refreshTable();
    }

    void refreshTable() {
        model.setRowCount(0);
        for (Loan l : state.loans) {
            model.addRow(new Object[] { l.borrowerName, l.id, String.format("₱%,.2f", l.amount),
                    String.format("₱%,.2f", l.getTotalWithInterest()), String.format("₱%,.2f", l.getPaidAmount()),
                    String.format("₱%,.2f", l.getBalance()), l.dueDate });
        }
    }

    void exportCsv() {
        JFileChooser fc = new JFileChooser();
        int res = fc.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            try (PrintWriter pw = new PrintWriter(f)) {
                pw.println("Borrower,LoanID,Principal,TotalWithInterest,Paid,Balance,DueDate");
                for (Loan l : state.loans) {
                    pw.printf("%s,%s,%.2f,%.2f,%.2f,%.2f,%s%n", l.borrowerName, l.id, l.amount,
                            l.getTotalWithInterest(), l.getPaidAmount(), l.getBalance(), l.dueDate);
                }
                JOptionPane.showMessageDialog(this, "Exported to " + f.getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to export: " + ex.getMessage(), "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}

class SettingsPanel extends JPanel {
    AppState state;
    JTextField txtUser;
    JTextField txtEmail;
    JPasswordField txtPass;
    JComboBox<String> themeBox;
    JCheckBox chkNotif;

    SettingsPanel(AppState s) {
        state = s;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        JLabel title = new JLabel("SETTINGS");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title);
        add(Box.createVerticalStrut(12));

        JPanel form = new JPanel();
        form.setLayout(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Username:"));
        txtUser = new JTextField(state.currentUser != null ? state.currentUser.username : "");
        form.add(txtUser);
        form.add(new JLabel("Email:"));
        txtEmail = new JTextField("user@example.com");
        form.add(txtEmail);
        form.add(new JLabel("Password:"));
        txtPass = new JPasswordField();
        form.add(txtPass);

        add(form);
        add(Box.createVerticalStrut(12));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnSave = new JButton("Save Changes");
        JButton btnReset = new JButton("Reset");
        btns.add(btnSave);
        btns.add(btnReset);
        add(btns);

        btnSave.addActionListener(e -> JOptionPane.showMessageDialog(this, "Settings saved (in-memory)."));
        btnReset.addActionListener(e -> {
            txtUser.setText(state.currentUser != null ? state.currentUser.username : "");
            txtEmail.setText("user@example.com");
            txtPass.setText("");
            themeBox.setSelectedIndex(0);
            chkNotif.setSelected(true);
        });
    }
}

class MenuPanel extends JPanel {
    AppState state;

    MenuPanel(AppState s) {
        state = s;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        JLabel title = new JLabel("MAIN MENU");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title);
        add(Box.createVerticalStrut(8));

        String[] items = { "Dashboard", "Borrowers", "Loans", "Payments", "Reports", "Settings", "Log out" };
        for (String it : items) {
            JButton btn = new JButton(it);
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            add(btn);
            add(Box.createVerticalStrut(6));
            btn.addActionListener(
                    e -> JOptionPane.showMessageDialog(this, it + " clicked (sidebar already available)."));
        }
    }
}

class AdminRegisterDialog extends JDialog {
    AppState state;
    JTextField txtFull;
    JTextField txtUser;
    JPasswordField txtPass;
    JPasswordField txtPass2;

    AdminRegisterDialog(JFrame owner, AppState s) {
        super(owner, "Admin Registration", true);
        state = s;
        setSize(420, 320);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        JPanel main = new JPanel();
        main.setLayout(new GridLayout(0, 2, 6, 6));
        main.setBorder(new EmptyBorder(12, 12, 12, 12));
        main.add(new JLabel("Full Name:"));
        txtFull = new JTextField();
        main.add(txtFull);
        main.add(new JLabel("Username:"));
        txtUser = new JTextField();
        main.add(txtUser);
        main.add(new JLabel("Password:"));
        txtPass = new JPasswordField();
        main.add(txtPass);
        main.add(new JLabel("Confirm Password:"));
        txtPass2 = new JPasswordField();
        main.add(txtPass2);
        add(main, BorderLayout.CENTER);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnReg = new JButton("Register");
        JButton btnCancel = new JButton("Cancel");
        btns.add(btnReg);
        btns.add(btnCancel);
        add(btns, BorderLayout.SOUTH);

        btnReg.addActionListener(e -> doRegister());
        btnCancel.addActionListener(e -> dispose());
    }

    void doRegister() {
        String full = txtFull.getText().trim();
        String user = txtUser.getText().trim();
        String p1 = new String(txtPass.getPassword());
        String p2 = new String(txtPass2.getPassword());
        if (full.isEmpty() || user.isEmpty() || p1.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields.");
            return;
        }
        if (!p1.equals(p2)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match.");
            return;
        }
        for (User u : state.users)
            if (u.username.equals(user)) {
                JOptionPane.showMessageDialog(this, "Username already exists.");
                return;
            }
        state.users.add(new User(user, p1, "Administrator"));
        JOptionPane.showMessageDialog(this, "Admin registered. You can now login with: " + user);
        dispose();
    }
}
