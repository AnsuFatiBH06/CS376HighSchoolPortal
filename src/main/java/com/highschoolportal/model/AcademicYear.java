
package com.highschoolportal.model;

import java.time.LocalDate;

public class AcademicYear {

    private final int academicYearID;
    private final int schoolID;
    private final String name;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final int minOptionalSubjects;
    private final int maxOptionalSubjects;
    private final int requiredPassedSubjects;
    private final boolean examPeriodOpen;
    private final boolean ended;

    /**
     * Creates an academic year with its completion state initially open.
     *
     * @param academicYearID unique identifier of the academic year
     * @param schoolID identifier of the owning school
     * @param name display name of the academic year
     * @param startDate first date of the academic year
     * @param endDate last date of the academic year
     * @param minOptionalSubjects minimum optional subjects required
     * @param maxOptionalSubjects maximum optional subjects allowed
     * @param requiredPassedSubjects number of passed subjects required
     * @param examPeriodOpen whether examinations are currently open
     */
    public AcademicYear(
            int academicYearID,
            int schoolID,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            int minOptionalSubjects,
            int maxOptionalSubjects,
            int requiredPassedSubjects,
            boolean examPeriodOpen) {

        this(
                academicYearID,
                schoolID,
                name,
                startDate,
                endDate,
                minOptionalSubjects,
                maxOptionalSubjects,
                requiredPassedSubjects,
                examPeriodOpen,
                false
        );
    }

    /**
     * Creates an academic year with its examination and completion states.
     *
     * @param academicYearID unique identifier of the academic year
     * @param schoolID identifier of the owning school
     * @param name display name of the academic year
     * @param startDate first date of the academic year
     * @param endDate last date of the academic year
     * @param minOptionalSubjects minimum optional subjects required
     * @param maxOptionalSubjects maximum optional subjects allowed
     * @param requiredPassedSubjects number of passed subjects required
     * @param examPeriodOpen whether examinations are currently open
     * @param ended whether the academic year has been completed
     */
    public AcademicYear(
            int academicYearID,
            int schoolID,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            int minOptionalSubjects,
            int maxOptionalSubjects,
            int requiredPassedSubjects,
            boolean examPeriodOpen,
            boolean ended) {

        this.academicYearID = academicYearID;
        this.schoolID = schoolID;
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.minOptionalSubjects = minOptionalSubjects;
        this.maxOptionalSubjects = maxOptionalSubjects;
        this.requiredPassedSubjects = requiredPassedSubjects;
        this.examPeriodOpen = examPeriodOpen;
        this.ended = ended;
    }

    /** @return the academic year's unique identifier */
    public int getAcademicYearID() {
        return academicYearID;
    }

    /** @return the identifier of the school that owns this year */
    public int getSchoolID() {
        return schoolID;
    }

    /** @return the display name of the academic year */
    public String getName() {
        return name;
    }

    /** @return the first date of the academic year */
    public LocalDate getStartDate() {
        return startDate;
    }

    /** @return the last date of the academic year */
    public LocalDate getEndDate() {
        return endDate;
    }

    /** @return the minimum number of optional subjects required */
    public int getMinOptionalSubjects() {
        return minOptionalSubjects;
    }

    /** @return the maximum number of optional subjects allowed */
    public int getMaxOptionalSubjects() {
        return maxOptionalSubjects;
    }

    /** @return the number of passed subjects required */
    public int getRequiredPassedSubjects() {
        return requiredPassedSubjects;
    }

    /** @return {@code true} if examinations are currently open */
    public boolean isExamPeriodOpen() {
        return examPeriodOpen;
    }

    /** @return {@code true} if this academic year has been completed */
    public boolean isEnded() {
        return ended;
    }
}
