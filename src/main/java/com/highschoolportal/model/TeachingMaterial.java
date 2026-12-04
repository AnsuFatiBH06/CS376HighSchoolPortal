package com.highschoolportal.model;

import java.time.LocalDateTime;

public class TeachingMaterial {

    // The teaching material's unique ID
    private final int materialID;

    // The ID of the teacher who uploaded the material
    private final int teacherID;

    // The ID of the subject the material belongs to
    private final int subjectAcademicYearID;

    // The teaching week the material belongs to
    private final int weekNumber;

    // The location of the uploaded PDF file
    private final String filePath;

    // The date and time the material was uploaded
    private final LocalDateTime uploadDate;

    /**
     * Creates a teaching-material record.
     *
     * @param materialID material identifier
     * @param teacherID identifier of the uploading teacher
     * @param subjectAcademicYearID identifier of the subject offering
     * @param weekNumber teaching week associated with the material
     * @param filePath location of the uploaded file
     * @param uploadDate time the material was uploaded
     */
    public TeachingMaterial(int materialID, int teacherID, int subjectAcademicYearID,
                            int weekNumber, String filePath, LocalDateTime uploadDate) {
        this.materialID = materialID;
        this.teacherID = teacherID;
        this.subjectAcademicYearID = subjectAcademicYearID;
        this.weekNumber = weekNumber;
        this.filePath = filePath;
        this.uploadDate = uploadDate;
    }

    /** @return the material identifier */
    public int getMaterialID() {
        return materialID;
    }

    /** @return identifier of the uploading teacher */
    public int getTeacherID() {
        return teacherID;
    }

    /** @return identifier of the subject offering */
    public int getSubjectAcademicYearID() {
        return subjectAcademicYearID;
    }

    /** @return the teaching week associated with the material */
    public int getWeekNumber() {
        return weekNumber;
    }

    /** @return the uploaded file location */
    public String getFilePath() {
        return filePath;
    }

    /** @return the time the material was uploaded */
    public LocalDateTime getUploadDate() {
        return uploadDate;
    }
}
