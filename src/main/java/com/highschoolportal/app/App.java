package com.highschoolportal.app;

import java.awt.CardLayout;
import java.util.Stack;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import com.highschoolportal.model.Credentials;
import com.highschoolportal.model.User;
import com.highschoolportal.services.AuthenticationService;
import com.highschoolportal.services.RememberMeCoordinator;
import com.highschoolportal.ui.PageNames;
import com.highschoolportal.ui.adminpages.AdminManagerPasswordResetUI;
import com.highschoolportal.ui.adminpages.ApprovedSchoolsUI;
import com.highschoolportal.ui.adminpages.ApprovedSuperManagersUI;
import com.highschoolportal.ui.adminpages.PendingSchoolsUI;
import com.highschoolportal.ui.adminpages.PendingSuperManagersUI;
import com.highschoolportal.ui.adminpages.RejectedSchoolsUI;
import com.highschoolportal.ui.adminpages.SystemAdminHomePageUI;
import com.highschoolportal.ui.managerpages.BusinessRuleUI;
import com.highschoolportal.ui.managerpages.CreateStudentUI;
import com.highschoolportal.ui.managerpages.ManagerHomePageUI;
import com.highschoolportal.ui.managerpages.ManagerPasswordManagementUI;
import com.highschoolportal.ui.managerpages.ManagerPasswordResetRequestUI;
import com.highschoolportal.ui.managerpages.ManagerStudentManagementUI;
import com.highschoolportal.ui.managerpages.ManagerSubjectAcademicYearUI;
import com.highschoolportal.ui.managerpages.ManagerSubjectsUI;
import com.highschoolportal.ui.managerpages.ManagerTeacherUI;
import com.highschoolportal.ui.managerpages.SchoolSignupUI;
import com.highschoolportal.ui.shared.LoginUI;
import com.highschoolportal.ui.shared.PasswordResetRequestUI;
import com.highschoolportal.ui.shared.UpdatePasswordUI;
import com.highschoolportal.ui.studentpages.StudentAttendanceUI;
import com.highschoolportal.ui.studentpages.StudentCurriculumUI;
import com.highschoolportal.ui.studentpages.StudentHomePageUI;
import com.highschoolportal.ui.studentpages.TeachingMaterialsUI;
import com.highschoolportal.ui.teacherpages.TeacherAttendanceUI;
import com.highschoolportal.ui.teacherpages.TeacherHomePageUI;
import com.highschoolportal.ui.teacherpages.TeacherSubjectStudentsUI;
import com.highschoolportal.ui.teacherpages.UploadTeachingMaterialUI;

/**
 * Main application controller for the High School Portal.
 * <p>
 * Manages the primary window, page navigation and access restrictions,
 * authentication state, password-change enforcement, and remember-me login.
 * </p>
 */
public class App {

    private final JFrame mainFrame;
    private final CardLayout cardLayout;
    private final JPanel innerContainer;
    private final Stack<String> pageHistory;
    private User currentUser;
    private Credentials.Role currentRole;
    private boolean passwordChangeRequired;
    private final RememberMeCoordinator rememberMe = new RememberMeCoordinator();

    /**
     * Creates the portal application window and initializes its pages.
     * The login page is shown first and any remembered login is restored
     * asynchronously after initialization.
     */
    public App() {

        pageHistory = new Stack<>();

        mainFrame = new JFrame("High School Portal");

        mainFrame.setSize(1000, 700);
        mainFrame.setLocationRelativeTo(null);
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        innerContainer = new JPanel(cardLayout);

        addPages();

        mainFrame.add(innerContainer);

        showPage(PageNames.LOGIN);

        mainFrame.setVisible(true);
        restoreRememberedLogin();
    }

    /**
     * Returns the application's main window.
     *
     * @return the main Swing frame
     */
    public JFrame getCurrentFrame() {
        return mainFrame;
    }

    /**
     * Returns the user currently signed in to the application.
     *
     * @return the current user, or {@code null} if no user is signed in
     */
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Updates the user currently signed in to the application.
     *
     * @param user the user to store as the current user
     */
    public void setCurrentUser(User user) {
        currentUser = user;
    }

    /**
     * Displays a named page after applying authentication and role restrictions.
     * Public pages remain accessible when signed out, while protected pages redirect
     * to login and users requiring a password change are redirected to that page.
     *
     * @param pageName the page identifier to display
     */
    public void showPage(String pageName) {

        if (currentUser == null) {

            boolean publicPage = pageName.equals(PageNames.LOGIN)
                    || pageName.equals(PageNames.MANAGER_SCHOOL_SIGNUP)
                    || pageName.equals(PageNames.PASSWORD_RESET_REQUEST)
                    || pageName.equals(PageNames.MANAGER_PASSWORD_RESET_REQUEST);

            if (!publicPage) {
                pageName = PageNames.LOGIN;
            }

        } else if (passwordChangeRequired) {
            pageName = PageNames.UPDATE_PASSWORD;
        }

        if (currentUser != null && !passwordChangeRequired) {

            boolean allowed = isPageAllowed(pageName);

            if (!allowed) {
                return;
            }
        }

        cardLayout.show(innerContainer, pageName);
        pageHistory.push(pageName);
    }

