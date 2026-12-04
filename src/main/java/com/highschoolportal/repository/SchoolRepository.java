package com.highschoolportal.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.Manager;
import com.highschoolportal.model.School;

/** Persists school registration, approval, rejection, and deletion operations. */
public class SchoolRepository {
    /**
     * Inserts a pending school and assigns it to the manager within one transaction.
     *
     * @param school school details to insert
     * @param manager manager to associate with the new school
     * @return {@code true} when both changes commit successfully
     * @throws SQLException if an insert, update, rollback, or connection operation fails
     */
    public boolean insertPendingSchool(School school, Manager manager) throws SQLException {
        Connection connection = null;

        String schoolSql = """
                INSERT INTO School
                (
                    Name,
                    Email,
                    EmailDomain,
                    Address,
                    Status
                )
                VALUES
                (
                    ?, ?, ?, ?, 'Pending'
                )
                """;

        try {
            connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(schoolSql, Statement.RETURN_GENERATED_KEYS);

            connection.setAutoCommit(false);

            statement.setString(1, school.getSchoolName());
            statement.setString(2, school.getSchoolEmail());
            statement.setString(3, school.getSchoolEmailDomain());
            statement.setString(4, school.getSchoolAddress());

            int schoolInsertSuccess = statement.executeUpdate(); // should be 1

            if (schoolInsertSuccess != 1) {
                connection.rollback();
                return false;
            }

            // Retrieve school id to assign to manager table
            ResultSet generatedKeys = statement.getGeneratedKeys();

            if (!generatedKeys.next()) {
                connection.rollback();
                return false;
            }

            int schoolID = generatedKeys.getInt(1);

            // Assign to manager now
            String managerSql = """
                    UPDATE Manager
                    SET SchoolID = ?
                    WHERE ManagerID = ?
                    """;

            PreparedStatement managerStatement = connection.prepareStatement(managerSql);

            managerStatement.setInt(1, schoolID);

            managerStatement.setInt(2, manager.getUserID());

            int updatedManagerRow = managerStatement.executeUpdate();

            if (updatedManagerRow != 1) {
                connection.rollback();
                return false;
            }

            // If successful
            connection.commit();
            return true;
        } catch (SQLException exception) {
            if (connection != null) {
                connection.rollback();
            }

            throw exception;
        } finally {
            if (connection != null) {
                connection.setAutoCommit(true);
                connection.close();
            }
        }
    }

    /**
     * Lists schools whose status is approved.
     *
     * @return approved schools
     * @throws SQLException if the query or row mapping fails
     */
    public List<School> findApprovedSchools() throws SQLException {
        String sql = """
                SELECT *
                FROM School
                WHERE Status = 'Approved'
                """;

        return getSchools(sql);
    }

    /**
     * Lists schools awaiting approval.
     *
     * @return pending schools
     * @throws SQLException if the query or row mapping fails
     */
    public List<School> findPendingSchools() throws SQLException {
        String sql = """
                SELECT *
                FROM School
                WHERE Status = 'Pending'
                """;

        return getSchools(sql);
    }

    /**
     * Lists schools whose status is rejected.
     *
     * @return rejected schools
     * @throws SQLException if the query or row mapping fails
     */
    public List<School> findRejectedSchools() throws SQLException {
        String sql = """
                SELECT *
                FROM School
                WHERE Status = 'Rejected'
                """;

        return getSchools(sql);
    }

