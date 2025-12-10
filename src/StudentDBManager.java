
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentDBManager {

    // --- change these to your DB credentials ---
    public static final String DB_URL = "jdbc:mysql://localhost:3306/studentdb1?useSSL=false&allowPublicKeyRetrieval=true";
    public static final String DB_USER = "root";
    public static final String DB_PASS = "BASIT";
    // -------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SDMSGui gui = new SDMSGui();
            gui.setVisible(true);
        });
    }

    // --- Student model ---
    public static class Student {
        public int id;
        public String firstName;
        public String lastName;
        public int age;
        public String email;

        public Student() {}
        public Student(int id, String fn, String ln, int age, String email) {
            this.id = id; this.firstName = fn; this.lastName = ln; this.age = age; this.email = email;
        }
    }

    // --- DB Helper ---
    public static class DBHelper {
        public static Connection getConnection() throws SQLException {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        }
    }

    // --- DAO for student operations ---
    public static class StudentDAO {
        public void addStudent(Student s) throws SQLException {
            String sql = "INSERT INTO students (first_name, last_name, age, email) VALUES (?,?,?,?)";
            try (Connection c = DBHelper.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, s.firstName);
                ps.setString(2, s.lastName);
                ps.setInt(3, s.age);
                ps.setString(4, s.email);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) s.id = rs.getInt(1);
                }
            }
        }

        public List<Student> getAllStudents() throws SQLException {
            List<Student> list = new ArrayList<>();
            String sql = "SELECT id, first_name, last_name, age, email FROM students ORDER BY id";
            try (Connection c = DBHelper.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Student(
                            rs.getInt("id"),
                            rs.getString("first_name"),
                            rs.getString("last_name"),
                            rs.getInt("age"),
                            rs.getString("email")
                    ));
                }
            }
            return list;
        }

        public Student getStudentById(int id) throws SQLException {
            String sql = "SELECT id, first_name, last_name, age, email FROM students WHERE id = ?";
            try (Connection c = DBHelper.getConnection();
                 PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new Student(
                                rs.getInt("id"),
                                rs.getString("first_name"),
                                rs.getString("last_name"),
                                rs.getInt("age"),
                                rs.getString("email")
                        );
                    }
                }
            }
            return null;
        }
    }

    // --- Swing GUI ---
    public static class SDMSGui extends JFrame {
        private JTextField tfFirst, tfLast, tfAge, tfEmail, tfSearchId;
        private JButton btnAdd, btnView, btnSearch;
        private JTable table;
        private DefaultTableModel tableModel;
        private JTextArea taStatus;

        private StudentDAO dao = new StudentDAO();

        public SDMSGui() {
            setTitle("StudentDB Manager");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(800, 600);
            setLocationRelativeTo(null);
            initComponents();
        }

        private void initComponents() {
            JPanel pnlTop = new JPanel(new GridBagLayout());
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(4,4,4,4);
            c.anchor = GridBagConstraints.WEST;

            c.gridx = 0; c.gridy = 0; pnlTop.add(new JLabel("First Name:"), c);
            c.gridx = 1; tfFirst = new JTextField(12); pnlTop.add(tfFirst, c);

            c.gridx = 0; c.gridy = 1; pnlTop.add(new JLabel("Last Name:"), c);
            c.gridx = 1; tfLast = new JTextField(12); pnlTop.add(tfLast, c);

            c.gridx = 0; c.gridy = 2; pnlTop.add(new JLabel("Age:"), c);
            c.gridx = 1; tfAge = new JTextField(4); pnlTop.add(tfAge, c);

            c.gridx = 0; c.gridy = 3; pnlTop.add(new JLabel("Email:"), c);
            c.gridx = 1; tfEmail = new JTextField(18); pnlTop.add(tfEmail, c);

            c.gridx = 0; c.gridy = 4; btnAdd = new JButton("Add Student"); pnlTop.add(btnAdd, c);
            c.gridx = 1; btnView = new JButton("View Students"); pnlTop.add(btnView, c);

            c.gridx = 2; c.gridy = 0; pnlTop.add(new JLabel("Search ID:"), c);
            c.gridx = 3; tfSearchId = new JTextField(6); pnlTop.add(tfSearchId, c);
            c.gridx = 3; c.gridy = 1; btnSearch = new JButton("Search by ID"); pnlTop.add(btnSearch, c);

            add(pnlTop, BorderLayout.NORTH);

            tableModel = new DefaultTableModel(new Object[]{"ID","First Name","Last Name","Age","Email"}, 0) {
                @Override public boolean isCellEditable(int row, int col) { return false; }
            };
            table = new JTable(tableModel);
            add(new JScrollPane(table), BorderLayout.CENTER);

            taStatus = new JTextArea(6, 80);
            taStatus.setEditable(false);
            add(new JScrollPane(taStatus), BorderLayout.SOUTH);

            btnAdd.addActionListener(e -> doAddStudent());
            btnView.addActionListener(e -> doViewStudents());
            btnSearch.addActionListener(e -> doSearchStudent());
        }

        private void log(String s) {
            SwingUtilities.invokeLater(() -> {
                taStatus.append(s + "\n");
                taStatus.setCaretPosition(taStatus.getDocument().getLength());
            });
        }

        private void doAddStudent() {
            String fn = tfFirst.getText().trim();
            String ln = tfLast.getText().trim();
            String ageS = tfAge.getText().trim();
            String email = tfEmail.getText().trim();
            if (fn.isEmpty() || ln.isEmpty() || ageS.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill all fields", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int age;
            try { age = Integer.parseInt(ageS); }
            catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Age must be integer", "Validation", JOptionPane.ERROR_MESSAGE);
                return;
            }

            Student s = new Student();
            s.firstName = fn; s.lastName = ln; s.age = age; s.email = email;

            btnAdd.setEnabled(false);
            log("Adding student in background...");
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() throws Exception {
                    dao.addStudent(s);
                    return null;
                }
                @Override protected void done() {
                    btnAdd.setEnabled(true);
                    try {
                        get();
                        log("Added student with ID: " + s.id);
                        clearInputFields();
                        doViewStudents();
                    } catch (Exception ex) {
                        log("Error adding student: " + ex.getMessage());
                        JOptionPane.showMessageDialog(SDMSGui.this, "Error: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        }

        private void doViewStudents() {
            btnView.setEnabled(false);
            log("Loading students...");
            new SwingWorker<List<Student>, Void>() {
                @Override protected List<Student> doInBackground() throws Exception {
                    return dao.getAllStudents();
                }
                @Override protected void done() {
                    btnView.setEnabled(true);
                    try {
                        List<Student> list = get();
                        refreshTable(list);
                        log("Loaded " + list.size() + " students.");
                    } catch (Exception ex) {
                        log("Error loading students: " + ex.getMessage());
                        JOptionPane.showMessageDialog(SDMSGui.this, "Error: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        }

        private void doSearchStudent() {
            String idS = tfSearchId.getText().trim();
            if (idS.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter an ID to search", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int id;
            try { id = Integer.parseInt(idS); }
            catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "ID must be integer", "Validation", JOptionPane.ERROR_MESSAGE);
                return;
            }

            btnSearch.setEnabled(false);
            log("Searching student id=" + id + " ...");
            new SwingWorker<Student, Void>() {
                @Override protected Student doInBackground() throws Exception {
                    return dao.getStudentById(id);
                }
                @Override protected void done() {
                    btnSearch.setEnabled(true);
                    try {
                        Student s = get();
                        if (s == null) {
                            log("Student with ID " + id + " not found.");
                            JOptionPane.showMessageDialog(SDMSGui.this, "No student found with ID " + id, "Search", JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            log("Found: " + s.id + " - " + s.firstName + " " + s.lastName);
                            JOptionPane.showMessageDialog(SDMSGui.this,
                                    String.format("ID: %d\nName: %s %s\nAge: %d\nEmail: %s",
                                            s.id, s.firstName, s.lastName, s.age, s.email));
                            doViewStudents();
                        }
                    } catch (Exception ex) {
                        log("Error searching student: " + ex.getMessage());
                        JOptionPane.showMessageDialog(SDMSGui.this, "Error: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        }

        private void refreshTable(java.util.List<Student> list) {
            tableModel.setRowCount(0);
            for (Student s : list) {
                tableModel.addRow(new Object[]{s.id, s.firstName, s.lastName, s.age, s.email});
            }
        }

        private void clearInputFields() {
            tfFirst.setText(""); tfLast.setText(""); tfAge.setText(""); tfEmail.setText("");
        }
    }
}
