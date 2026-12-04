
package com.highschoolportal.repository;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.AcademicYear;
import com.highschoolportal.services.StudentManagementService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Performs database operations for school academic years and their rules. */
public class AcademicYearRepository {

    /**
     * Checks whether a school's registration status is approved.
     *
     * @param schoolID school identifier
     * @return {@code true} when the school exists and is approved
     * @throws SQLException if the database query fails
     */
    public boolean isSchoolApproved(int schoolID) throws SQLException {
        String sql = "SELECT Status FROM School WHERE SchoolID = ?";

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                        && "Approved".equalsIgnoreCase(result.getString("Status"));
            }
        }
    }

    /**
     * Checks whether the school already has an academic year with the supplied name.
     *
     * @param schoolID school identifier
     * @param name academic-year name
     * @return {@code true} when a matching year exists
     * @throws SQLException if the database query fails
     */
    public boolean existsBySchoolAndName(int schoolID, String name)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM AcademicYear
                WHERE SchoolID = ? AND Name = ?
                LIMIT 1
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);
            statement.setString(2, name);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Inserts an academic year and returns it with its generated ID.
     *
     * @param academicYear academic-year data to save
     * @return saved year with its generated identifier and closed exam period
     * @throws SQLException if insertion fails or no generated ID is returned
     */
    public AcademicYear create(AcademicYear academicYear) throws SQLException {

        String sql = """
                INSERT INTO AcademicYear
                (SchoolID, Name, StartDate, EndDate,
                 MinOptionalSubjects, MaxOptionalSubjects,
                 RequiredPassedSubjects, ExamPeriodOpen, IsEnded)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, academicYear.getSchoolID());
            statement.setString(2, academicYear.getName());
            statement.setObject(3, academicYear.getStartDate());
            statement.setObject(4, academicYear.getEndDate());
            statement.setInt(5, academicYear.getMinOptionalSubjects());
            statement.setInt(6, academicYear.getMaxOptionalSubjects());
            statement.setInt(7, academicYear.getRequiredPassedSubjects());
            statement.setBoolean(8, false);
            statement.setBoolean(9, false);

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "The academic year was saved, but its generated ID was not returned."
                    );
                }

                return new AcademicYear(
                        keys.getInt(1),
                        academicYear.getSchoolID(),
                        academicYear.getName(),
                        academicYear.getStartDate(),
                        academicYear.getEndDate(),
                        academicYear.getMinOptionalSubjects(),
                        academicYear.getMaxOptionalSubjects(),
                        academicYear.getRequiredPassedSubjects(),
                        false,
                        false
                );
            }
        }
    }

    /**
     * Lists academic years for a school, newest start date first.
     *
     * @param schoolID school identifier
     * @return years belonging to the school
     * @throws SQLException if the query fails
     */
    public List<AcademicYear> findBySchoolID(int schoolID) throws SQLException {

        String sql = """
                SELECT AcademicYearID, SchoolID, Name, StartDate, EndDate,
                       MinOptionalSubjects, MaxOptionalSubjects,
                       RequiredPassedSubjects, ExamPeriodOpen, IsEnded
                FROM AcademicYear
                WHERE SchoolID = ?
                ORDER BY StartDate DESC, AcademicYearID DESC
                """;

        List<AcademicYear> years = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    years.add(mapRow(result));
                }
            }
        }

        return years;
    }

    /**
     * Finds an academic year only when both its ID and school ID match.
     *
     * @param academicYearID academic-year identifier
     * @param schoolID school identifier
     * @return matching year, or empty when it is not owned by that school
     * @throws SQLException if the query fails
     */
    public Optional<AcademicYear> findByIDAndSchoolID(
            int academicYearID, int schoolID) throws SQLException {

        String sql = """
                SELECT AcademicYearID, SchoolID, Name, StartDate, EndDate,
                       MinOptionalSubjects, MaxOptionalSubjects,
                       RequiredPassedSubjects, ExamPeriodOpen, IsEnded
                FROM AcademicYear
                WHERE AcademicYearID = ? AND SchoolID = ?
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, academicYearID);
            statement.setInt(2, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                        ? Optional.of(mapRow(result))
                        : Optional.empty();
            }
        }
    }

    /**
     * Opens the exam period if the year belongs to the school and has not ended.
     *
     * @param academicYearID academic-year identifier
     * @param schoolID owning school identifier
     * @return {@code true} if exactly one year was changed
     * @throws SQLException if the update fails
     */
    public boolean enableExamPeriod(int academicYearID, int schoolID) throws SQLException {
        String sql = """
                UPDATE AcademicYear
                SET ExamPeriodOpen = TRUE
                WHERE AcademicYearID = ?
                  AND SchoolID = ?
                  AND IsEnded = FALSE
                  AND ExamPeriodOpen = FALSE
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, academicYearID);
            statement.setInt(2, schoolID);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Closes an open exam period for a year that has not ended.
     *
     * @param academicYearID academic-year identifier
     * @param schoolID owning school identifier
     * @return {@code true} if exactly one year was changed
     * @throws SQLException if the update fails
     */
    public boolean disableExamPeriod(int academicYearID, int schoolID) throws SQLException {
        String sql = """
                UPDATE AcademicYear
                SET ExamPeriodOpen = FALSE
                WHERE AcademicYearID = ?
                  AND SchoolID = ?
                  AND IsEnded = FALSE
                  AND ExamPeriodOpen = TRUE
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, academicYearID);
            statement.setInt(2, schoolID);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Ends a year belonging to the school when its exam period is closed, then
     * finalizes qualification statuses for its enrolled students.
     *
     * @param academicYearID academic-year identifier
     * @param schoolID owning school identifier
     * @return {@code true} if the year was ended and finalization was triggered
     * @throws SQLException if ending the year or finalizing student status fails
     */
    public boolean endAcademicYear(int academicYearID, int schoolID)
            throws SQLException {

        String sql = """
                UPDATE AcademicYear
                SET IsEnded = TRUE
                WHERE AcademicYearID = ?
                  AND SchoolID = ?
                  AND IsEnded = FALSE
                  AND ExamPeriodOpen = FALSE
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, academicYearID);
            statement.setInt(2, schoolID);

            boolean success =
                statement.executeUpdate() == 1;

            if(success) {

                StudentManagementService
                        service =
                        new StudentManagementService();

                service.finalizeAcademicYear(
                        academicYearID
                );
            }
            return success;
        }
    }

    /**
     * Counts optional subject offerings in an academic year.
     *
     * @param academicYearID academic-year identifier
     * @return number of optional offerings
     * @throws SQLException if the count query fails
     */
    public int countOptionalSubjects(int academicYearID) throws SQLException {
        return countSubjects(academicYearID, true);
    }

    /**
     * Counts all subject offerings in an academic year.
     *
     * @param academicYearID academic-year identifier
     * @return number of offerings
     * @throws SQLException if the count query fails
     */
    public int countSubjects(int academicYearID) throws SQLException {
        return countSubjects(academicYearID, false);
    }

    /**
     * Counts offerings, optionally restricting the count to optional subjects.
     *
     * @param academicYearID academic-year identifier
     * @param optionalOnly whether to count only non-core offerings
     * @return number of matching offerings
     * @throws SQLException if the count query fails
     */
    private int countSubjects(int academicYearID, boolean optionalOnly)
            throws SQLException {

        String sql = optionalOnly
                ? """
                  SELECT COUNT(*)
                  FROM SubjectAcademicYear
                  WHERE AcademicYearID = ? AND IsCore = FALSE
                  """
                : """
                  SELECT COUNT(*)
                  FROM SubjectAcademicYear
                  WHERE AcademicYearID = ?
                  """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, academicYearID);

            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    /**
     * Updates curriculum limits for an unended year belonging to the school.
     *
     * @param academicYearID academic-year identifier
     * @param schoolID owning school identifier
     * @param minOptionalSubjects minimum optional-subject count
     * @param maxOptionalSubjects maximum optional-subject count
     * @param requiredPassedSubjects number of passed subjects required
     * @return {@code true} if exactly one year was updated
     * @throws SQLException if the update fails
     */
    public boolean updateRules(
            int academicYearID,
            int schoolID,
            int minOptionalSubjects,
            int maxOptionalSubjects,
            int requiredPassedSubjects) throws SQLException {

        String sql = """
                UPDATE AcademicYear
                SET MinOptionalSubjects = ?,
                    MaxOptionalSubjects = ?,
                    RequiredPassedSubjects = ?
                WHERE AcademicYearID = ?
                  AND SchoolID = ?
                  AND IsEnded = FALSE
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, minOptionalSubjects);
            statement.setInt(2, maxOptionalSubjects);
            statement.setInt(3, requiredPassedSubjects);
            statement.setInt(4, academicYearID);
            statement.setInt(5, schoolID);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Maps a database row to an academic-year model, converting SQL dates to local dates.
     *
     * @param result current result-set row
     * @return mapped academic year
     * @throws SQLException if a selected column cannot be read
     */
    private AcademicYear mapRow(ResultSet result) throws SQLException {

        java.sql.Date sqlStartDate = result.getDate("StartDate");
        java.sql.Date sqlEndDate = result.getDate("EndDate");

        LocalDate startDate = sqlStartDate == null
                ? null : sqlStartDate.toLocalDate();

        LocalDate endDate = sqlEndDate == null
                ? null : sqlEndDate.toLocalDate();

        return new AcademicYear(
                result.getInt("AcademicYearID"),
                result.getInt("SchoolID"),
                result.getString("Name"),
                startDate,
                endDate,
                result.getInt("MinOptionalSubjects"),
                result.getInt("MaxOptionalSubjects"),
                result.getInt("RequiredPassedSubjects"),
                result.getBoolean("ExamPeriodOpen"),
                result.getBoolean("IsEnded")
        );
    }
}