    /**
     * Changes a school's status to approved.
     *
     * @param schoolID school identifier
     * @return {@code true} if exactly one record was changed
     * @throws SQLException if the update fails
     */
    public boolean approveSchool(int schoolID) throws SQLException {
        String sql = """
                UPDATE School
                SET Status = 'Approved'
                WHERE SchoolID = ?
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Rejects a school and detaches its managers in one transaction.
     *
     * @param schoolID school identifier
     * @return {@code true} if the school was rejected; {@code false} if no school
     *         record was updated
     * @throws SQLException if the transaction fails
     */
    public boolean rejectSchool(int schoolID) throws SQLException {
        String rejectSchoolSql =
                """
                UPDATE School
                SET Status = 'Rejected'
                WHERE SchoolID = ?
                """;

        String removeManagerSchoolSql =
                """
                UPDATE Manager
                SET SchoolID = NULL
                WHERE SchoolID = ?
                """;

        Connection connection = null;

        try {

            connection = MySQLConnect.getInstance().getConnection();
            connection.setAutoCommit(false);

            //---------------------------------
            // Reject School
            //---------------------------------

            try (
                PreparedStatement rejectStatement = connection.prepareStatement(rejectSchoolSql)
            ) {

                rejectStatement.setInt(
                        1,
                        schoolID
                );

                if(rejectStatement.executeUpdate()
                        != 1) {

                    connection.rollback();

                    return false;
                }
            }

            //---------------------------------
            // Remove School from Managers
            //---------------------------------

            try (
                PreparedStatement managerStatement =
                        connection.prepareStatement(
                                removeManagerSchoolSql
                        )
            ) {

                managerStatement.setInt(
                        1,
                        schoolID
                );

                managerStatement.executeUpdate();

                /*
                * No need to check == 1.
                *
                * Maybe:
                * - no manager attached
                * - multiple managers attached
                *
                * Both are valid scenarios.
                */
            }

            connection.commit();

            return true;

        } catch(Exception exception) {

            if(connection != null) {

                connection.rollback();
            }

            throw exception;
        } finally {

            if(connection != null) {

                connection.setAutoCommit(true);

                connection.close();
            }
    }
}

    /**
     * Deletes a school and its school-owned records while retaining manager accounts.
     *
     * @param schoolID school to delete
     * @param managerID manager required to own the school
     * @return {@code true} if deletion commits, otherwise {@code false} when ownership
     *         does not match
     * @throws SQLException if a dependent-row cleanup or deletion fails
     */
    public boolean deleteSchoolAndRetainManager(
            int schoolID,
            int managerID) throws SQLException {

        String findSchoolSql = """
                SELECT SchoolID
                FROM Manager
                WHERE ManagerID = ?
                  AND SchoolID = ?
                FOR UPDATE
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Confirm that this Manager owns the school.
                try (PreparedStatement statement = connection.prepareStatement(findSchoolSql)) {

                    statement.setInt(1, managerID);
                    statement.setInt(2, schoolID);

                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            connection.rollback();
                            return false;
                        }
                    }
                }

                // Delete notifications associated with this school's students.
                executeUpdate(connection, """
                        DELETE sn
                        FROM StudentNotification sn
                        JOIN Student s ON s.StudentID = sn.StudentID
                        WHERE s.SchoolID = ?
                        """, schoolID);
                // Delete attendance records belonging to this school's students.
                executeUpdate(connection, """
                        DELETE a
                        FROM Attendance a
                        JOIN Details d ON d.DetailID = a.DetailID
                        JOIN StudentAcademicYear say
                            ON say.StudentAcademicYearID = d.StudentAcademicYearID
                        JOIN Student s ON s.StudentID = say.StudentID
                        WHERE s.SchoolID = ?
                        """, schoolID);
                // Delete exam marks belonging to this school's students.
                executeUpdate(connection, """
                        DELETE em
                        FROM ExamMark em
                        JOIN Details d ON d.DetailID = em.DetailID
                        JOIN StudentAcademicYear say
                            ON say.StudentAcademicYearID = d.StudentAcademicYearID
                        JOIN Student s ON s.StudentID = say.StudentID
                        WHERE s.SchoolID = ?
                        """, schoolID);

                // Delete teaching materials uploaded by the school's teachers.
                executeUpdate(connection, """
                        DELETE tm
                        FROM TeachingMaterial tm
                        JOIN Teacher t ON t.TeacherID = tm.TeacherID
                        WHERE t.SchoolID = ?
                        """, schoolID);

                // Delete teaching materials belonging to the school's offerings.
                executeUpdate(connection, """
                        DELETE tm
                        FROM TeachingMaterial tm
                        JOIN SubjectAcademicYear say
                            ON say.SubjectAcademicYearID =
                               tm.SubjectAcademicYearID
                        JOIN AcademicYear ay
                            ON ay.AcademicYearID = say.AcademicYearID
                        WHERE ay.SchoolID = ?
                        """, schoolID);

                // Delete exams belonging to the school's subject offerings.
                executeUpdate(connection, """
                        DELETE e
                        FROM Exam e
                        JOIN SubjectAcademicYear say
                            ON say.SubjectAcademicYearID = e.SubjectAcademicYearID
                        JOIN AcademicYear ay
                            ON ay.AcademicYearID = say.AcademicYearID
                        WHERE ay.SchoolID = ?
                        """, schoolID);

                // Delete details belonging to this school's students.
                executeUpdate(connection, """
                        DELETE d
                        FROM Details d
                        JOIN StudentAcademicYear say
                            ON say.StudentAcademicYearID = d.StudentAcademicYearID
                        JOIN Student s ON s.StudentID = say.StudentID
                        WHERE s.SchoolID = ?
                        """, schoolID);

                // Delete student academic-year enrolments.
                executeUpdate(connection, """
                        DELETE say
                        FROM StudentAcademicYear say
                        JOIN Student s ON s.StudentID = say.StudentID
                        WHERE s.SchoolID = ?
                        """, schoolID);

                // Delete subject offerings for this school's academic years.
                executeUpdate(connection, """
                        DELETE offer
                        FROM SubjectAcademicYear offer
                        JOIN AcademicYear ay
                            ON ay.AcademicYearID = offer.AcademicYearID
                        WHERE ay.SchoolID = ?
                        """, schoolID);
                executeUpdate(connection, """
                        UPDATE RememberMeToken r
                        JOIN Credentials c ON c.CredentialsID = r.CredentialsID
                        JOIN Student s ON s.CredentialsID = c.CredentialsID
                        SET r.RevokedAt = CURRENT_TIMESTAMP
                        WHERE s.SchoolID = ?
                          AND r.RevokedAt IS NULL
                        """, schoolID);

                executeUpdate(connection, """
                        UPDATE RememberMeToken r
                        JOIN Credentials c ON c.CredentialsID = r.CredentialsID
                        JOIN Teacher t ON t.CredentialsID = c.CredentialsID
                        SET r.RevokedAt = CURRENT_TIMESTAMP
                        WHERE t.SchoolID = ?
                          AND r.RevokedAt IS NULL
                        """, schoolID);
                // Disable student credentials before deleting student profiles.
                executeUpdate(connection, """
                        UPDATE Credentials c
                        JOIN Student s ON s.CredentialsID = c.CredentialsID
                        SET c.Status = 'Inactive'
                        WHERE s.SchoolID = ?
                        """, schoolID);

                // Disable teacher credentials before deleting teacher profiles.
                executeUpdate(connection, """
                        UPDATE Credentials c
                        JOIN Teacher t ON t.CredentialsID = c.CredentialsID
                        SET c.Status = 'Inactive'
                        WHERE t.SchoolID = ?
                        """, schoolID);

                // Delete student profiles.
                executeUpdate(connection, """
                        DELETE FROM Student
                        WHERE SchoolID = ?
                        """, schoolID);

                // Delete teacher profiles.
                executeUpdate(connection, """
                        DELETE FROM Teacher
                        WHERE SchoolID = ?
                        """, schoolID);

                // Delete academic years.
                executeUpdate(connection, """
                        DELETE FROM AcademicYear
                        WHERE SchoolID = ?
                        """, schoolID);

                // Delete subjects.
                executeUpdate(connection, """
                        DELETE FROM Subject
                        WHERE SchoolID = ?
                        """, schoolID);

                // Detach all Managers from the school without deleting their accounts.
                executeUpdate(connection, """
                        UPDATE Manager
                        SET SchoolID = NULL
                        WHERE SchoolID = ?
                        """, schoolID);

                // Delete the school last.
                int deletedSchools = executeUpdate(connection, """
                        DELETE FROM School
                        WHERE SchoolID = ?
                        """, schoolID);

                if (deletedSchools != 1) {
                    throw new SQLException(
                            "The school could not be deleted.");
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    /**
     * Executes a parameterized update and binds each integer parameter in order.
     *
     * @param connection active transaction connection
     * @param sql update statement with integer placeholders
     * @param parameters parameter values to bind
     * @return number of rows changed
     * @throws SQLException if preparation, binding, or execution fails
     */
    private int executeUpdate(
            Connection connection,
            String sql,
            int... parameters) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int i = 0; i < parameters.length; i++) {
                statement.setInt(i + 1, parameters[i]);
            }

            return statement.executeUpdate();
        }
    }

    /**
     * Maps query results to school models.
     *
     * @param sql SQL query selecting school rows
     * @return matching schools
     * @throws SQLException if the query or row mapping fails
     */
    private List<School> getSchools(String sql) throws SQLException {
        List<School> schools = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                schools.add(new School(
                        result.getInt("SchoolID"),
                        result.getString("Name"),
                        result.getString("Email"),
                        result.getString("EmailDomain"),
                        result.getString("Address"),
                        result.getString("Status")));
            }
        }
        return schools;
    }
}
