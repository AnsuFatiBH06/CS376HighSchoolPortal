package com.highschoolportal.gui;

import com.highschoolportal.app.App;
import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.repository.AttendanceRepository.EnrolledSubject;
import com.highschoolportal.services.AttendanceService.AttendanceStatus;
import com.highschoolportal.ui.PageNames;
import com.highschoolportal.ui.shared.LoginUI;
import com.highschoolportal.ui.studentpages.StudentAttendanceUI;
import com.highschoolportal.ui.studentpages.StudentHomePageUI;
import com.highschoolportal.ui.teacherpages.TeacherAttendanceUI;
import com.highschoolportal.ui.teacherpages.TeacherHomePageUI;
import com.highschoolportal.ui.teacherpages.TeacherExamMarksUI;
import com.highschoolportal.ui.adminpages.SystemAdminHomePageUI;
import com.highschoolportal.ui.adminpages.ApprovedSchoolsUI;
import com.highschoolportal.ui.managerpages.ManagerHomePageUI;
import com.highschoolportal.ui.managerpages.ManagerStudentManagementUI;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.*;
import java.util.UUID;
import java.util.Collections;
import at.favre.lib.crypto.bcrypt.BCrypt;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** Black-box widget interaction on the real application; no mocked repositories.
 * Uses fresh UUID-scoped records on the shared university database; never imports a schema.
 * All Swing component reads and writes run on the event dispatch thread (EDT).
 */
@EnabledIfEnvironmentVariable(named = "HSPS_GUI_TESTS", matches = "1")
@Execution(ExecutionMode.SAME_THREAD)
@Timeout(300)
class PortalGuiTest {
    private static final String PASSWORD = "GUI!" + UUID.randomUUID();
    private static final String RUN = UUID.randomUUID().toString();
    private static final String DOMAIN = "@gui-" + RUN + ".example";
    private static final String SCHOOL = "HSPS GUI " + RUN;
    private static final int WAIT_SECONDS = 60;
    @TempDir static Path temporaryHome;
    private static String originalHome;
    private App app;

    private record Fixture(String table, String key, int id) {}
    private static final List<Fixture> fixtures = new ArrayList<>();
    private static final List<Integer> credentials = new ArrayList<>();
    private static int detail, offering;
    private static boolean committed;

