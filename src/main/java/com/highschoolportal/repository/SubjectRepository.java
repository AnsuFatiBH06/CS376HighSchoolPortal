package com.highschoolportal.repository;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.Subject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Performs database operations for school-owned subjects. */
public class SubjectRepository {

    /**
     * Checks whether a school's registration status is approved.
     *
     * @param schoolID school identifier
     * @return {@code true} when the school exists and is approved
     * @throws SQLException if the query fails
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
     * Checks whether a subject name already exists for a school.
     *
     * @param schoolID school identifier
     * @param name subject name
     * @return {@code true} when a matching subject exists
     * @throws SQLException if the query fails
     */
    public boolean existsBySchoolAndName(int schoolID, String name)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM Subject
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
     * Inserts a subject and returns it with the generated subject ID.
     *
     * @param subject subject data to insert
     * @return inserted subject with its generated ID
     * @throws SQLException if insertion fails or no generated ID is returned
     */
    public Subject create(Subject subject) throws SQLException {

        String sql = """
                INSERT INTO Subject
                (Name, Code, SchoolID)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, subject.getSubjectName());
            statement.setString(2, subject.getSubjectCode());
            // statement.setBoolean(3, subject.getIsCore());
            // statement.setFloat(4, subject.getPassMark());
            // statement.setFloat(5, subject.getMaxMark());
            // statement.setInt(6, subject.getExamSeriesNumber());
            statement.setInt(3, subject.getSchoolID());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "The subject was saved, but its generated ID was not returned."
                    );
                }

                return new Subject(
                        keys.getInt(1),
                        subject.getSubjectName(),
                        subject.getSubjectCode(),
                        // subject.getIsCore(),
                        // subject.getPassMark(),
                        // subject.getMaxMark(),
                        // subject.getExamSeriesNumber(),
                        subject.getSchoolID()
                );
            }
        }
    }

    /**
     * Lists subjects belonging to a school, ordered by name descending.
     *
     * @param schoolID school identifier
     * @return subjects for the school
     * @throws SQLException if the query or row mapping fails
     */
    public List<Subject> findBySchoolID(int schoolID) throws SQLException {

        String sql = """
                SELECT *
                FROM Subject
                WHERE SchoolID = ?
                ORDER BY Name DESC, SubjectID DESC
                """;

        List<Subject> subjects = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    subjects.add(mapRow(result));
                }
            }
        }

        return subjects;
    }

    /**
     * Finds a subject only when both subject and school identifiers match.
     *
     * @param subjectID subject identifier
     * @param schoolID school identifier
     * @return matching subject, or empty when it does not belong to the school
     * @throws SQLException if the query or row mapping fails
     */
    public Optional<Subject> findByIDAndSchoolID(int subjectID, int schoolID) throws SQLException {

        String sql = """
                SELECT *
                FROM Subject
                WHERE SubjectID = ? AND SchoolID = ?
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, subjectID);
            statement.setInt(2, schoolID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                        ? Optional.of(mapRow(result))
                        : Optional.empty();
            }
        }
    }

    /**
     * Converts a result-set row into a subject model.
     *
     * @param result current result-set row
     * @return mapped subject
     * @throws SQLException if a selected column cannot be read
     */
    private Subject mapRow(ResultSet result) throws SQLException {
        return new Subject(
                result.getInt("SubjectID"),
                result.getString("Name"),
                result.getString("Code"),
                // result.getBoolean("IsCore"),
                // result.getFloat("PassMark"),
                // result.getFloat("MaxMark"),
                // result.getInt("ExamSeriesNumber"),
                result.getInt("SchoolID")
        );
    }
}