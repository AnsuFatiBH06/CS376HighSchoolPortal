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

    // public boolean assignSubject(
    //         int managerID,
    //         int subjectID,
    //         int academicYearID,
    //         boolean isCore,
    //         float passMark,
    //         float maxMark,
    //         int examSeriesNumber)
    //         throws SQLException {

    //     if(assignmentExists(subjectID, academicYearID)) {
    //         throw new SQLException(
    //                 "Subject is already assigned to this academic year."
    //         );
    //     }

    //     if (!managerOwnsSubjectAndAcademicYear(managerID, subjectID, academicYearID)) {
    //         throw new SQLException(
    //             "Subject and academic year must belong to your school."
    //         );
    //     }

    //     String sql = 
    //                 """
    //                 INSERT INTO SubjectAcademicYear
    //                 (
    //                     SubjectID,
    //                     AcademicYearID,
    //                     TeacherID,
    //                     IsCore,
    //                     PassMark,
    //                     MaxMark,
    //                     ExamSeriesNumber
    //                 )
    //                 VALUES
    //                 (
    //                     ?,
    //                     ?,
    //                     NULL,
    //                     ?,
    //                     ?,
    //                     ?,
    //                     ?
    //                 )
    //                 """;

    //     try (Connection connection = MySQLConnect.getInstance().getConnection();

    //         PreparedStatement statement =
    //                 connection.prepareStatement(sql)) {

    //         statement.setInt(
    //                 1,
    //                 subjectID
    //         );

    //         statement.setInt(
    //                 2,
    //                 academicYearID
    //         );

    //         statement.setInt(
    //                 3,
    //                 isCore ? 1 : 0
    //         );

    //         statement.setFloat(
    //                 4,
    //                 passMark
    //         );

    //         statement.setFloat(
    //                 5,
    //                 maxMark
    //         );

    //         statement.setInt(
    //                 6,
    //                 examSeriesNumber
    //         );
    //         return (statement.executeUpdate() == 1);
    //     }
    // }

    public boolean assignSubject(
        int managerID,
        int subjectID,
        int academicYearID,
        boolean isCore,
        float passMark,
        float maxMark,
        int examSeriesNumber)
        throws SQLException {

        if (assignmentExists(
                subjectID,
                academicYearID)) {

            throw new SQLException(
                    "Subject is already assigned to this academic year."
            );
        }

        if (!managerOwnsSubjectAndAcademicYear(
                managerID,
                subjectID,
                academicYearID)) {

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

        Connection connection = null;

        try {

            connection =
                    MySQLConnect
                            .getInstance()
                            .getConnection();

            connection.setAutoCommit(false);

            int subjectAcademicYearID;

            try (

                PreparedStatement statement =
                        connection.prepareStatement(
                                sql,
                                PreparedStatement.RETURN_GENERATED_KEYS
                        )

            ) {

                statement.setInt(
                        1,
                        subjectID
                );

                statement.setInt(
                        2,
                        academicYearID
                );

                statement.setBoolean(
                        3,
                        isCore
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

                int rowsAffected =
                        statement.executeUpdate();

                if(rowsAffected != 1) {

                    connection.rollback();

                    return false;
                }

                ResultSet generatedKeys =
                        statement.getGeneratedKeys();

                if(!generatedKeys.next()) {

                    connection.rollback();

                    throw new SQLException(
                            "Failed to retrieve SubjectAcademicYearID."
                    );
                }

                subjectAcademicYearID =
                        generatedKeys.getInt(1);
            }

            //-------------------------------------
            // Automatically give core subjects
            //-------------------------------------

            if(isCore) {

                assignCoreSubjectToStudents(

                        connection,

                        academicYearID,

                        subjectAcademicYearID
                );
            }

            connection.commit();

            return true;

        }
        catch(Exception exception) {

            if(connection != null) {

                connection.rollback();
            }

            throw exception;
        }
        finally {

            if(connection != null) {

                connection.setAutoCommit(true);

                connection.close();
            }
        }
    }

    private void assignCoreSubjectToStudents(
        Connection connection,
        int academicYearID,
        int subjectAcademicYearID)
        throws SQLException {

        String getStudentsSql =
                """
                SELECT StudentAcademicYearID
                FROM StudentAcademicYear
                WHERE AcademicYearID = ?
                """;

        String insertDetailsSql =
                """
                INSERT INTO Details
                (
                    StudentAcademicYearID,
                    SubjectAcademicYearID,
                    ResultStatus,
                    IsFrozen
                )
                VALUES
                (
                    ?,
                    ?,
                    'Incomplete',
                    FALSE
                )
                """;

        try (

            PreparedStatement studentsStatement =
                    connection.prepareStatement(
                            getStudentsSql
                    );

            PreparedStatement detailsStatement =
                    connection.prepareStatement(
                            insertDetailsSql
                    )

        ) {

            studentsStatement.setInt(
                    1,
                    academicYearID
            );

            ResultSet result =
                    studentsStatement.executeQuery();

            while(result.next()) {

                int studentAcademicYearID =
                        result.getInt(
                                "StudentAcademicYearID"
                        );

                detailsStatement.setInt(
                        1,
                        studentAcademicYearID
                );

                detailsStatement.setInt(
                        2,
                        subjectAcademicYearID
                );

                detailsStatement.addBatch();
            }

            detailsStatement.executeBatch();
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
