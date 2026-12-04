package com.highschoolportal.services;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.highschoolportal.database.MySQLConnect;
import com.highschoolportal.model.StudentTeachingMaterial;
import com.highschoolportal.model.SubjectStudent;

/** Provides enrollment, weekly teaching material, and subject-offering operations. */
public class TeachingService {

    /**
     * Lists students enrolled in the specified subject offering taught by the teacher.
     *
     * @param teacherID logged-in teacher identifier
     * @param subjectAcademicYearID subject offering identifier
     * @return enrolled students with names and email addresses
     * @throws IllegalArgumentException if either identifier is not positive
     * @throws SQLException if the student list cannot be retrieved
     */
    public List<SubjectStudent> getEnrolledStudents(int teacherID, int subjectAcademicYearID)
    throws SQLException {

        // A valid teacher ID is required
        if (teacherID <= 0) {
            throw new IllegalArgumentException("A logged-in Teacher is required");
        }

        // A valid subject must be selected
        if (subjectAcademicYearID <= 0) {
            throw new IllegalArgumentException("Select a subject");
        }

        String sql = """
                SELECT DISTINCT
                    s.StudentID,
                    CONCAT(s.FName, ' ', s.LName) AS StudentName,
                    s.Email
                FROM SubjectAcademicYear say
                JOIN Details d
                    ON d.SubjectAcademicYearID = say.SubjectAcademicYearID
                JOIN StudentAcademicYear sayStudent
                    ON sayStudent.StudentAcademicYearID = d.StudentAcademicYearID
                JOIN Student s
                    ON s.StudentID = sayStudent.StudentID
                WHERE say.SubjectAcademicYearID = ?
                  AND say.TeacherID = ?
                ORDER BY s.StudentID ASC
                """;

        List<SubjectStudent> students = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, subjectAcademicYearID);
                statement.setInt(2, teacherID);

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        students.add(new SubjectStudent(
                            result.getInt("StudentID"),
                            result.getString("StudentName"),
                            result.getString("Email")
                        ));
                    }
                }
            }

            return students;
    }

    /**
     * Validates teacher, offering, week, and PDF filename before an upload.
     *
     * @param teacherID teacher identifier
     * @param subjectAcademicYearID subject offering identifier
     * @param weekNumber teaching week number
     * @param fileName selected filename
     * @return {@code null} if valid, otherwise a validation message
     */
    static String validateTeachingMaterialUpload(int teacherID,
                                                 int subjectAcademicYearID,
                                                 int weekNumber,
                                                 String fileName) {
        // A logged-in teacher is required
        if (teacherID <= 0) {
            return "A logged-in Teacher is required";
        }

        // A valid subject offering must be selected
        if (subjectAcademicYearID <= 0) {
            return "Select a subject";
        }

        // The week number must be positive
        if (weekNumber <= 0) {
            return "Enter a valid week number";
        }

        // A PDF file must be selected
        if (fileName == null || fileName.isBlank()) {
            return "Select a PDF file to upload";
        }

        // The file must be a PDF
        if (!fileName.toLowerCase().endsWith(".pdf")) {
            return "The teaching material must be a PDF file";
        }

        // The upload details are valid
        return null;
    }

    /**
     * Copies a PDF into the teaching-materials directory and records its path.
     *
     * @param teacherID uploading teacher identifier
     * @param subjectAcademicYearID subject offering receiving the material
     * @param weekNumber week associated with the material
     * @param pdfFile source PDF file
     * @return success message describing the uploaded week
     * @throws IllegalArgumentException if upload details are invalid or the teacher is unassigned
     * @throws SQLException if assignment verification or database insertion fails
     * @throws IOException if the upload directory or file cannot be accessed
     */
    public String uploadTeachingMaterial(int teacherID, int subjectAcademicYearID, int weekNumber, File pdfFile)
    throws SQLException, IOException {

        // Validate the upload details before saving the file
        String validationError = validateTeachingMaterialUpload(
            teacherID, 
            subjectAcademicYearID, 
            weekNumber, 
            pdfFile == null ? null : pdfFile.getName()
        );

        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        // Ensure the teacher is assigned to the selected subject
        ensureTeacherAssignedToSubject(teacherID, subjectAcademicYearID);

        // Create the uploads folder (if it doesn't already exist)
        Path uploadFolder = Paths.get("uploads", "teaching-materials");
        Files.createDirectories(uploadFolder);

        // Create a unique file name to prevent overwriting existing files
        String originalFileName = pdfFile.getName();
        String fileExtension = originalFileName.substring(
                originalFileName.lastIndexOf("."));

        String savedFileName = "teacher_" + teacherID
                + "_subject_" + subjectAcademicYearID
                + "_week_" + weekNumber
                + "_" + System.currentTimeMillis()
                + fileExtension;

        // Save the pdf file
        Path savedFilePath = uploadFolder.resolve(savedFileName);
        Files.copy(pdfFile.toPath(), savedFilePath, StandardCopyOption.REPLACE_EXISTING);

        // Store the file location in the database
        String sql = """
                INSERT INTO TeachingMaterial
                (TeacherID, SubjectAcademicYearID, WeekNumber, FilePath, UploadDate)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, teacherID);
                statement.setInt(2, subjectAcademicYearID);
                statement.setInt(3, weekNumber);
                statement.setString(4, savedFilePath.toString());
                statement.executeUpdate();
            }

            return "Teaching material uploaded successfully for week " + weekNumber + "!";
    }

    /**
     * Verifies that the teacher is assigned to the selected subject offering.
     *
     * @param teacherID teacher identifier
     * @param subjectAcademicYearID subject offering identifier
     * @throws IllegalArgumentException if no matching assignment exists
     * @throws SQLException if the assignment cannot be checked
     */
    private void ensureTeacherAssignedToSubject(int teacherID, int subjectAcademicYearID)
        throws SQLException {

            String sql = """
            SELECT 1
            FROM SubjectAcademicYear
            WHERE SubjectAcademicYearID = ?
            AND TeacherID = ?
            """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, subjectAcademicYearID);
            statement.setInt(2, teacherID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "You are not assigned to the selected subject");
                }
            }
        }
    }

    /**
     * Lists weekly teaching materials after verifying the student's enrollment.
     *
     * @param studentID logged-in student identifier
     * @param subjectAcademicYearID subject offering identifier
     * @return teaching materials ordered by week
     * @throws IllegalArgumentException if an ID is invalid or the student is not enrolled
     * @throws SQLException if enrollment or material data cannot be retrieved
     */
    public List<StudentTeachingMaterial> getStudentTeachingMaterials(
        int studentID, int subjectAcademicYearID) throws SQLException {

        // A valid Student ID is required
        if (studentID <= 0) {
            throw new IllegalArgumentException("A logged-in Student is required.");
        }

        // A valid subject offering must be selected
        if (subjectAcademicYearID <= 0) {
            throw new IllegalArgumentException("Select a subject.");
        }

        // Make sure the student is enrolled in the selected subject
        ensureStudentEnrolledInSubject(studentID, subjectAcademicYearID);

        String sql = """
                SELECT
                    tm.MaterialID,
                    tm.WeekNumber,
                    s.Name AS SubjectName,
                    CONCAT(t.FName, ' ', t.LName) AS TeacherName,
                    tm.FilePath,
                    tm.UploadDate
                FROM TeachingMaterial tm
                JOIN SubjectAcademicYear say
                    ON say.SubjectAcademicYearID = tm.SubjectAcademicYearID
                JOIN Subject s
                    ON s.SubjectID = say.SubjectID
                JOIN Teacher t
                    ON t.TeacherID = tm.TeacherID
                WHERE tm.SubjectAcademicYearID = ?
                ORDER BY tm.WeekNumber ASC
                """;

        List<StudentTeachingMaterial> materials = new ArrayList<>();

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, subjectAcademicYearID);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Timestamp uploadDate = result.getTimestamp("UploadDate");

                    materials.add(new StudentTeachingMaterial(
                            result.getInt("MaterialID"),
                            result.getInt("WeekNumber"),
                            result.getString("SubjectName"),
                            result.getString("TeacherName"),
                            result.getString("FilePath"),
                            uploadDate == null ? null : uploadDate.toLocalDateTime()
                    ));
                }
            }
        }

        return materials;
    }

    /**
     * Resolves a teaching material's PDF after checking the student's enrollment.
     *
     * @param studentID logged-in student identifier
     * @param materialID material identifier
     * @return existing PDF file associated with the material
     * @throws IllegalArgumentException if an ID is invalid, the material is missing,
     *         or the student is not enrolled in its subject
     * @throws SQLException if enrollment or material data cannot be retrieved
     * @throws IOException if the stored PDF no longer exists
     */
    public File downloadTeachingMaterial(int studentID, int materialID)
            throws SQLException, IOException {

        // A valid Student ID is required
        if (studentID <= 0) {
            throw new IllegalArgumentException("A logged-in Student is required.");
        }

        // A valid teaching material must be selected
        if (materialID <= 0) {
            throw new IllegalArgumentException("Select a teaching material.");
        }

        String sql = """
                SELECT tm.FilePath, tm.SubjectAcademicYearID
                FROM TeachingMaterial tm
                WHERE tm.MaterialID = ?
                """;

        String filePath;
        int subjectAcademicYearID;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, materialID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "The selected teaching material was not found.");
                }

                filePath = result.getString("FilePath");
                subjectAcademicYearID = result.getInt("SubjectAcademicYearID");
            }
        }

        // Make sure the student is enrolled in the subject
        ensureStudentEnrolledInSubject(studentID, subjectAcademicYearID);

        File pdfFile = new File(filePath);

        // Make sure the stored pdf file still exists
        if (!pdfFile.exists()) {
            throw new IOException("The teaching material file could not be found.");
        }

        return pdfFile;
    }

    /**
     * Verifies that a student has an enrollment detail for the subject offering.
     *
     * @param studentID student identifier
     * @param subjectAcademicYearID subject offering identifier
     * @throws IllegalArgumentException if the student is not enrolled
     * @throws SQLException if enrollment cannot be checked
     */
    private void ensureStudentEnrolledInSubject(int studentID,
                                                int subjectAcademicYearID)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM Details d
                JOIN StudentAcademicYear say
                    ON say.StudentAcademicYearID = d.StudentAcademicYearID
                WHERE say.StudentID = ?
                  AND d.SubjectAcademicYearID = ?
                LIMIT 1
                """;

        try (Connection connection = MySQLConnect.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentID);
            statement.setInt(2, subjectAcademicYearID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "You are not enrolled in the selected subject.");
                }
            }
        }
    }

    /**
     * Lists a teacher's assigned offerings keyed by offering ID and display label.
     *
     * @param teacherID logged-in teacher identifier
     * @return offerings assigned to the teacher
     * @throws IllegalArgumentException if the teacher ID is not positive
     * @throws SQLException if offerings cannot be retrieved
     */
    public Map<Integer, String> getTeacherSubjectOfferings(int teacherID)
        throws SQLException {

    if (teacherID <= 0) {
        throw new IllegalArgumentException("A logged-in Teacher is required");
    }

    String sql = """
            SELECT
                say.SubjectAcademicYearID,
                CONCAT(s.Code, ' - ', s.Name, ' | ', ay.Name) AS SubjectDisplay
            FROM SubjectAcademicYear say
            JOIN Subject s
                ON s.SubjectID = say.SubjectID
            JOIN AcademicYear ay
                ON ay.AcademicYearID = say.AcademicYearID
            WHERE say.TeacherID = ?
            ORDER BY s.Code ASC, ay.Name ASC
            """;

    Map<Integer, String> offerings = new LinkedHashMap<>();

    try (Connection connection = MySQLConnect.getInstance().getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, teacherID);

        try (ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                offerings.put(
                        result.getInt("SubjectAcademicYearID"),
                        result.getString("SubjectDisplay")
                );
            }
        }
    }

    return offerings;
}

