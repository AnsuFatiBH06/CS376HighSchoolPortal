package com.highschoolportal.model;

public class Subject {
    private int subjectID;
    private String subjectName;
    private String subjectCode;
    // private boolean isCore;
    // private float passMark;
    // private float maxMark;
    // private int examSeriesNumber;
    private int schoolID;

    /**
     * Creates a subject with its persisted identifier.
     *
     * @param subjectID subject identifier
     * @param subjectName subject name
     * @param subjectCode subject code
     * @param schoolID identifier of the owning school
     */
    public Subject(int subjectID, String subjectName, String subjectCode, int schoolID) {
        this.subjectID = subjectID;
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        // this.isCore = isCore;
        // this.passMark = passMark;
        // this.maxMark = maxMark;
        // this.examSeriesNumber = examSeriesNumber;
        this.schoolID = schoolID;
    }

    /**
     * Creates a subject before it has been assigned a persisted identifier.
     *
     * @param subjectName subject name
     * @param subjectCode subject code
     * @param schoolID identifier of the owning school
     */
    public Subject(String subjectName, String subjectCode, int schoolID) {
        this.subjectCode = subjectCode;
        this.subjectName = subjectName;
        // this.isCore = isCore;
        // this.passMark = passMark;
        // this.maxMark = maxMark;
        // this.examSeriesNumber = examSeriesNumber;
        this.schoolID = schoolID;
    }

    /** @return the subject identifier */
    public int getSubjectID() {
        return this.subjectID;
    }

    /** @return the subject name */
    public String getSubjectName() {
        return this.subjectName;
    }

    /** @return the subject code */
    public String getSubjectCode() {
        return this.subjectCode;
    }

    // public boolean getIsCore() {
    //     return this.isCore;
    // }

    // public float getPassMark() {
    //     return this.passMark;
    // }

    // public float getMaxMark() {
    //     return this.maxMark;
    // }

    // public int getExamSeriesNumber() {
    //     return this.examSeriesNumber;
    // }

    /** @return the identifier of the owning school */
    public int getSchoolID() {
        return this.schoolID;
    }
}