    @BeforeAll
    static void prepareSharedDatabase() throws Exception {
        assertFalse(GraphicsEnvironment.isHeadless(), "GUI tests require a visible desktop.");
        assertEquals("I_ACCEPT_SHARED_DB_WRITES", System.getenv("HSPS_GUI_SHARED_DB_ACK"));
        Dotenv config = Dotenv.load();
        assertEquals("127.0.0.1", config.get("DB_HOST"));
        assertEquals("3307", config.get("DB_PORT"));
        assertEquals("xbb24198", config.get("DB_NAME"));
        assertEquals("xbb24198", config.get("DB_USER"));
        originalHome = System.getProperty("user.home");
        System.setProperty("user.home", temporaryHome.toString());
        try (Connection c = MySQLConnect.getInstance().getConnection()) {
            assertEquals("xbb24198", c.getCatalog());
            c.setAutoCommit(false);
            try {
                int school = insert(c,"School","SchoolID","Name,Email,EmailDomain,Address,Status",SCHOOL,"office"+DOMAIN,DOMAIN.substring(1),"Temporary GUI test","Approved");
                int admin = credential(c,"Admin");
                insert(c,"SystemAdmin","AdminID","FName,LName,Email,CredentialsID","GUI","Admin","admin"+DOMAIN,admin);
                int manager = credential(c,"Manager");
                insert(c,"Manager","ManagerID","FName,LName,Email,SchoolID,CredentialsID,SuperManagerStatus","GUI","Manager","manager"+DOMAIN,school,manager,"none");
                int teacher = insert(c,"Teacher","TeacherID","FName,LName,Email,DOB,SchoolID,CredentialsID","GUI","Teacher","teacher"+DOMAIN,LocalDate.of(1990,5,15),school,credential(c,"Teacher"));
                int student = insert(c,"Student","StudentID","FName,LName,Email,DOB,SchoolID,CredentialsID","GUI","Student","student"+DOMAIN,LocalDate.of(2010,5,15),school,credential(c,"Student"));
                int year = insert(c,"AcademicYear","AcademicYearID","SchoolID,Name,StartDate,EndDate,MinOptionalSubjects,MaxOptionalSubjects,RequiredPassedSubjects,ExamPeriodOpen,IsEnded",school,"GUI Academic Year",LocalDate.now().minusDays(90),LocalDate.now().plusDays(180),0,0,1,1,0);
                int subject = insert(c,"Subject","SubjectID","SchoolID,Code,Name",school,"MATH101","Mathematics");
                offering = insert(c,"SubjectAcademicYear","SubjectAcademicYearID","SubjectID,AcademicYearID,TeacherID,IsCore,PassMark,MaxMark,ExamSeriesNumber",subject,year,teacher,1,50,100,2);
                int enrollment = insert(c,"StudentAcademicYear","StudentAcademicYearID","StudentID,AcademicYearID,Grade,IsCurriculumComplete",student,year,"10",1);
                detail = insert(c,"Details","DetailID","StudentAcademicYearID,SubjectAcademicYearID,StudentNameSnapshot,TeacherNameSnapshot,SubjectNameSnapshot,AcademicYearNameSnapshot",enrollment,offering,"GUI Student","GUI Teacher","Mathematics","GUI Academic Year");
                insert(c,"Exam","ExamID","SubjectAcademicYearID,SeriesNumber",offering,1);
                insert(c,"Exam","ExamID","SubjectAcademicYearID,SeriesNumber",offering,2);
                c.commit(); committed = true;
                System.out.println("GUI fixture created: " + SCHOOL + " (SchoolID=" + school + ")");
            } catch (SQLException | RuntimeException | Error e) { c.rollback(); throw e; }
        }
    }
    private static int credential(Connection c,String role) throws SQLException {
        int id = insert(c,"Credentials","CredentialsID","PasswordHash,Role,MustChangePassword,Status",BCrypt.withDefaults().hashToString(12,PASSWORD.toCharArray()),role,0,"Active");
        credentials.add(id); return id;
    }
    private static int insert(Connection c,String table,String key,String columns,Object... values) throws SQLException {
        String placeholders=String.join(",",Collections.nCopies(values.length,"?"));
        try (PreparedStatement p=c.prepareStatement("INSERT INTO "+table+" ("+columns+") VALUES ("+placeholders+")",Statement.RETURN_GENERATED_KEYS)) {
            for(int i=0;i<values.length;i++) p.setObject(i+1,values[i]);
            assertEquals(1,p.executeUpdate());
            try(ResultSet r=p.getGeneratedKeys()) { assertTrue(r.next()); int id=r.getInt(1); fixtures.add(new Fixture(table,key,id)); return id; }
        }
    }
    private static void delete(Connection c,String sql,int id) throws SQLException {
        try(PreparedStatement p=c.prepareStatement(sql)) { p.setInt(1,id); p.executeUpdate(); }
    }
    @AfterAll
    static void cleanSharedDatabase() throws Exception {
        try {
            if (!committed) return;
            try(Connection c=MySQLConnect.getInstance().getConnection()) {
                assertEquals("xbb24198",c.getCatalog());
                c.setAutoCommit(false);
                try {
                    delete(c,"DELETE FROM ExamMark WHERE DetailID=?",detail);
                    delete(c,"DELETE FROM Attendance WHERE DetailID=?",detail);
                    // Remove only sessions belonging to the generated test credentials.
                    for(int id:credentials) delete(c,"DELETE FROM RememberMeToken WHERE CredentialsID=?",id);
                    // All fixture IDs were generated and captured during this run.
                    for(int i=fixtures.size()-1;i>=0;i--) {
                        Fixture f=fixtures.get(i);
                        delete(c,"DELETE FROM "+f.table()+" WHERE "+f.key()+"=?",f.id());
                    }
                    c.commit();
                    System.out.println("GUI fixture cleaned: " + SCHOOL);
                } catch(SQLException | RuntimeException | Error e) { c.rollback(); throw e; }
            }
        } finally {
            if(originalHome!=null) System.setProperty("user.home",originalHome);
        }
    }