/**
 * Lists the student's enrolled offerings keyed by offering ID and display label.
 *
 * @param studentID logged-in student identifier
 * @return offerings in which the student is enrolled
 * @throws IllegalArgumentException if the student ID is not positive
 * @throws SQLException if offerings cannot be retrieved
 */
public Map<Integer, String> getStudentSubjectOfferings(int studentID)
        throws SQLException {

    if (studentID <= 0) {
        throw new IllegalArgumentException("A logged-in Student is required.");
    }

    String sql = """
            SELECT DISTINCT
                say.SubjectAcademicYearID,
                CONCAT(s.Code, ' - ', s.Name, ' | ', ay.Name) AS SubjectDisplay
            FROM Details d
            JOIN StudentAcademicYear sayStudent
                ON sayStudent.StudentAcademicYearID = d.StudentAcademicYearID
            JOIN SubjectAcademicYear say
                ON say.SubjectAcademicYearID = d.SubjectAcademicYearID
            JOIN Subject s
                ON s.SubjectID = say.SubjectID
            JOIN AcademicYear ay
                ON ay.AcademicYearID = say.AcademicYearID
            WHERE sayStudent.StudentID = ?
            ORDER BY s.Code ASC, ay.Name ASC
            """;

    Map<Integer, String> offerings = new LinkedHashMap<>();

    try (Connection connection = MySQLConnect.getInstance().getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, studentID);

        try (ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                offerings.put(
                        result.getInt("SubjectAcademicYearID"),
                        result.getString("SubjectDisplay")
                );
            }
        }
    }

    return offerings;
}

}