    /**
     * Determines whether the current role is permitted to view a page.
     *
     * @param pageName the page identifier to check
     * @return {@code true} if the page is available to the current role;
     *         {@code false} otherwise
     */
    private boolean isPageAllowed(String pageName) {

        return switch (pageName) {

            case PageNames.ADMIN_HOMEPAGE,
                 PageNames.ADMIN_PENDING_SUPER_MANAGERS,
                 PageNames.ADMIN_APPROVED_SUPER_MANAGERS,
                 PageNames.ADMIN_APPROVED_SCHOOLS,
                 PageNames.ADMIN_PENDING_SCHOOLS,
                 PageNames.ADMIN_MANAGER_PASSWORD_RESET ->
                    currentRole == Credentials.Role.Admin;

            case PageNames.MANAGER_HOMEPAGE,
                 PageNames.MANAGER_ACADEMIC_YEAR_MANAGEMENT,
                 PageNames.MANAGER_SUBJECT_MANAGEMENT,
                 PageNames.MANAGER_PASSWORD_MANAGEMENT,
                 PageNames.MANAGER_TEACHER_MANAGEMENT,
                 PageNames.MANAGER_CREATE_STUDENT,
                 PageNames.MANAGER_STUDENT_MANAGEMENT,
                 PageNames.MANAGER_SUBJECT_ACADEMICYEAR ->
                    currentRole == Credentials.Role.Manager;

            case PageNames.TEACHER_HOMEPAGE,
                 PageNames.TEACHER_SUBJECT_STUDENTS,
                 PageNames.TEACHER_UPLOAD_TEACHING_MATERIAL,
                 PageNames.TEACHER_ATTENDANCE ->
                    currentRole == Credentials.Role.Teacher;

            case PageNames.STUDENT_HOMEPAGE,
                 PageNames.STUDENT_TEACHING_MATERIALS,
                 PageNames.STUDENT_CURRICULUM,
                 PageNames.STUDENT_ATTENDANCE ->
                    currentRole == Credentials.Role.Student;

            default -> true;
        };
    }

    /**
     * Returns to the previously visited page.
     * If no previous page exists in the navigation history, no action is taken.
     */
    public void goBack() {

        if (pageHistory.size() <= 1) {
            return;
        }

        pageHistory.pop();
        String previousPage = pageHistory.pop();

        showPage(previousPage);
    }

    /**
     * Registers every login, administrative, manager, teacher, and student page
     * with the application's card-layout container.
     */
    private void addPages() {

        innerContainer.add(new LoginUI(this), PageNames.LOGIN);

        // Admin Pages
        innerContainer.add(new SystemAdminHomePageUI(this), PageNames.ADMIN_HOMEPAGE);
        innerContainer.add(new PendingSuperManagersUI(this), PageNames.ADMIN_PENDING_SUPER_MANAGERS);
        innerContainer.add(new ApprovedSuperManagersUI(this), PageNames.ADMIN_APPROVED_SUPER_MANAGERS);
        innerContainer.add(new ApprovedSchoolsUI(this), PageNames.ADMIN_APPROVED_SCHOOLS);
        innerContainer.add(new PendingSchoolsUI(this), PageNames.ADMIN_PENDING_SCHOOLS);
        innerContainer.add(new RejectedSchoolsUI(this), PageNames.ADMIN_REJECTED_SCHOOLS);
        innerContainer.add(new AdminManagerPasswordResetUI(this), PageNames.ADMIN_MANAGER_PASSWORD_RESET);

        // Manager Pages
        innerContainer.add(new ManagerHomePageUI(this), PageNames.MANAGER_HOMEPAGE);
        innerContainer.add(new SchoolSignupUI(this), PageNames.MANAGER_SCHOOL_SIGNUP);
        innerContainer.add(new BusinessRuleUI(this), PageNames.MANAGER_ACADEMIC_YEAR_MANAGEMENT);
        innerContainer.add(new ManagerSubjectsUI(this), PageNames.MANAGER_SUBJECT_MANAGEMENT);
        innerContainer.add(new ManagerSubjectAcademicYearUI(this), PageNames.MANAGER_SUBJECT_ACADEMICYEAR);
        innerContainer.add(new ManagerPasswordManagementUI(this), PageNames.MANAGER_PASSWORD_MANAGEMENT);
        innerContainer.add(new ManagerPasswordResetRequestUI(this), PageNames.MANAGER_PASSWORD_RESET_REQUEST);
        innerContainer.add(new ManagerTeacherUI(this), PageNames.MANAGER_TEACHER_MANAGEMENT);
        innerContainer.add(new CreateStudentUI(this), PageNames.MANAGER_CREATE_STUDENT);
        innerContainer.add(new ManagerStudentManagementUI(this), PageNames.MANAGER_STUDENT_MANAGEMENT);

        // Teacher and Student password pages
        innerContainer.add(new PasswordResetRequestUI(this), PageNames.PASSWORD_RESET_REQUEST);
        innerContainer.add(new UpdatePasswordUI(this), PageNames.UPDATE_PASSWORD);

        // Teacher Pages
        innerContainer.add(new TeacherHomePageUI(this), PageNames.TEACHER_HOMEPAGE);
        innerContainer.add(new TeacherAttendanceUI(this), PageNames.TEACHER_ATTENDANCE);
        innerContainer.add(new TeacherSubjectStudentsUI(this), PageNames.TEACHER_SUBJECT_STUDENTS);
        innerContainer.add(new UploadTeachingMaterialUI(this), PageNames.TEACHER_UPLOAD_TEACHING_MATERIAL);

        // Student Pages
        innerContainer.add(new StudentHomePageUI(this), PageNames.STUDENT_HOMEPAGE);
        innerContainer.add(new StudentAttendanceUI(this), PageNames.STUDENT_ATTENDANCE);
        innerContainer.add(new StudentCurriculumUI(this), PageNames.STUDENT_CURRICULUM);
        innerContainer.add(new TeachingMaterialsUI(this), PageNames.STUDENT_TEACHING_MATERIALS);
    }