    @BeforeEach
    void openApp() throws Exception {
        app = edt(App::new);
        await("login page", () -> showing(LoginUI.class));
    }

    @AfterEach
    void closeApp() throws Exception {
        edt(() -> {
            for (Window window : Window.getWindows()) if (window.isDisplayable()) window.dispose();
            return null;
        });
    }

    @Test @DisplayName("GUI-01: Empty login fields are rejected")
    void missingCredentials() throws Exception {
        click(frame(), "Login");
        assertDialog("Missing Information", "Enter your email and password.", "OK");
        assertTrue(edt(() -> showing(LoginUI.class)));
    }

    @Test @DisplayName("GUI-02: Wrong password is rejected")
    void invalidCredentials() throws Exception {
        enterLogin("student", "deliberately-wrong-password");
        assertDialog("Login Failed", "Invalid credentials or inactive account.", "OK");
        assertTrue(edt(() -> showing(LoginUI.class)));
        assertNull(edt(app::getCurrentUser));
    }

    @Test @DisplayName("GUI-03: Admin login, existing schools and logout")
    void adminNavigation() throws Exception {
        login("admin", SystemAdminHomePageUI.class);
        click(frame(), "Existing Schools");
        await("approved schools page", () -> showing(ApprovedSchoolsUI.class));
        await("demo school in approved schools table", () -> {
            JTable t = table(frame());
            if (t == null) {
                return false;
            }
            for (int r = 0; r < t.getModel().getRowCount(); r++) {
                if (SCHOOL.equals(t.getModel().getValueAt(r, 1))) {
                    return true;
                }
            }
            return false;
        });
        click(frame(), "Back to Homepage");
        await("admin homepage", () -> showing(SystemAdminHomePageUI.class));
        logout();
    }

    @Test @DisplayName("GUI-04: Manager login and student management navigation")
    void managerNavigation() throws Exception {
        login("manager", ManagerHomePageUI.class);
        click(frame(), "Student Management");
        await("student management page", () -> showing(ManagerStudentManagementUI.class));
        await("demo student in management table", () -> row(table(frame()), 2, "student" + DOMAIN) >= 0);
        click(frame(), "Back to Homepage");
        await("manager homepage", () -> showing(ManagerHomePageUI.class));
        logout();
    }

    @Test @DisplayName("GUI-05: Teacher login and role-restricted navigation")
    void teacherNavigation() throws Exception {
        login("teacher", TeacherHomePageUI.class);
        assertNotNull(edt(() -> button(frame(), "Review Attendance")));
        assertNotNull(edt(() -> button(frame(), "Exam Marks")));
        assertNull(edt(() -> button(frame(), "Weekly Attendance")));
        edt(() -> { app.showPage(PageNames.STUDENT_ATTENDANCE); return null; });
        assertTrue(edt(() -> showing(TeacherHomePageUI.class)), "Teacher must not access the student attendance page.");
        logout();
    }

    @Test @DisplayName("GUI-06: Student login, attendance validation and role restriction")
    void studentNavigationAndValidation() throws Exception {
        login("student", StudentHomePageUI.class);
        assertNotNull(edt(() -> button(frame(), "Curriculum")));
        assertNotNull(edt(() -> button(frame(), "Teaching Materials")));
        assertNull(edt(() -> button(frame(), "Review Attendance")));
        edt(() -> { app.showPage(PageNames.TEACHER_ATTENDANCE); return null; });
        assertTrue(edt(() -> showing(StudentHomePageUI.class)));
        openStudentAttendance();
        setAttendance(LocalDate.now().plusDays(1), AttendanceStatus.Present);
        click(frame(), "Submit attendance");
        // The actual service's validation message must be displayed, not an inserted row.
        await("future date rejected", () -> labelsContain(frame(), "future"));
        assertEquals(-1, edt(() -> attendanceRow(table(frame()), 0, 2, LocalDate.now().plusDays(1))));
        click(frame(), "Back");
        await("student homepage", () -> showing(StudentHomePageUI.class));
        logout();
    }

