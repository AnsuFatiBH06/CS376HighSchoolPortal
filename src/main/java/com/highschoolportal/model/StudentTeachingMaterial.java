package com.highschoolportal.model;

import java.time.LocalDateTime;

// UNTESTED
// Stores the information displayed to a student when viewing weekly teaching materials for a subject
public class StudentTeachingMaterial {

    // The teaching material's unique ID
    private final int materialID;

    // The teaching week the material belongs to
    private final int weekNumber;

    // The subject name
    private final String subjectName;

    // The teacher's full name
    private final String teacherName;

    // The location of the PDF file
    private final String filePath;

    // The date and time the material was uploaded
    private final LocalDateTime uploadDate;

    /**
     * Creates a teaching-material entry for display to a student.
     *
     * @param materialID material identifier
     * @param weekNumber teaching week associated with the material
     * @param subjectName subject containing the material
     * @param teacherName name of the uploading teacher
     * @param filePath location of the material file
     * @param uploadDate time the material was uploaded
     */
    public StudentTeachingMaterial(int materialID, int weekNumber, String subjectName,
                                   String teacherName, String filePath,
                                   LocalDateTime uploadDate) {
        this.materialID = materialID;
        this.weekNumber = weekNumber;
        this.subjectName = subjectName;
        this.teacherName = teacherName;
        this.filePath = filePath;
        this.uploadDate = uploadDate;
    }

    /** @return the material identifier */
    public int getMaterialID() {
        return materialID;
    }

    /** @return the teaching week associated with the material */
    public int getWeekNumber() {
        return weekNumber;
    }

    /** @return the subject containing the material */
     public String getSubjectName() {
        return subjectName;
    }

    /** @return the name of the uploading teacher */
    public String getTeacherName() {
        return teacherName;
    }

    /** @return the material file location */
    public String getFilePath() {
        return filePath;
    }

    /** @return the time the material was uploaded */
    public LocalDateTime getUploadDate() {
        return uploadDate;
    }
}
