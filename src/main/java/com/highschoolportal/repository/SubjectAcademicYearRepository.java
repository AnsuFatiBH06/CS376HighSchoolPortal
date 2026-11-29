package com.highschoolportal.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.highschoolportal.database.MySQLConnect;

public class SubjectAcademicYearRepository {
    public record AcademicYearOption(int academicYearID, String displayName) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    public SubjectAcademicYearRepository() {
        
    }

    public List<AcademicYearOption> listAcademicYearsForManager(int managerID) throws SQLException {
        List<AcademicYearOption> options = new ArrayList<>();

        String sql =
                    """
                    SELECT ay.AcademicYearID, ay.Name
                    FROM AcademicYear ay
                    JOIN Manager m
                        ON m.SchoolID = ay.SchoolID
                    WHERE m.ManagerID = ?
                    ORDER BY ay.Name;
                    """;

        try(Connection connection = MySQLConnect.getInstance().getConnection();

            PreparedStatement statement =
                    connection.prepareStatement(sql)) {

            statement.setInt(
                    1,
                    managerID
            );

            ResultSet result =
                    statement.executeQuery();

            while(result.next()) {

                options.add(

                        new AcademicYearOption(

                                result.getInt(
                                        "AcademicYearID"
                                ),

                                result.getString(
                                        "Name"
                                )

                        )

                );
            }
        }

        return options;
    }

    public boolean assignSubject(
            int managerID,
            int subjectID,
            int academicYearID,
            boolean isCore,
            float passMark,
            float maxMark,
            int examSeriesNumber)
            throws SQLException {

        if(assignmentExists(subjectID, academicYearID)) {
            throw new SQLException(
                    "Subject is already assigned to this academic year."
            );
        }

        if (!managerOwnsSubjectAndAcademicYear(managerID, subjectID, academicYearID)) {
            throw new SQLException(
                "Subject and academic year must belong to your school."
            );
        }

        String sql = 
                    """
                    INSERT INTO SubjectAcademicYear
                    (
                        SubjectID,
                        AcademicYearID,
                        TeacherID,
                        IsCore,
                        PassMark,
                        MaxMark,
                        ExamSeriesNumber
                    )
                    VALUES
                    (
                        ?,
                        ?,
                        NULL,
                        ?,
                        ?,
                        ?,
                        ?
                    )
                    """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();

            PreparedStatement statement =
                    connection.prepareStatement(sql)) {

            statement.setInt(
                    1,
                    subjectID
            );

            statement.setInt(
                    2,
                    academicYearID
            );

            statement.setInt(
                    3,
                    isCore ? 1 : 0
            );

            statement.setFloat(
                    4,
                    passMark
            );

            statement.setFloat(
                    5,
                    maxMark
            );

            statement.setInt(
                    6,
                    examSeriesNumber
            );
            return (statement.executeUpdate() == 1);
        }
    }

    public boolean assignmentExists(int subjectID, int academicYearID) throws SQLException {
        String sql = """
                SELECT 1
                FROM SubjectAcademicYear
                WHERE SubjectID = ?
                AND AcademicYearID = ?
                LIMIT 1;
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, subjectID);
            statement.setInt(2, academicYearID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public boolean managerOwnsSubjectAndAcademicYear(int managerID, int subjectID, int academicYearID) throws SQLException {
        String sql = """
                SELECT 1
                FROM Subject s
                JOIN AcademicYear ay
                    ON ay.AcademicYearID = ?
                JOIN Manager m
                    ON m.SchoolID = s.SchoolID
                WHERE
                        s.SubjectID = ?
                AND
                        m.ManagerID = ?
                AND
                        ay.SchoolID = m.SchoolID
                LIMIT 1;
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, academicYearID);
            statement.setInt(2, subjectID);
            statement.setInt(3, managerID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }
}