    @Test @DisplayName("GUI-07: Student submission, duplicate protection, teacher approval/rejection and student history")
    void attendanceWorkflow() throws Exception {
        LocalDate first = LocalDate.now().minusDays(1);
        LocalDate second = LocalDate.now().minusDays(2);
        login("student", StudentHomePageUI.class);
        openStudentAttendance();
        submitAttendance(first, AttendanceStatus.Present);
        submitAttendance(second, AttendanceStatus.Late);
        setAttendance(first, AttendanceStatus.Present);
        click(frame(), "Submit attendance");
        await("duplicate submission rejected", () -> labelsContain(frame(), "already exists"));
        assertEquals(1, edt(() -> attendanceCount(table(frame()), 0, 2, first)));
        click(frame(), "Back");
        await("student homepage", () -> showing(StudentHomePageUI.class));
        logout();

        login("teacher", TeacherHomePageUI.class);
        click(frame(), "Review Attendance");
        await("teacher attendance page", () -> showing(TeacherAttendanceUI.class));
        review(first, "Approve", "approved");
        review(second, "Reject", "rejected");
        click(frame(), "Back");
        await("teacher homepage", () -> showing(TeacherHomePageUI.class));
        logout();

        login("student", StudentHomePageUI.class);
        openStudentAttendance();
        await("approved and rejected visible in student history", () ->
                hasApproval(first, "Approved") && hasApproval(second, "Rejected"));
        click(frame(), "Back");
        await("student homepage", () -> showing(StudentHomePageUI.class));
        logout();
    }

    @Test @DisplayName("GUI-08: Teacher enters both exam series and verifies final result")
    void examMarksWorkflow() throws Exception {
        login("teacher", TeacherHomePageUI.class);
        click(frame(), "Exam Marks");
        await("exam marks dialog", () -> examDialog() != null);
        TeacherExamMarksUI dialog = edt(this::examDialog);
        await("Mathematics row loaded", () -> row(table(dialog), 1, "MATH101 - Mathematics") >= 0);
        edt(() -> { JTable t = table(dialog); int r = row(t, 1, "MATH101 - Mathematics"); t.setRowSelectionInterval(r, r); return null; });
        // An incomplete subject should not yet have a final result.
        assertEquals("Incomplete", edt(() -> examCell(dialog, 5)));
        saveMark(dialog, 1, "30");
        await("first exam series recorded", () -> "1 / 2".equals(examCell(dialog, 3)));
        assertEquals("Incomplete", edt(() -> examCell(dialog, 5)));
        enterMark(dialog, 2, "100");
        assertDialog("Exam marks", "combined marks cannot exceed", "OK");
        assertEquals("1 / 2", edt(() -> examCell(dialog, 3)));
        assertEquals("Incomplete", edt(() -> examCell(dialog, 5)));
        saveMark(dialog, 2, "45");
        await("final mark calculated", () -> "Passed".equals(examCell(dialog, 5)) &&
                examCell(dialog, 4) != null && new BigDecimal(examCell(dialog, 4).toString()).compareTo(new BigDecimal("75")) == 0);
        assertEquals("2 / 2", edt(() -> examCell(dialog, 3)));
        click(dialog, "Close");
        await("exam dialog closed", () -> examDialog() == null);
        logout();
    }