    /**
     * Completes a successful login by recording the user, role, and password-change
     * requirement, then opens the appropriate page.
     *
     * @param result the result returned by the authentication service
     */
    public void completeLogin(AuthenticationService.LoginResult result) {

        currentUser = result.user();
        currentRole = result.role();
        passwordChangeRequired = result.mustChangePassword();

        pageHistory.clear();

        if (passwordChangeRequired) {
            showPage(PageNames.UPDATE_PASSWORD);
        } else {
            openHomePage();
        }
    }

    /**
     * Opens the home page associated with the current authenticated role.
     * Signed-out users are returned to the login page.
     */
    private void openHomePage() {

        if (currentUser == null || currentRole == null) {
            showPage(PageNames.LOGIN);
            return;
        }

        switch (currentRole) {
            case Admin -> showPage(PageNames.ADMIN_HOMEPAGE);
            case Manager -> showPage(PageNames.MANAGER_HOMEPAGE);
            case Teacher -> showPage(PageNames.TEACHER_HOMEPAGE);
            case Student -> showPage(PageNames.STUDENT_HOMEPAGE);
        }
    }

    /**
     * Clears the password-change requirement after a successful update and opens
     * the home page for the current role.
     */
    public void passwordChangeCompleted() {

        if (currentUser == null || !passwordChangeRequired) {
            return;
        }

        passwordChangeRequired = false;
        pageHistory.clear();
        openHomePage();
    }

    /**
     * Clears all local authentication state and navigation history, displays login,
     * and asynchronously revokes any remembered login.
     */
    public void logout() {

        currentUser = null;
        currentRole = null;
        passwordChangeRequired = false;

        pageHistory.clear();
        showPage(PageNames.LOGIN);

        new SwingWorker<Void, Void>() {

            /**
             * Revokes the remembered login in a background worker thread.
             *
             * @return {@code null} after revocation completes
             * @throws Exception if the remembered-login token cannot be removed
             */
            @Override
            protected Void doInBackground() throws Exception {
                rememberMe.forget();
                return null;
            }

            /**
             * Reports a warning if remembered-login revocation could not be confirmed.
             */
            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(
                            mainFrame,
                            "Logged out locally, but session revocation could not be confirmed.",
                            "Logout Warning",
                            JOptionPane.WARNING_MESSAGE
                    );
                }
            }
        }.execute();
    }

    /**
     * Attempts to restore a previously remembered login in a background worker.
     * A restored session is applied only when the user is not already signed in.
     */
    private void restoreRememberedLogin() {

        new SwingWorker<java.util.Optional<AuthenticationService.LoginResult>, Void>() {

            /**
             * Loads and validates the remembered login outside the Swing event thread.
             *
             * @return an authentication result if a valid remembered session exists
             * @throws Exception if local token loading or authentication restoration fails
             */
            @Override
            protected java.util.Optional<AuthenticationService.LoginResult> doInBackground() throws Exception {
                return rememberMe.restore();
            }

            /**
             * Completes remember-me restoration on the Swing event thread and reports
             * failures without interrupting normal application use.
             */
            @Override
            protected void done() {
                try {
                    var result = get();

                    if (result.isPresent() && currentUser == null) {
                        completeLogin(result.get());
                    }

                } catch (Exception e) {
                    System.err.println("Remember Me restoration failed: " + e.getMessage());
                }
            }
        }.execute();
    }

    /**
     * Starts the High School Portal application.
     *
     * @param args command-line arguments supplied by the JVM
     */
    public static void main(String[] args) {
        new App();
    }
}