    // Interaction helpers. Poll only on EDT and keep modal-opening clicks asynchronous.
    private JFrame frame() { return app.getCurrentFrame(); }
    private static <T> T edt(Callable<T> work) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return work.call();
        FutureTask<T> task = new FutureTask<>(work);
        SwingUtilities.invokeLater(task);
        return task.get(WAIT_SECONDS, TimeUnit.SECONDS);
    }
    private static void await(String description, Callable<Boolean> condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        do {
            if (edt(condition)) return;
            Thread.sleep(100);
        } while (System.nanoTime() < end);
        String dialogs = edt(() -> java.util.Arrays.stream(Window.getWindows())
                .filter(Window::isShowing).filter(JDialog.class::isInstance)
                .map(w -> ((JDialog) w).getTitle()).toList().toString());
        fail("Timed out waiting for " + description + "; visible dialogs: " + dialogs);
    }
    private static <T extends Component> List<T> components(Component root, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(root, type, out);
        return out;
    }
    private static <T extends Component> void collect(Component c, Class<T> type, List<T> out) {
        if (c == null || !c.isShowing()) return;
        if (type.isInstance(c)) out.add(type.cast(c));
        if (c instanceof Container container) for (Component child : container.getComponents()) collect(child, type, out);
    }
    private static <T extends Component> T find(Component root, Class<T> type, Predicate<T> predicate) {
        return components(root, type).stream().filter(predicate).findFirst().orElse(null);
    }
    private <T extends Component> boolean showing(Class<T> type) { return find(frame(), type, c -> true) != null; }
    private static JButton button(Component root, String label) { return find(root, JButton.class, b -> label.equals(b.getText())); }
    private static void click(Component root, String label) throws Exception {
        await("enabled button '" + label + "'", () -> button(root, label) != null && button(root, label).isEnabled());
        JButton b = edt(() -> button(root, label));
        // doClick invokes the same Swing button action as a mouse click.
        SwingUtilities.invokeLater(b::doClick);
        // Optional pause for recording the demonstration, never used as a readiness check.
        int delay = Math.max(0, Math.min(2000, Integer.parseInt(System.getenv().getOrDefault("HSPS_GUI_STEP_DELAY_MS", "0"))));
        if (delay > 0) Thread.sleep(delay);
    }
    private static JDialog dialog(String title) {
        for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing() && title.equals(d.getTitle())) return d;
        return null;
    }
    private static void assertDialog(String title, String text, String dismiss) throws Exception {
        await("dialog '" + title + "'", () -> dialog(title) != null);
        JDialog d = edt(() -> dialog(title));
        JOptionPane pane = edt(() -> find(d, JOptionPane.class, p -> true));
        assertNotNull(pane, "Expected JOptionPane in dialog");
        assertTrue(edt(() -> String.valueOf(pane.getMessage()).contains(text)), "Unexpected dialog message: " + edt(() -> String.valueOf(pane.getMessage())));
        click(d, dismiss);
        await("dialog closed: " + title, () -> !d.isShowing());
    }
    private void enterLogin(String role, String password) throws Exception {
        await("login page", () -> showing(LoginUI.class));
        edt(() -> {
            JTextField email = find(frame(), JTextField.class, f -> !(f instanceof JPasswordField));
            JPasswordField pass = find(frame(), JPasswordField.class, f -> true);
            assertNotNull(email); assertNotNull(pass);
            email.setText(role + DOMAIN); pass.setText(password);
            JCheckBox remember = find(frame(), JCheckBox.class, c -> c.getText().startsWith("Remember me"));
            if (remember != null) remember.setSelected(false);
            return null;
        });
        click(frame(), "Login");
    }
    private <T extends Component> void login(String role, Class<T> homepage) throws Exception {
        enterLogin(role, PASSWORD);
        await(role + " homepage", () -> showing(homepage));
        assertEquals(role + DOMAIN, edt(() -> app.getCurrentUser().getEmail()));
    }
    private void logout() throws Exception {
        click(frame(), "Logout");
        assertDialog("Confirm Logout", "Are you sure", "Yes");
        await("login page after logout", () -> showing(LoginUI.class));
        assertNull(edt(app::getCurrentUser));
    }
    private static JTable table(Component root) { return find(root, JTable.class, t -> true); }
    private static int row(JTable t, int column, String value) {
        if (t == null) return -1;
        for (int r=0; r<t.getRowCount(); r++) if (value.equals(String.valueOf(t.getValueAt(r,column)))) return r;
        return -1;
    }
    private static int attendanceRow(JTable t, int subjectColumn, int dateColumn, LocalDate day) {
        if (t == null) return -1;
        for (int r=0; r<t.getRowCount(); r++) if (String.valueOf(t.getValueAt(r,subjectColumn)).contains("Mathematics") && day.toString().equals(String.valueOf(t.getValueAt(r,dateColumn)))) return r;
        return -1;
    }
    private static int attendanceCount(JTable t, int subjectColumn, int dateColumn, LocalDate day) {
        int count=0; if(t==null)return 0;
        for(int r=0;r<t.getRowCount();r++) if(String.valueOf(t.getValueAt(r,subjectColumn)).contains("Mathematics") && day.toString().equals(String.valueOf(t.getValueAt(r,dateColumn)))) count++;
        return count;
    }
    private static boolean labelsContain(Component root, String value) {
        return components(root, JLabel.class).stream().anyMatch(l -> l.getText()!=null && l.getText().toLowerCase(java.util.Locale.ROOT).contains(value.toLowerCase(java.util.Locale.ROOT)));
    }
    private void openStudentAttendance() throws Exception {
        click(frame(), "Weekly Attendance");
        await("attendance page", () -> showing(StudentAttendanceUI.class));
        await("enrolled subjects", () -> button(frame(), "Submit attendance") != null && button(frame(), "Submit attendance").isEnabled());
    }
    private void setAttendance(LocalDate day, AttendanceStatus status) throws Exception {
        await("attendance form ready", () -> button(frame(), "Submit attendance") != null && button(frame(), "Submit attendance").isEnabled());
        edt(() -> {
            JComboBox<?> subjects = find(frame(), JComboBox.class, b -> b.getItemCount()>0 && b.getItemAt(0) instanceof EnrolledSubject);
            assertNotNull(subjects); boolean selected=false;
            for(int i=0;i<subjects.getItemCount();i++) if(subjects.getItemAt(i) instanceof EnrolledSubject s && "MATH101".equals(s.subjectCode())) { subjects.setSelectedIndex(i); selected=true; break; }
            assertTrue(selected, "Mathematics enrollment missing");
            JTextField date = find(frame(), JTextField.class, f -> true); assertNotNull(date); date.setText(day.toString());
            JComboBox<?> statuses = find(frame(), JComboBox.class, b -> b.getItemCount()>0 && b.getItemAt(0) instanceof AttendanceStatus);
            assertNotNull(statuses); statuses.setSelectedItem(status); return null;
        });
    }
    private boolean hasApproval(LocalDate date, String approval) {
        JTable t = table(frame()); int r = attendanceRow(t, 0, 2, date);
        return r >= 0 && approval.equals(String.valueOf(t.getValueAt(r,5)));
    }
    private void submitAttendance(LocalDate date, AttendanceStatus status) throws Exception {
        setAttendance(date,status); click(frame(), "Submit attendance");
        assertDialog("Message", "Attendance submitted for teacher approval.", "OK");
        await("pending submission in history", () -> hasApproval(date,"Pending"));
    }
    private void review(LocalDate date, String action, String result) throws Exception {
        await("teacher pending row for " + date, () -> attendanceRow(table(frame()),1,3,date) >= 0);
        edt(() -> { JTable t=table(frame()); int r=attendanceRow(t,1,3,date); t.setRowSelectionInterval(r,r); return null; });
        click(frame(),action);
        assertDialog("Confirm review", action + " attendance", "Yes");
        assertDialog("Message", "Attendance " + result + ".", "OK");
        await("reviewed entry removed from pending list", () -> attendanceRow(table(frame()),1,3,date) < 0 && button(frame(),"Refresh").isEnabled());
    }
    private TeacherExamMarksUI examDialog() {
        for(Window w : Window.getWindows()) if(w instanceof TeacherExamMarksUI d && d.isShowing()) return d;
        return null;
    }
    private static Object examCell(TeacherExamMarksUI d,int column) {
        JTable t=table(d); int r=row(t,1,"MATH101 - Mathematics"); return r<0?null:t.getValueAt(r,column);
    }
    private static void saveMark(TeacherExamMarksUI dialog,int number,String value) throws Exception {
        enterMark(dialog,number,value);
        assertDialog("Message","Mark saved.","OK");
    }
    private static void enterMark(TeacherExamMarksUI dialog,int number,String value) throws Exception {
        await("exam form editable", () -> button(dialog,"Save mark") != null && button(dialog,"Save mark").isEnabled());
        edt(() -> {
            JSpinner spinner=find(dialog,JSpinner.class,s -> true); assertNotNull(spinner); spinner.setValue(number);
            // The series spinner also contains a text field; select the actual editable mark field.
            JTextField mark=find(dialog,JTextField.class,f -> !(f instanceof JFormattedTextField)); assertNotNull(mark); mark.setText(value); return null;
        });
        click(dialog,"Save mark");
    }
}
